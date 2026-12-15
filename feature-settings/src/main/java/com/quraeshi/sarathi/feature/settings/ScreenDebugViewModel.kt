package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.agent.AgentAvailability
import com.quraeshi.sarathi.core.agent.ScreenObserver
import com.quraeshi.sarathi.core.common.result.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the debug screen shows about the current snapshot. */
data class ScreenDebugUiState(
    val loading: Boolean = false,
    val packageName: String? = null,
    val nodeCount: Int = 0,
    val isSecure: Boolean = false,
    val text: String = "",
    val error: String? = null,
)

/**
 * Captures the same snapshot the agent plans against, so a stuck command can be explained
 * instead of guessed at. Password fields never reach this screen.
 */
@HiltViewModel
class ScreenDebugViewModel
    @Inject
    constructor(
        private val observer: ScreenObserver,
        availability: AgentAvailability,
    ) : ViewModel() {
        private val _state = MutableStateFlow(ScreenDebugUiState())
        val state: StateFlow<ScreenDebugUiState> = _state.asStateFlow()

        init {
            refresh()
            viewModelScope.launch {
                availability.connected.collect { connected ->
                    if (connected) {
                        refresh()
                    }
                }
            }
        }

        fun refresh() {
            viewModelScope.launch {
                _state.update { current -> current.copy(loading = true) }
                when (val captured = observer.capture()) {
                    is Outcome.Success ->
                        _state.update { current ->
                            current.copy(
                                loading = false,
                                packageName = captured.value.packageName,
                                nodeCount = captured.value.nodes.size,
                                isSecure = captured.value.isSecure,
                                text = captured.value.toCompactText(),
                                error = null,
                            )
                        }

                    is Outcome.Failure ->
                        _state.update { current ->
                            current.copy(loading = false, error = captured.error.message, text = "")
                        }
                }
            }
        }
    }
