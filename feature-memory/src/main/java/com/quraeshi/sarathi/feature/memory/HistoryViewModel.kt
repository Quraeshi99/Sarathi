package com.quraeshi.sarathi.feature.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.ActiveSessionStore
import com.quraeshi.sarathi.core.data.repository.ConversationClock
import com.quraeshi.sarathi.core.data.repository.ConversationRepository
import com.quraeshi.sarathi.core.data.repository.ConversationSummary
import com.quraeshi.sarathi.core.data.repository.ThreadFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One conversation row on the history screen. */
data class ConversationItem(
    val id: Long,
    val title: String,
    val preview: String,
    val startedAt: Long,
    val messageCount: Int,
    val isSideThread: Boolean,
)

/** Everything the history screen renders. */
data class HistoryUiState(
    val loading: Boolean = true,
    val query: String = "",
    val filter: ThreadFilter = ThreadFilter.ALL,
    val conversations: List<ConversationItem> = emptyList(),
    val sections: List<HistorySection> = emptyList(),
    val pendingDelete: ConversationItem? = null,
    val pendingRename: ConversationItem? = null,
    val renameText: String = "",
)

/**
 * Shows the locally stored chat history with search, thread filter and date grouping.
 *
 * Deletion is always two-step: the row asks first, then the confirmed id is removed with its
 * messages. Renaming and switching never talk to a network.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel
    @Inject
    constructor(
        private val history: ConversationRepository,
        private val activeSession: ActiveSessionStore,
        private val clock: ConversationClock,
    ) : ViewModel() {
        private val query = MutableStateFlow("")
        private val filter = MutableStateFlow(ThreadFilter.ALL)
        private val pendingDelete = MutableStateFlow<ConversationItem?>(null)
        private val pendingRename = MutableStateFlow<ConversationItem?>(null)
        private val renameText = MutableStateFlow("")
        private val _state = MutableStateFlow(HistoryUiState())
        val state: StateFlow<HistoryUiState> = _state.asStateFlow()

        init {
            viewModelScope.launch {
                observeList().collect(::renderList)
            }
            viewModelScope.launch {
                combine(pendingDelete, pendingRename, renameText) { deleting, renaming, text ->
                    Triple(deleting, renaming, text)
                }.collect { (deleting, renaming, text) ->
                    _state.update { current ->
                        current.copy(
                            pendingDelete = deleting,
                            pendingRename = renaming,
                            renameText = text,
                        )
                    }
                }
            }
        }

        fun onQueryChange(value: String) {
            query.value = value
            _state.update { current -> current.copy(query = value) }
        }

        fun onFilterChange(value: ThreadFilter) {
            filter.value = value
            _state.update { current -> current.copy(filter = value) }
        }

        /** Opens a conversation in the chat screen on the next navigation. */
        fun open(id: Long) {
            activeSession.select(id)
        }

        fun requestDelete(item: ConversationItem) {
            pendingDelete.value = item
        }

        fun cancelDelete() {
            pendingDelete.value = null
        }

        fun confirmDelete() {
            val target = pendingDelete.value ?: return
            pendingDelete.value = null
            viewModelScope.launch {
                history.deleteSession(target.id)
                if (activeSession.sessionId.value == target.id) {
                    activeSession.select(null)
                }
            }
        }

        fun requestRename(item: ConversationItem) {
            renameText.value = item.title
            pendingRename.value = item
        }

        fun onRenameTextChange(value: String) {
            renameText.value = value
        }

        fun cancelRename() {
            pendingRename.value = null
        }

        fun confirmRename() {
            val target = pendingRename.value ?: return
            val text = renameText.value
            pendingRename.value = null
            viewModelScope.launch { history.renameSession(target.id, text) }
        }

        private fun observeList() =
            combine(query, filter) { text, selected ->
                text to selected
            }.flatMapLatest { (text, selected) ->
                history.observeConversations(query = text, filter = selected)
            }

        private fun renderList(summaries: List<ConversationSummary>) {
            val items = summaries.map(ConversationSummary::toItem)
            val sections = groupConversationsByDate(items, clock.now())
            _state.update { current ->
                current.copy(
                    loading = false,
                    conversations = items,
                    sections = sections,
                )
            }
        }
    }

private fun ConversationSummary.toItem(): ConversationItem =
    ConversationItem(
        id = id,
        title = title,
        preview = preview,
        startedAt = startedAt,
        messageCount = messageCount,
        isSideThread = isSideThread,
    )
