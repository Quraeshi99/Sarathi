package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.data.repository.SoulNote
import com.quraeshi.sarathi.core.data.repository.SoulRepository
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** State of the assistant identity editor. */
data class AssistantIdentityUiState(
    val loading: Boolean = true,
    val profile: AssistantProfile = AssistantProfile.Default,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val soulNotes: List<SoulNote> = emptyList(),
)

/** Loads and saves the assistant identity. */
@HiltViewModel
class AssistantIdentityViewModel
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
        private val soulRepository: SoulRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AssistantIdentityUiState())
        val uiState: StateFlow<AssistantIdentityUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                val settings = settingsRepository.settings.first()
                _uiState.update { state ->
                    state.copy(loading = false, profile = settings.assistantProfile)
                }
            }
            viewModelScope.launch {
                soulRepository.observeNotes().collect { notes ->
                    _uiState.update { state -> state.copy(soulNotes = notes) }
                }
            }
        }

        /** Removes one rule the chat added to the assistant's soul. */
        fun onSoulNoteDelete(note: SoulNote) {
            viewModelScope.launch { soulRepository.forget(note.id) }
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

        fun onSave() {
            if (_uiState.value.saving) {
                return
            }
            viewModelScope.launch {
                _uiState.update { it.copy(saving = true) }
                settingsRepository.updateAssistantProfile(_uiState.value.profile)
                _uiState.update { it.copy(saving = false, saved = true) }
            }
        }

        fun consumeSaved() {
            _uiState.update { it.copy(saved = false) }
        }

        private fun updateProfile(transform: (AssistantProfile) -> AssistantProfile) {
            _uiState.update { it.copy(profile = transform(it.profile)) }
        }
    }
