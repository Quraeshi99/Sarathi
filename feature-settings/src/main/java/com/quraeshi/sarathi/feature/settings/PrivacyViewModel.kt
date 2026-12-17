package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.ConversationClock
import com.quraeshi.sarathi.core.data.repository.LocalDataExporter
import com.quraeshi.sarathi.core.data.repository.LocalStorageManager
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.data.repository.StorageUsage
import com.quraeshi.sarathi.core.model.settings.StorageLimits
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

/** Short outcome message shown at the top of the Privacy screen. */
enum class PrivacyNotice {
    EXPORT_SAVED,
    EXPORT_FAILED,
    EXPORT_CANCELLED,
    PRUNED,
    PRUNE_INCOMPLETE,
}

/** Everything the Privacy and data screen renders. */
data class PrivacyUiState(
    val loading: Boolean = true,
    val usage: StorageUsage? = null,
    val limits: StorageLimits = StorageLimits(),
    val confirmExport: Boolean = false,
    val exportJson: String? = null,
    val exporting: Boolean = false,
    val notice: PrivacyNotice? = null,
)

/**
 * Drives local export and storage limits.
 *
 * Export never starts without an explicit confirmation dialog, then hands the assembled JSON to
 * the screen so it can be written to the file the user picked. Changing a limit saves it and runs
 * one pruning pass immediately, so the screen always reflects the enforced state.
 */
@HiltViewModel
class PrivacyViewModel
    @Inject
    constructor(
        private val settings: SettingsRepository,
        private val storage: LocalStorageManager,
        private val exporter: LocalDataExporter,
        private val clock: ConversationClock,
    ) : ViewModel() {
        private val _state = MutableStateFlow(PrivacyUiState())
        val state: StateFlow<PrivacyUiState> = _state.asStateFlow()

        init {
            viewModelScope.launch {
                settings.settings
                    .map { current -> current.storageLimits }
                    .distinctUntilChanged()
                    .collect { limits ->
                        _state.update { current -> current.copy(limits = limits) }
                        refreshUsage(limits)
                    }
            }
        }

        fun requestExport() {
            if (!_state.value.exporting) {
                _state.update { current -> current.copy(confirmExport = true) }
            }
        }

        fun dismissExport() {
            _state.update { current -> current.copy(confirmExport = false) }
        }

        /** Called only after the user confirms the dialog; builds the JSON off the main thread. */
        fun confirmExport() {
            _state.update { current -> current.copy(confirmExport = false, exporting = true) }
            viewModelScope.launch {
                val json = runCatching { exporter.exportJson(clock.now()) }.getOrNull()
                if (json == null) {
                    _state.update { current ->
                        current.copy(exporting = false, notice = PrivacyNotice.EXPORT_FAILED)
                    }
                } else {
                    _state.update { current -> current.copy(exportJson = json) }
                }
            }
        }

        /** Called by the screen once the document picker returned and writing finished or failed. */
        fun onExportWritten(success: Boolean) {
            _state.update { current ->
                current.copy(
                    exportJson = null,
                    exporting = false,
                    notice = if (success) PrivacyNotice.EXPORT_SAVED else PrivacyNotice.EXPORT_FAILED,
                )
            }
        }

        /** Called when the user backs out of the document picker without choosing a file. */
        fun onExportCancelled() {
            _state.update { current ->
                current.copy(
                    exportJson = null,
                    exporting = false,
                    notice = PrivacyNotice.EXPORT_CANCELLED,
                )
            }
        }

        fun onLimitsChange(limits: StorageLimits) {
            val safe =
                StorageLimits.sanitized(
                    maxDatabaseBytes = limits.maxDatabaseBytes,
                    memoryRetentionDays = limits.memoryRetentionDays,
                    scheduledHistoryLimit = limits.scheduledHistoryLimit,
                )
            _state.update { current -> current.copy(limits = safe, loading = true) }
            viewModelScope.launch {
                runCatching { settings.updateStorageLimits(safe) }
                applyPrune(safe)
            }
        }

        fun pruneNow() {
            val limits = _state.value.limits
            _state.update { current -> current.copy(loading = true) }
            viewModelScope.launch { applyPrune(limits) }
        }

        fun clearNotice() {
            _state.update { current -> current.copy(notice = null) }
        }

        private suspend fun applyPrune(limits: StorageLimits) {
            val report = runCatching { storage.prune(limits) }.getOrNull()
            val usage = runCatching { storage.usage(limits) }.getOrNull()
            _state.update { current ->
                current.copy(
                    loading = false,
                    usage = usage ?: current.usage,
                    notice =
                        if (report?.withinLimit == false) {
                            PrivacyNotice.PRUNE_INCOMPLETE
                        } else {
                            PrivacyNotice.PRUNED
                        },
                )
            }
        }

        private suspend fun refreshUsage(limits: StorageLimits) {
            val usage = runCatching { storage.usage(limits) }.getOrNull()
            _state.update { current ->
                current.copy(
                    loading = false,
                    usage = usage ?: current.usage,
                )
            }
        }
    }

/** Human-readable local database size, stable across locales for tests. */
fun formatStorageSize(bytes: Long): String {
    val megabyte = BYTES_PER_KILOBYTE * BYTES_PER_KILOBYTE
    return if (bytes >= megabyte) {
        String.format(Locale.US, "%.1f MB", bytes / megabyte)
    } else {
        String.format(Locale.US, "%.1f KB", bytes / BYTES_PER_KILOBYTE)
    }
}

private const val BYTES_PER_KILOBYTE = 1024.0
