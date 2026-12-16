package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.model.settings.AppTheme
import com.quraeshi.sarathi.core.model.settings.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Current appearance settings shown on the appearance screen. */
data class AppearanceUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appTheme: AppTheme = AppTheme.DYNAMIC,
)

/**
 * Reads and writes the appearance settings.
 *
 * Every change is stored immediately, so the whole app re-themes as soon as a chip or a palette is
 * tapped and the choice survives a restart.
 */
@HiltViewModel
class AppearanceViewModel
    @Inject
    constructor(
        private val settings: SettingsRepository,
    ) : ViewModel() {
        private val _state = MutableStateFlow(AppearanceUiState())
        val state: StateFlow<AppearanceUiState> = _state.asStateFlow()

        init {
            viewModelScope.launch {
                settings.settings.collect { stored ->
                    _state.update { current ->
                        current.copy(themeMode = stored.themeMode, appTheme = stored.appTheme)
                    }
                }
            }
        }

        fun selectThemeMode(mode: ThemeMode) {
            viewModelScope.launch { settings.updateThemeMode(mode) }
        }

        fun selectAppTheme(theme: AppTheme) {
            viewModelScope.launch { settings.updateAppTheme(theme) }
        }
    }
