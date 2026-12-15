package com.quraeshi.sarathi.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone
import com.quraeshi.sarathi.core.model.settings.OnboardingStep
import com.quraeshi.sarathi.core.model.settings.ProviderSelection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Drives the first-run wizard and persists every selection locally. */
@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(OnboardingUiState())
        val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                val settings = settingsRepository.settings.first()
                _uiState.update { state ->
                    state.copy(
                        loading = false,
                        step = settings.onboardingStep,
                        profile = settings.assistantProfile,
                        voiceProvider = settings.voiceProvider,
                        actionProvider = settings.actionProvider,
                        avatarChoice = settings.avatarChoice,
                        completed = settings.onboardingCompleted,
                    )
                }
            }
        }

        fun onAssistantNameChange(value: String) {
            updateProfile { it.copy(assistantName = value) }
        }

        fun onRoleSelected(role: AssistantRole) {
            updateProfile { it.copy(role = role) }
        }

        fun onToneSelected(tone: AssistantTone) {
            updateProfile { it.copy(tone = tone) }
        }

        fun onUserPreferredNameChange(value: String) {
            updateProfile { it.copy(userPreferredName = value) }
        }

        fun onCustomInstructionsChange(value: String) {
            updateProfile { it.copy(customInstructions = value) }
        }

        fun onVoiceProviderSelected(preset: ProviderPreset) {
            val selection = ProviderSelection(providerId = preset.id)
            _uiState.update { it.copy(voiceProvider = selection) }
            viewModelScope.launch { settingsRepository.updateVoiceProvider(selection) }
        }

        fun onActionProviderSelected(preset: ProviderPreset) {
            val selection = ProviderSelection(providerId = preset.id)
            _uiState.update { it.copy(actionProvider = selection) }
            viewModelScope.launch { settingsRepository.updateActionProvider(selection) }
        }

        fun onVoiceProviderCleared() {
            _uiState.update { it.copy(voiceProvider = ProviderSelection()) }
            viewModelScope.launch {
                settingsRepository.updateVoiceProvider(ProviderSelection())
            }
        }

        fun onActionProviderCleared() {
            _uiState.update { it.copy(actionProvider = ProviderSelection()) }
            viewModelScope.launch {
                settingsRepository.updateActionProvider(ProviderSelection())
            }
        }

        fun onAvatarSelected(choice: AvatarChoice) {
            _uiState.update { it.copy(avatarChoice = choice) }
            viewModelScope.launch { settingsRepository.updateAvatarChoice(choice) }
        }

        fun onNext() {
            val currentStep = _uiState.value.step
            if (currentStep == OnboardingStep.READY) {
                return
            }
            val nextStep =
                OnboardingStep.entries.getOrNull(currentStep.ordinal + 1) ?: OnboardingStep.READY
            moveTo(nextStep)
        }

        fun onBack() {
            val currentStep = _uiState.value.step
            if (currentStep == OnboardingStep.WELCOME) {
                return
            }
            val previousStep =
                OnboardingStep.entries.getOrNull(currentStep.ordinal - 1) ?: OnboardingStep.WELCOME
            moveTo(previousStep)
        }

        fun onFinish() {
            viewModelScope.launch {
                settingsRepository.updateAssistantProfile(_uiState.value.profile)
                settingsRepository.setOnboardingCompleted(true)
                _uiState.update { it.copy(completed = true) }
            }
        }

        private fun updateProfile(transform: (AssistantProfile) -> AssistantProfile) {
            val updated = transform(_uiState.value.profile)
            _uiState.update { it.copy(profile = updated) }
            viewModelScope.launch { settingsRepository.updateAssistantProfile(updated) }
        }

        private fun moveTo(step: OnboardingStep) {
            _uiState.update { it.copy(step = step) }
            viewModelScope.launch { settingsRepository.setOnboardingStep(step) }
        }
    }
