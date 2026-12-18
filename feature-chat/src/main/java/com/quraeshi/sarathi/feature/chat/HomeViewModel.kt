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
import com.quraeshi.sarathi.core.data.db.ThreadType
import com.quraeshi.sarathi.core.data.repository.ActiveSessionStore
import com.quraeshi.sarathi.core.data.repository.ConversationClock
import com.quraeshi.sarathi.core.data.repository.ConversationRepository
import com.quraeshi.sarathi.core.data.repository.RememberRequest
import com.quraeshi.sarathi.core.data.repository.ScheduledTaskRepository
import com.quraeshi.sarathi.core.data.repository.ScheduledTaskResult
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.data.repository.StoredStep
import com.quraeshi.sarathi.core.data.repository.ThreadFilter
import com.quraeshi.sarathi.core.model.schedule.ReminderParseResult
import com.quraeshi.sarathi.core.model.schedule.ReminderParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import com.quraeshi.sarathi.core.agent.StepStatus as AgentStepStatus

/**
 * Drives the home screen from the agent runtime.
 *
 * One task runs at a time. The stored conversation is the single source of truth for the message
 * list, so closing the app no longer loses the chat: every message is written to the on-device
 * database and the screen follows that flow. Runtime events still drive the step log in memory.
 */
@Suppress("TooManyFunctions")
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
        private val notes: RememberNotes,
        private val autoMemory: AutoMemoryRecorder,
        private val scheduledTasks: ScheduledTaskRepository,
        private val clock: ConversationClock,
        private val zone: ZoneId = ZoneId.systemDefault(),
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
            observeThreads()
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

        @Suppress("ReturnCount")
        fun onSend() {
            val intent = _state.value.input.trim()
            if (intent.isEmpty() || task?.isActive == true) {
                return
            }
            notes.requestIn(intent)?.let { request ->
                remember(intent, request)
                return
            }
            when (val reminder = ReminderParser.parse(intent, Instant.ofEpochMilli(clock.now()).atZone(zone))) {
                is ReminderParseResult.Parsed -> {
                    proposeReminder(intent, reminder)
                    return
                }

                is ReminderParseResult.Invalid -> {
                    rejectReminder(intent)
                    return
                }

                ReminderParseResult.NotAReminder -> Unit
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
                    autoMemory.record(intent, sessionId)
                    if (!_state.value.accessibilityEnabled || !availability.connected.value) {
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
                    pendingReminder = null,
                )
            }
            viewModelScope.launch { activeSession.startNewChat() }
        }

        /** Opens the thread switcher unless a task is still running. */
        fun onThreadSwitcherOpen() {
            if (task?.isActive == true) {
                return
            }
            _state.update { current ->
                current.copy(switcherOpen = true, threadQuery = "", pendingRename = null)
            }
        }

        fun onThreadSwitcherClose() {
            _state.update { current ->
                current.copy(switcherOpen = false, threadQuery = "", pendingRename = null)
            }
        }

        fun onThreadQueryChange(value: String) {
            _state.update { current -> current.copy(threadQuery = value) }
        }

        /** Switches the chat to another thread; the open task is never interrupted. */
        fun onThreadSelected(thread: ThreadSummary) {
            if (task?.isActive == true) {
                return
            }
            activeSession.select(thread.id)
            _state.update { current ->
                current.copy(switcherOpen = false, threadQuery = "", pendingRename = null)
            }
        }

        /** Creates a side chat, selects it and closes the switcher. */
        fun onNewSideChat() {
            if (task?.isActive == true) {
                return
            }
            _state.update { current -> current.copy(switcherOpen = false, threadQuery = "") }
            viewModelScope.launch {
                runCatching { activeSession.startSideChat(strings.sideChatTitle()) }
            }
        }

        fun onRenameThreadRequested(thread: ThreadSummary) {
            _state.update { current ->
                current.copy(pendingRename = thread, renameText = thread.title)
            }
        }

        fun onRenameTextChange(value: String) {
            _state.update { current -> current.copy(renameText = value) }
        }

        fun onRenameCancelled() {
            _state.update { current -> current.copy(pendingRename = null) }
        }

        fun onRenameConfirmed() {
            val target = _state.value.pendingRename ?: return
            val title = _state.value.renameText
            _state.update { current -> current.copy(pendingRename = null) }
            viewModelScope.launch {
                runCatching { history.renameSession(target.id, title) }
            }
        }

        /** Deletes a thread from the switcher; deleting the open thread clears the screen. */
        fun onDeleteThread(thread: ThreadSummary) {
            if (task?.isActive == true) {
                return
            }
            viewModelScope.launch {
                runCatching {
                    history.deleteSession(thread.id)
                    if (activeSession.sessionId.value == thread.id) {
                        activeSession.select(null)
                    }
                }
            }
        }

        /** Opens the merge dialog for the current side chat. */
        fun onMergeRequested() {
            if (_state.value.currentThreadIsSide && _state.value.messages.isNotEmpty()) {
                _state.update { current -> current.copy(mergeOpen = true, mergeSelected = emptySet()) }
            }
        }

        fun onMergeToggle(messageId: Long) {
            _state.update { current ->
                val selected = current.mergeSelected
                current.copy(
                    mergeSelected = if (messageId in selected) selected - messageId else selected + messageId,
                )
            }
        }

        fun onMergeDismissed() {
            _state.update { current -> current.copy(mergeOpen = false, mergeSelected = emptySet()) }
        }

        /** Copies the chosen side-chat messages into the main chat after the explicit confirm. */
        fun onMergeConfirmed() {
            val source = currentSessionId ?: return
            val selected = _state.value.mergeSelected
            if (selected.isEmpty()) {
                return
            }
            _state.update { current -> current.copy(mergeOpen = false, mergeSelected = emptySet()) }
            viewModelScope.launch {
                runCatching {
                    val target =
                        history
                            .observeConversations(limit = THREAD_LIMIT, filter = ThreadFilter.MAIN)
                            .first()
                            .firstOrNull()
                            ?.id
                            ?: history.startSession(ThreadType.MAIN, strings.mainChatTitle())
                    history.mergeMessages(source, target, selected.toList())
                    activeSession.select(target)
                }
            }
        }

        /** Saves the reminder after the user confirms the card, then records the outcome in chat. */
        fun onReminderConfirm() {
            val pending = _state.value.pendingReminder ?: return
            _state.update { current -> current.copy(pendingReminder = null) }
            viewModelScope.launch {
                val result =
                    runCatching {
                        scheduledTasks.createReminder(
                            title = pending.title,
                            triggerAt = pending.triggerAt,
                            recurrence = pending.recurrence,
                            sourceSessionId = currentSessionId,
                        )
                    }.getOrNull()
                val reply =
                    when (result) {
                        is ScheduledTaskResult.Saved -> strings.reminderSaved()
                        is ScheduledTaskResult.Rejected -> strings.reminderFailed()
                        null -> strings.reminderFailed()
                    }
                appendReply(reply)
            }
        }

        /** Leaves the reminder unsaved and says so in the conversation. */
        fun onReminderDecline() {
            if (_state.value.pendingReminder == null) {
                return
            }
            _state.update { current -> current.copy(pendingReminder = null) }
            viewModelScope.launch { appendReply(strings.reminderCancelled()) }
        }

        private fun proposeReminder(
            rawIntent: String,
            parsed: ReminderParseResult.Parsed,
        ) {
            _state.update { current ->
                current.copy(
                    input = "",
                    steps = emptyList(),
                    running = false,
                    pendingConfirmation = null,
                    pendingReminder =
                        PendingReminder(
                            title = parsed.title,
                            triggerAt = parsed.triggerAt,
                            recurrence = parsed.recurrence,
                        ),
                )
            }
            viewModelScope.launch {
                runCatching {
                    val sessionId = activeSession.ensureSession()
                    currentSessionId = sessionId
                    history.appendUserMessage(sessionId, rawIntent)
                }
            }
        }

        private fun rejectReminder(rawIntent: String) {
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
                    history.appendUserMessage(sessionId, rawIntent)
                    finish(strings.reminderInvalid(), SessionOutcome.FAILED)
                }
        }

        private suspend fun appendReply(text: String) {
            val sessionId = currentSessionId ?: runCatching { activeSession.ensureSession() }.getOrNull()
            if (sessionId == null) {
                showTransient(text)
                return
            }
            val written =
                runCatching {
                    history.appendAssistantMessage(sessionId, text)
                    history.finishSession(sessionId, SessionOutcome.COMPLETED)
                }.isSuccess
            if (!written) {
                showTransient(text)
            }
        }

        fun onApprove() {
            _state.update { current -> current.copy(pendingConfirmation = null) }
            confirmationGate.resolve(approved = true)
        }

        fun onDecline() {
            _state.update { current -> current.copy(pendingConfirmation = null) }
            confirmationGate.resolve(approved = false)
        }

        /**
         * Handles a "remember ..." message without touching the accessibility service.
         *
         * Memory is a local write, so it works even while screen control is off. The confirmation
         * is the assistant reply in the transcript; there is no separate pop-up to dismiss.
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
                )
            }
            task =
                viewModelScope.launch {
                    val sessionId = activeSession.ensureSession()
                    currentSessionId = sessionId
                    history.appendUserMessage(sessionId, rawIntent)
                    val outcome = notes.save(request, sessionId)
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
                    _state.update { current ->
                        current.copy(mergeOpen = false, mergeSelected = emptySet())
                    }
                    if (sessionId == null) {
                        _state.update { current -> current.copy(messages = emptyList()) }
                    } else {
                        renderMessages(sessionId)
                    }
                }
            }
        }

        private fun observeThreads() {
            viewModelScope.launch {
                combine(
                    history.observeConversations(limit = THREAD_LIMIT),
                    activeSession.sessionId,
                ) { conversations, openId ->
                    conversations.map { summary ->
                        ThreadSummary(
                            id = summary.id,
                            title = summary.title,
                            isSideThread = summary.isSideThread,
                        )
                    } to openId
                }.collect { (threads, openId) ->
                    val current = threads.firstOrNull { thread -> thread.id == openId }
                    _state.update { state ->
                        state.copy(
                            threads = threads,
                            currentThreadId = openId,
                            currentThreadTitle = current?.title.orEmpty(),
                            currentThreadIsSide = current?.isSideThread == true,
                        )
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
            const val THREAD_LIMIT = 100
        }
    }
