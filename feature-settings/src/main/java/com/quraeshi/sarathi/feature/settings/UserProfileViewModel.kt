package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** State of the user profile editor. */
data class UserProfileUiState(
    val loading: Boolean = true,
    val profile: AssistantProfile = AssistantProfile.Default,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val failed: Boolean = false,
)

/**
 * Edits the user's side of the profile: preferred name, city, languages and a short note.
 *
 * The assistant's own fields are loaded from the same local store but are never edited here, and a
 * save re-reads the latest profile so an assistant change made elsewhere is not overwritten. Only
 * user fields are trimmed and bounded; nothing leaves the phone.
 */
@HiltViewModel
class UserProfileViewModel
    @Inject
    constructor(
        private val settings: SettingsRepository,
    ) : ViewModel() {
        private val _state = MutableStateFlow(UserProfileUiState())
        val state: StateFlow<UserProfileUiState> = _state.asStateFlow()

        init {
            viewModelScope.launch {
                val profile = runCatching { settings.settings.first().assistantProfile }.getOrNull()
                _state.update { current ->
                    current.copy(loading = false, profile = profile ?: current.profile)
                }
            }
        }

        fun onPreferredNameChange(value: String) {
            updateProfile { it.copy(userPreferredName = value) }
        }

        fun onCityChange(value: String) {
            updateProfile { it.copy(userCity = value) }
        }

        fun onLanguagesChange(value: String) {
            updateProfile { it.copy(userLanguages = value) }
        }

        fun onAboutChange(value: String) {
            updateProfile { it.copy(userAbout = value) }
        }

        /** Saves only user fields, keeping the latest assistant identity intact. */
        fun onSave() {
            val draft = _state.value
            if (draft.saving) {
                return
            }
            _state.update { current -> current.copy(saving = true, failed = false) }
            viewModelScope.launch {
                val result =
                    runCatching {
                        val latest = settings.settings.first().assistantProfile
                        settings.updateAssistantProfile(
                            latest.copy(
                                userPreferredName = draft.profile.userPreferredName.trim(),
                                userCity = draft.profile.userCity.trim(),
                                userLanguages = draft.profile.userLanguages.trim(),
                                userAbout = draft.profile.userAbout.trim(),
                            ),
                        )
                    }
                _state.update { current ->
                    current.copy(
                        saving = false,
                        saved = result.isSuccess,
                        failed = result.isFailure,
                    )
                }
            }
        }

        fun consumeSaved() {
            _state.update { current -> current.copy(saved = false) }
        }

        private fun updateProfile(transform: (AssistantProfile) -> AssistantProfile) {
            _state.update { current ->
                current.copy(
                    profile = transform(current.profile),
                    failed = false,
                )
            }
        }
    }
