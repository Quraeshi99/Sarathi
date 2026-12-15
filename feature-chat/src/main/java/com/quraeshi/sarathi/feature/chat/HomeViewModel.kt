package com.quraeshi.sarathi.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.agent.AgentAvailability
import com.quraeshi.sarathi.core.agent.AgentCancellation
import com.quraeshi.sarathi.core.agent.AgentConfig
import com.quraeshi.sarathi.core.agent.AgentEvent
import com.quraeshi.sarathi.core.agent.AgentRunner
import com.quraeshi.sarathi.core.agent.planner.ActionSummary
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.quraeshi.sarathi.core.agent.StepStatus as AgentStepStatus

/**
 * Drives the home screen from the agent runtime.
 *
 * One task runs at a time. Every runtime event becomes either a step-log entry, a chat message,
 * or a confirmation prompt, so the user always sees what the agent did and why it stopped.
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
    ) : ViewModel() {
        private val _state = MutableStateFlow(HomeUiState())
        val state: StateFlow<HomeUiState> = _state.asStateFlow()

        private var task: Job? = null
        private var nextMessageId = 0L

        init {
            viewModelScope.launch {
                availability.connected.collect { connected ->
                    _state.update { current -> current.copy(accessibilityEnabled = connected) }
                }
            }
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
            _state.update { current ->
                current.copy(
                    input = "",
                    messages = current.messages + message(intent, fromUser = true),
                    steps = emptyList(),
                    running = true,
                    pendingConfirmation = null,
                )
            }
            if (!_state.value.accessibilityEnabled) {
                finish(strings.accessibilityOff())
                return
            }
            cancellation.reset()
            task =
                viewModelScope.launch {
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
                finish(strings.stopped())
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

                is AgentEvent.Completed ->
                    _state.update { current ->
                        current.copy(steps = current.steps.withStep(event))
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

                is AgentEvent.Blocked -> finish(event.reason)

                is AgentEvent.Failed -> finish(event.reason)

                AgentEvent.Cancelled -> finish(strings.stopped())
            }
        }

        private fun finish(text: String) {
            _state.update { current ->
                current.copy(
                    messages = current.messages + message(text, fromUser = false),
                    running = false,
                    listening = false,
                    pendingConfirmation = null,
                )
            }
        }

        private fun message(
            text: String,
            fromUser: Boolean,
        ): ChatMessage = ChatMessage(id = nextMessageId++, text = text, fromUser = fromUser)

        private fun List<StepEntry>.withStep(event: AgentEvent.Completed): List<StepEntry> {
            val status =
                if (event.record.status == AgentStepStatus.SUCCEEDED) StepStatus.DONE else StepStatus.FAILED
            val label = ActionSummary.of(event.record.action)
            if (event.record.index !in indices) {
                return this + StepEntry(label = label, status = status)
            }
            return toMutableList().apply { this[event.record.index] = StepEntry(label = label, status = status) }
        }
    }
