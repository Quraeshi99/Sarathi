package com.quraeshi.sarathi.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.agent.AgentAvailability
import com.quraeshi.sarathi.core.agent.AgentCancellation
import com.quraeshi.sarathi.core.agent.AgentConfig
import com.quraeshi.sarathi.core.agent.AgentEvent
import com.quraeshi.sarathi.core.agent.AgentRunner
import com.quraeshi.sarathi.core.agent.planner.ActionSummary
import com.quraeshi.sarathi.core.data.db.MessageAuthor
import com.quraeshi.sarathi.core.data.db.SessionOutcome
import com.quraeshi.sarathi.core.data.db.StepOutcome
import com.quraeshi.sarathi.core.data.repository.ActiveSessionStore
import com.quraeshi.sarathi.core.data.repository.ConversationRepository
import com.quraeshi.sarathi.core.data.repository.RememberRequest
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.data.repository.StoredStep
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.quraeshi.sarathi.core.agent.StepStatus as AgentStepStatus

/**
 * Drives the home screen from the agent runtime.
 *
 * One task runs at a time. The stored conversation is the single source of truth for the message
 * list, so closing the app no longer loses the chat: every message is written to the on-device
 * database and the screen follows that flow. Runtime events still drive the step log in memory.
 */
@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        private val runner: AgentRunner,
        private val cancellation: AgentCancellation,
        private val settings: SettingsRepository,
        private val availability: AgentAvailability,
        private val confirmationGate: UiConfirmationGate,
        private val strings: ChatStrings,
        private val history: ConversationRepository,
        private val activeSession: ActiveSessionStore,
        private val notes: MemoryNotes,
    ) : ViewModel() {
        private val _state = MutableStateFlow(HomeUiState())
        val state: StateFlow<HomeUiState> = _state.asStateFlow()

        private var task: Job? = null
        private var currentSessionId: Long? = null

        /** Ids for messages that could not be written to disk, so the screen still shows them. */
        private var transientMessageId = -1L

        init {
            observeAccessibility()
            observeConversation()
        }

        fun onInputChange(value: String) {
            _state.update { current -> current.copy(input = value) }
        }

        fun onSuggestionSelected(text: String) {
            _state.update { current -> current.copy(input = text) }
        }

        fun onMicClick() {
            _state.update { current -> current.copy(listening = !current.listening) }
        }

        fun onSend() {
            val intent = _state.value.input.trim()
            if (intent.isEmpty() || task?.isActive == true) {
                return
            }
            notes.requestIn(intent)?.let { request ->
                remember(intent, request)
                return
            }
            _state.update { current ->
                current.copy(
                    input = "",
                    steps = emptyList(),
                    running = true,
                    pendingConfirmation = null,
                )
            }
            task =
                viewModelScope.launch {
                    val sessionId = activeSession.ensureSession()
                    currentSessionId = sessionId
                    history.appendUserMessage(sessionId, intent)
                    if (!_state.value.accessibilityEnabled) {
                        finish(strings.accessibilityOff(), SessionOutcome.FAILED)
                        return@launch
                    }
                    cancellation.reset()
                    val config = AgentConfig.from(settings.settings.first().safetyLimits)
                    runner.run(intent, config, confirmationGate).collect(::handle)
                }
        }

        fun onStop() {
            cancellation.cancel()
            confirmationGate.cancel()
            task?.cancel()
            task = null
            if (_state.value.running) {
                finish(strings.stopped(), SessionOutcome.CANCELLED)
            }
        }

        /**
         * Clears the screen at once and starts a fresh conversation.
         *
         * The visible state is reset before the database call so a tap on "new chat" can never be
         * swallowed by a slow write, and the previous conversation is closed afterwards.
         */
        fun onNewChat() {
            if (task?.isActive == true) {
                return
            }
            _state.update { current ->
                current.copy(
                    input = "",
                    messages = emptyList(),
                    steps = emptyList(),
                    running = false,
                    pendingConfirmation = null,
                    memoryNotice = null,
                )
            }
            viewModelScope.launch { activeSession.startNewChat() }
        }

        fun onApprove() {
            _state.update { current -> current.copy(pendingConfirmation = null) }
            confirmationGate.resolve(approved = true)
        }

        fun onDecline() {
            _state.update { current -> current.copy(pendingConfirmation = null) }
            confirmationGate.resolve(approved = false)
        }

        /** Drops the memory card without touching what was stored. */
        fun onMemoryDismiss() {
            _state.update { current -> current.copy(memoryNotice = null) }
        }

        /**
         * Forgets the memory the card describes.
         *
         * The card disappears first so the tap always feels handled, then the row is removed and
         * the conversation records what happened, because the earlier "saved" reply is still there.
         */
        fun onMemoryUndo() {
            val memoryId = _state.value.memoryNotice?.memoryId ?: return
            _state.update { current -> current.copy(memoryNotice = null) }
            viewModelScope.launch {
                runCatching { notes.forget(memoryId) }
                val sessionId = currentSessionId
                if (sessionId != null) {
                    runCatching { history.appendAssistantMessage(sessionId, strings.memoryForgotten()) }
                }
            }
        }

        /**
         * Handles a "remember ..." message without touching the accessibility service.
         *
         * Memory is a local write, so it works even while screen control is off. The reply is
         * written to the conversation, so the transcript still explains what happened after a
         * restart, while the card stays available for an undo.
         */
        private fun remember(
            rawIntent: String,
            request: RememberRequest,
        ) {
            _state.update { current ->
                current.copy(
                    input = "",
                    steps = emptyList(),
                    running = true,
                    pendingConfirmation = null,
                    memoryNotice = null,
                )
            }
            task =
                viewModelScope.launch {
                    val sessionId = activeSession.ensureSession()
                    currentSessionId = sessionId
                    history.appendUserMessage(sessionId, rawIntent)
                    val outcome = notes.save(request, sessionId)
                    _state.update { current -> current.copy(memoryNotice = outcome.notice) }
                    finish(outcome.reply)
                }
        }

        private fun observeAccessibility() {
            viewModelScope.launch {
                availability.connected.collect { connected ->
                    _state.update { current -> current.copy(accessibilityEnabled = connected) }
                }
            }
        }

        private fun observeConversation() {
            viewModelScope.launch {
                activeSession.sessionId.collectLatest { sessionId ->
                    currentSessionId = sessionId
                    if (sessionId == null) {
                        _state.update { current -> current.copy(messages = emptyList()) }
                    } else {
                        renderMessages(sessionId)
                    }
                }
            }
        }

        private suspend fun renderMessages(sessionId: Long) {
            history.observeMessages(sessionId).collect { stored ->
                _state.update { current ->
                    current.copy(
                        messages =
                            stored.map { message ->
                                ChatMessage(
                                    id = message.id,
                                    text = message.text,
                                    fromUser = message.author == MessageAuthor.USER,
                                )
                            },
                    )
                }
            }
        }

        private fun handle(event: AgentEvent) {
            when (event) {
                is AgentEvent.Started -> _state.update { current -> current.copy(running = true) }

                is AgentEvent.Planned ->
                    _state.update { current ->
                        current.copy(
                            steps =
                                current.steps +
                                    StepEntry(
                                        label = ActionSummary.of(event.action),
                                        status = StepStatus.PENDING,
                                    ),
                        )
                    }

                is AgentEvent.Completed -> {
                    _state.update { current -> current.copy(steps = current.steps.withStep(event)) }
                    persistStep(event)
                }

                is AgentEvent.ConfirmationRequired ->
                    _state.update { current ->
                        current.copy(
                            pendingConfirmation =
                                PendingConfirmation(
                                    step = event.request.step,
                                    reason = event.request.reason,
                                ),
                        )
                    }

                is AgentEvent.Question -> finish(event.question)

                is AgentEvent.Finished -> finish(event.summary)

                is AgentEvent.Blocked -> finish(event.reason, SessionOutcome.FAILED)

                is AgentEvent.Failed -> finish(event.reason, SessionOutcome.FAILED)

                AgentEvent.Cancelled -> finish(strings.stopped(), SessionOutcome.CANCELLED)
            }
        }

        private fun persistStep(event: AgentEvent.Completed) {
            val sessionId = currentSessionId ?: return
            val record = event.record
            viewModelScope.launch {
                runCatching {
                    history.appendStep(
                        sessionId,
                        StoredStep(
                            stepIndex = record.index,
                            actionType = record.action::class.simpleName ?: UNKNOWN_ACTION,
                            summary = ActionSummary.of(record.action),
                            outcome =
                                if (record.status == AgentStepStatus.SUCCEEDED) {
                                    StepOutcome.SUCCEEDED
                                } else {
                                    StepOutcome.FAILED
                                },
                            failureReason = record.failureReason,
                        ),
                    )
                }
            }
        }

        private fun finish(
            text: String,
            outcome: SessionOutcome = SessionOutcome.COMPLETED,
        ) {
            _state.update { current ->
                current.copy(running = false, listening = false, pendingConfirmation = null)
            }
            val sessionId = currentSessionId
            viewModelScope.launch {
                if (sessionId == null) {
                    showTransient(text)
                    return@launch
                }
                val written =
                    runCatching {
                        history.appendAssistantMessage(sessionId, text)
                        history.finishSession(sessionId, outcome)
                    }.isSuccess
                if (!written) {
                    showTransient(text)
                }
            }
        }

        /** Keeps a reply visible even when the disk write fails, instead of losing it silently. */
        private fun showTransient(text: String) {
            _state.update { current ->
                current.copy(
                    messages =
                        current.messages +
                            ChatMessage(id = transientMessageId--, text = text, fromUser = false),
                )
            }
        }

        private fun List<StepEntry>.withStep(event: AgentEvent.Completed): List<StepEntry> {
            val status =
                if (event.record.status == AgentStepStatus.SUCCEEDED) StepStatus.DONE else StepStatus.FAILED
            val label = ActionSummary.of(event.record.action)
            if (event.record.index !in indices) {
                return this + StepEntry(label = label, status = status)
            }
            return toMutableList().apply { this[event.record.index] = StepEntry(label = label, status = status) }
        }

        private companion object {
            const val UNKNOWN_ACTION = "Action"
        }
    }
