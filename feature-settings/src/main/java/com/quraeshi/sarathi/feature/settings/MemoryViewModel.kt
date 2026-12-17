package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.MemoryEditResult
import com.quraeshi.sarathi.core.data.repository.MemoryItem
import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** How long the screen keeps its database subscription alive after it leaves the foreground. */
private const val SUBSCRIPTION_TIMEOUT_MILLIS = 5_000L

/** Everything the memory screen renders. */
data class MemoryUiState(
    val query: String = "",
    val items: List<MemoryItem> = emptyList(),
    val confirmDeleteAll: Boolean = false,
    val editing: MemoryItem? = null,
    val editText: String = "",
    val editRejected: Boolean = false,
    val editFailed: Boolean = false,
    val automaticMemory: Boolean = true,
)

/**
 * Drives the memory screen from the on-device store.
 *
 * The list is a live database flow, so pinning, deleting or saving a new memory from the chat
 * updates the screen without a manual refresh. Delete-all always goes through a confirmation step
 * because it cannot be undone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MemoryViewModel
    @Inject
    constructor(
        private val memories: MemoryRepository,
        private val settings: SettingsRepository,
    ) : ViewModel() {
        private val query = MutableStateFlow("")
        private val confirmDeleteAll = MutableStateFlow(false)
        private val edit = MutableStateFlow<EditState?>(null)
        private val automaticMemory =
            settings.settings
                .map { current -> current.automaticMemory }
                .distinctUntilChanged()

        private val results =
            query.flatMapLatest { text ->
                if (text.isBlank()) memories.observeMemories() else memories.search(text)
            }

        val state: StateFlow<MemoryUiState> =
            combine(query, results, confirmDeleteAll, edit, automaticMemory) { text, items, confirm, editing, auto ->
                MemoryUiState(
                    query = text,
                    items = items,
                    confirmDeleteAll = confirm,
                    editing = editing?.item,
                    editText = editing?.text.orEmpty(),
                    editRejected = editing?.rejected == true,
                    editFailed = editing?.failed == true,
                    automaticMemory = auto,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MILLIS),
                initialValue = MemoryUiState(),
            )

        fun onQueryChange(value: String) {
            query.value = value
        }

        fun togglePin(item: MemoryItem) {
            viewModelScope.launch { memories.setPinned(item.id, !item.pinned) }
        }

        fun delete(item: MemoryItem) {
            viewModelScope.launch { memories.forget(item.id) }
        }

        fun onDeleteAllRequested() {
            confirmDeleteAll.value = true
        }

        fun onDeleteAllDismissed() {
            confirmDeleteAll.value = false
        }

        fun onDeleteAllConfirmed() {
            confirmDeleteAll.value = false
            viewModelScope.launch { memories.forgetAll() }
        }

        /** Persists the automatic memory switch; explicit "remember ..." is unaffected. */
        fun onAutomaticMemoryChange(enabled: Boolean) {
            viewModelScope.launch {
                runCatching { settings.updateAutomaticMemory(enabled) }
            }
        }

        /** Opens the editor with the current text of [item]. */
        fun onEditRequested(item: MemoryItem) {
            edit.value = EditState(item = item, text = item.text)
        }

        /** Keeps the draft; a previous error clears as soon as the user changes the text. */
        fun onEditTextChange(value: String) {
            edit.update { state -> state?.copy(text = value, rejected = false, failed = false) }
        }

        fun onEditDismissed() {
            edit.value = null
        }

        /** Saves the draft through the redacting repository and closes on success. */
        fun onEditSave() {
            val current = edit.value ?: return
            viewModelScope.launch {
                val result = runCatching { memories.edit(current.item.id, current.text) }.getOrNull()
                when (result) {
                    is MemoryEditResult.Updated, MemoryEditResult.NotFound -> edit.value = null
                    MemoryEditResult.Rejected -> edit.update { state -> state?.copy(rejected = true) }
                    null -> edit.update { state -> state?.copy(failed = true) }
                }
            }
        }

        private data class EditState(
            val item: MemoryItem,
            val text: String,
            val rejected: Boolean = false,
            val failed: Boolean = false,
        )
    }
