package com.quraeshi.sarathi.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.feature.settings.AppearanceUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Supplies the stored appearance settings to the activity that hosts the whole app. */
@HiltViewModel
class AppThemeViewModel
    @Inject
    constructor(
        settings: SettingsRepository,
    ) : ViewModel() {
        private val _appearance = MutableStateFlow(AppearanceUiState())
        val appearance: StateFlow<AppearanceUiState> = _appearance.asStateFlow()

        init {
            viewModelScope.launch {
                settings.settings.collect { stored ->
                    _appearance.update { current ->
                        current.copy(themeMode = stored.themeMode, appTheme = stored.appTheme)
                    }
                }
            }
        }
    }
