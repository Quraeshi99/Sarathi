package com.quraeshi.sarathi.feature.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.agent.AgentAvailability
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Live status of every permission Sarathi uses. */
data class PermissionsUiState(
    val screenControl: Boolean = false,
    val microphone: Boolean = false,
    val notifications: Boolean = false,
    val overlay: Boolean = false,
)

/**
 * Reads permission status from Android and keeps it fresh.
 *
 * The app cannot toggle another app's permissions silently, so the screen pairs each status with
 * the one system page or in-app request that changes it. [refresh] runs on every resume because the
 * user comes back from a system screen after granting or revoking something.
 */
@HiltViewModel
class PermissionsViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val availability: AgentAvailability,
    ) : ViewModel() {
        private val _state = MutableStateFlow(PermissionsUiState())
        val state: StateFlow<PermissionsUiState> = _state.asStateFlow()

        init {
            viewModelScope.launch {
                availability.connected.collect { connected ->
                    _state.update { it.copy(screenControl = connected) }
                }
            }
            refresh()
        }

        /** Re-reads every permission that is not already observed as a flow. */
        fun refresh() {
            _state.update { current ->
                current.copy(
                    microphone = granted(Manifest.permission.RECORD_AUDIO),
                    notifications = NotificationManagerCompat.from(context).areNotificationsEnabled(),
                    overlay = Settings.canDrawOverlays(context),
                )
            }
        }

        private fun granted(permission: String): Boolean =
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
