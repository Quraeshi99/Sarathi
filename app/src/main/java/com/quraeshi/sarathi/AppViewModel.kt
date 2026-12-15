package com.quraeshi.sarathi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Exposes the onboarding gate to the root composable. */
@HiltViewModel
class AppViewModel
    @Inject
    constructor(
        settingsRepository: SettingsRepository,
    ) : ViewModel() {
        /** Null while settings are loading, then true when onboarding is complete. */
        val onboardingCompleted: StateFlow<Boolean?> =
            settingsRepository.onboardingCompleted
                .map<Boolean, Boolean?> { completed -> completed }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = null,
                )

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
