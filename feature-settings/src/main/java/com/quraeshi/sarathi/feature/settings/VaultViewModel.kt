package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.ConversationClock
import com.quraeshi.sarathi.core.model.vault.CredentialEntry
import com.quraeshi.sarathi.core.model.vault.CredentialError
import com.quraeshi.sarathi.core.model.vault.CredentialPolicy
import com.quraeshi.sarathi.core.model.vault.CredentialSecret
import com.quraeshi.sarathi.core.model.vault.CredentialTargetType
import com.quraeshi.sarathi.core.model.vault.CredentialVault
import com.quraeshi.sarathi.core.model.vault.VaultAuthState
import com.quraeshi.sarathi.core.model.vault.VaultLockoutPolicy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** Feedback shown on the vault screen. */
enum class VaultNotice {
    SAVED,
    INVALID_ENTRY,
    INVALID_SECRET,
    STORAGE_FAILED,
    REMOVED,
    CLEARED,
}

/** Everything the vault screen renders; secrets exist only transiently in dialogs. */
data class VaultUiState(
    val loading: Boolean = true,
    val locked: Boolean = true,
    val entries: List<CredentialEntry> = emptyList(),
    val notice: VaultNotice? = null,
    val authState: VaultAuthState = VaultAuthState.ALLOWED,
    val lockoutRemainingSeconds: Long = 0L,
    val confirmDeleteId: String? = null,
    val confirmClearAll: Boolean = false,
)

/** Locks, unlocks, and edits the encrypted credential vault. Secrets never enter this state. */
@HiltViewModel
class VaultViewModel
    @Inject
    constructor(
        private val vault: CredentialVault,
        private val clock: ConversationClock,
    ) : ViewModel() {
        private val policy = VaultLockoutPolicy()
        private val _state = MutableStateFlow(VaultUiState())
        val state: StateFlow<VaultUiState> = _state.asStateFlow()

        /** Called after the system biometric or device-credential prompt succeeds. */
        fun onUnlocked() {
            policy.recordSuccess()
            _state.update { state ->
                state.copy(
                    locked = false,
                    authState = VaultAuthState.ALLOWED,
                    lockoutRemainingSeconds = 0L,
                )
            }
            refreshEntries()
        }

        fun lock() {
            _state.update { state ->
                state.copy(locked = true, entries = emptyList(), confirmDeleteId = null, confirmClearAll = false)
            }
        }

        /** Records a failed authentication attempt; permanent system lockout blocks until restart. */
        fun onAuthFailure(permanent: Boolean = false) {
            val now = clock.now()
            policy.recordFailure(now, permanentLockout = permanent)
            refreshLockout(now)
        }

        /** Mirrors a system biometric lockout reported by the prompt. */
        fun onSystemLockout(permanent: Boolean) {
            val now = clock.now()
            policy.recordSystemLockout(now, permanent)
            refreshLockout(now)
        }

        /** Re-evaluates the cool-down so the unlock button re-enables when time passes. */
        fun refreshLockout(now: Long = clock.now()) {
            val authState = policy.stateAt(now)
            val remaining = (policy.remainingLockMillis(now) + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
            _state.update { state ->
                state.copy(
                    authState = authState,
                    lockoutRemainingSeconds = if (authState == VaultAuthState.LOCKED_OUT) remaining else 0L,
                )
            }
        }

        fun saveEntry(
            existingId: String?,
            label: String,
            targetType: CredentialTargetType,
            target: String,
            username: String,
            password: String,
        ) {
            val entry =
                CredentialEntry(
                    id = existingId ?: UUID.randomUUID().toString(),
                    label = label.trim(),
                    targetType = targetType,
                    target = target.trim(),
                )
            CredentialPolicy.validateEntry(entry)?.let { error ->
                _state.update { state -> state.copy(notice = error.toNotice()) }
                return
            }
            val secret = CredentialSecret(username = username, password = password)
            CredentialPolicy.validateSecret(secret)?.let {
                _state.update { state -> state.copy(notice = VaultNotice.INVALID_SECRET) }
                return
            }
            viewModelScope.launch {
                val result = vault.save(entry, secret)
                _state.update { state ->
                    state.copy(
                        notice = if (result == null) VaultNotice.SAVED else result.toNotice(),
                    )
                }
                refreshEntries()
            }
        }

        fun requestDelete(id: String) {
            _state.update { state -> state.copy(confirmDeleteId = id) }
        }

        fun cancelDelete() {
            _state.update { state -> state.copy(confirmDeleteId = null) }
        }

        fun confirmDelete() {
            val id = _state.value.confirmDeleteId ?: return
            _state.update { state -> state.copy(confirmDeleteId = null) }
            viewModelScope.launch {
                vault.remove(id)
                _state.update { state -> state.copy(notice = VaultNotice.REMOVED) }
                refreshEntries()
            }
        }

        fun requestClearAll() {
            _state.update { state -> state.copy(confirmClearAll = true) }
        }

        fun cancelClearAll() {
            _state.update { state -> state.copy(confirmClearAll = false) }
        }

        fun confirmClearAll() {
            _state.update { state -> state.copy(confirmClearAll = false) }
            viewModelScope.launch {
                vault.clear()
                _state.update { state -> state.copy(notice = VaultNotice.CLEARED, entries = emptyList()) }
            }
        }

        fun clearNotice() {
            _state.update { state -> state.copy(notice = null) }
        }

        private fun refreshEntries() {
            viewModelScope.launch {
                val entries = runCatching { vault.list() }.getOrDefault(emptyList())
                _state.update { state ->
                    if (state.locked) {
                        state.copy(loading = false, entries = emptyList())
                    } else {
                        state.copy(loading = false, entries = entries.sortedBy { entry -> entry.label.lowercase() })
                    }
                }
            }
        }

        private fun CredentialError.toNotice(): VaultNotice =
            when (this) {
                CredentialError.INVALID_ID,
                CredentialError.BLANK_LABEL,
                CredentialError.LABEL_TOO_LONG,
                CredentialError.INVALID_TARGET,
                -> VaultNotice.INVALID_ENTRY

                CredentialError.EMPTY_SECRET -> VaultNotice.INVALID_SECRET
                CredentialError.TOO_MANY_ENTRIES,
                CredentialError.STORAGE_FAILURE,
                -> VaultNotice.STORAGE_FAILED
            }

        private companion object {
            const val MILLIS_PER_SECOND = 1000L
        }
    }
