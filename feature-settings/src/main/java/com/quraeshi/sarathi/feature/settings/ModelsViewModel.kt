package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.provider.ProviderCapability
import com.quraeshi.sarathi.core.model.provider.ProviderPreset
import com.quraeshi.sarathi.core.model.provider.ProviderRegistry
import com.quraeshi.sarathi.core.model.provider.ProviderRouter
import com.quraeshi.sarathi.core.model.provider.SessionRoute
import com.quraeshi.sarathi.core.model.settings.ProviderSelection
import com.quraeshi.sarathi.core.model.settings.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Feedback after a model or provider selection change. */
enum class ModelsNotice {
    UPDATED,
    UNSUPPORTED_CONVERSATION,
    UNSUPPORTED_ACTIONS,
}

/** Everything the Models and voices screen renders. */
data class ModelsUiState(
    val loading: Boolean = true,
    val voiceProvider: ProviderSelection = ProviderSelection(),
    val actionProvider: ProviderSelection = ProviderSelection(),
    val routingMode: RoutingMode = RoutingMode.DUAL_BRAIN,
    val route: SessionRoute? = null,
    val notice: ModelsNotice? = null,
)

/** Chooses conversation and action providers, models, voices, routing mode and presets. */
@HiltViewModel
class ModelsViewModel
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
    ) : ViewModel() {
        private val _state = MutableStateFlow(ModelsUiState())
        val state: StateFlow<ModelsUiState> = _state.asStateFlow()

        init {
            viewModelScope.launch {
                settingsRepository.settings
                    .map { settings ->
                        Triple(settings.voiceProvider, settings.actionProvider, settings.routingMode)
                    }.distinctUntilChanged()
                    .collect { (voice, action, mode) ->
                        val settings =
                            UserSettings(
                                voiceProvider = voice,
                                actionProvider = action,
                                routingMode = mode,
                            )
                        _state.update { state ->
                            state.copy(
                                loading = false,
                                voiceProvider = voice,
                                actionProvider = action,
                                routingMode = mode,
                                route = ProviderRouter.session(settings),
                            )
                        }
                    }
            }
        }

        fun selectConversationProvider(providerId: String) {
            val descriptor = ProviderRegistry.find(providerId) ?: return
            if (!descriptor.supports(ProviderCapability.CONVERSATION)) {
                _state.update { state -> state.copy(notice = ModelsNotice.UNSUPPORTED_CONVERSATION) }
                return
            }
            updateSelection(
                conversation = true,
                selection = ProviderSelection(providerId, descriptor.defaultModels.first()),
            )
        }

        fun selectActionProvider(providerId: String) {
            val descriptor = ProviderRegistry.find(providerId) ?: return
            if (!descriptor.supports(ProviderCapability.ACTION_PLANNING)) {
                _state.update { state -> state.copy(notice = ModelsNotice.UNSUPPORTED_ACTIONS) }
                return
            }
            updateSelection(
                conversation = false,
                selection = ProviderSelection(providerId, descriptor.defaultModels.first()),
            )
        }

        fun setConversationModel(raw: String) {
            val cleaned = raw.trim().take(MAX_MODEL_CHARS)
            updateSelection(
                conversation = true,
                selection = _state.value.voiceProvider.copy(modelId = cleaned),
            )
        }

        fun setActionModel(raw: String) {
            val cleaned = raw.trim().take(MAX_MODEL_CHARS)
            updateSelection(
                conversation = false,
                selection = _state.value.actionProvider.copy(modelId = cleaned),
            )
        }

        fun setRoutingMode(mode: RoutingMode) {
            viewModelScope.launch {
                settingsRepository.updateRoutingMode(mode)
                _state.update { state -> state.copy(routingMode = mode, notice = ModelsNotice.UPDATED) }
            }
        }

        fun applyPreset(preset: ProviderPreset) {
            val conversation = ProviderRegistry.find(preset.conversationProviderId) ?: return
            val action = ProviderRegistry.find(preset.actionProviderId) ?: return
            if (!conversation.supports(ProviderCapability.CONVERSATION)) {
                _state.update { state -> state.copy(notice = ModelsNotice.UNSUPPORTED_CONVERSATION) }
                return
            }
            if (!action.supports(ProviderCapability.ACTION_PLANNING)) {
                _state.update { state -> state.copy(notice = ModelsNotice.UNSUPPORTED_ACTIONS) }
                return
            }
            viewModelScope.launch {
                settingsRepository.updateVoiceProvider(
                    ProviderSelection(preset.conversationProviderId, conversation.defaultModels.first()),
                )
                settingsRepository.updateActionProvider(
                    ProviderSelection(preset.actionProviderId, action.defaultModels.first()),
                )
                settingsRepository.updateRoutingMode(
                    if (preset.singleModelWarning) RoutingMode.SINGLE_MODEL else RoutingMode.DUAL_BRAIN,
                )
                _state.update { state -> state.copy(notice = ModelsNotice.UPDATED) }
            }
        }

        fun clearNotice() {
            _state.update { state -> state.copy(notice = null) }
        }

        private fun updateSelection(
            conversation: Boolean,
            selection: ProviderSelection,
        ) {
            viewModelScope.launch {
                if (conversation) {
                    settingsRepository.updateVoiceProvider(selection)
                } else {
                    settingsRepository.updateActionProvider(selection)
                }
                _state.update { state ->
                    state.copy(
                        notice = ModelsNotice.UPDATED,
                        voiceProvider = if (conversation) selection else state.voiceProvider,
                        actionProvider = if (conversation) state.actionProvider else selection,
                    )
                }
            }
        }

        private companion object {
            const val MAX_MODEL_CHARS = 120
        }
    }
