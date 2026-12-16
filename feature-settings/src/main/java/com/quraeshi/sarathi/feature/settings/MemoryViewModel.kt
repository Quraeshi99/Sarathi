package com.quraeshi.sarathi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.MemoryItem
import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** How long the screen keeps its database subscription alive after it leaves the foreground. */
private const val SUBSCRIPTION_TIMEOUT_MILLIS = 5_000L

/** Everything the memory screen renders. */
data class MemoryUiState(
    val query: String = "",
    val items: List<MemoryItem> = emptyList(),
    val confirmDeleteAll: Boolean = false,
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
    ) : ViewModel() {
        private val query = MutableStateFlow("")
        private val confirmDeleteAll = MutableStateFlow(false)

        private val results =
            query.flatMapLatest { text ->
                if (text.isBlank()) memories.observeMemories() else memories.search(text)
            }

        val state: StateFlow<MemoryUiState> =
            combine(query, results, confirmDeleteAll) { text, items, confirm ->
                MemoryUiState(query = text, items = items, confirmDeleteAll = confirm)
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
    }
