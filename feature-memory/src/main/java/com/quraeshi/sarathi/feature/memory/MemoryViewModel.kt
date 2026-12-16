package com.quraeshi.sarathi.feature.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quraeshi.sarathi.core.data.repository.ActiveSessionStore
import com.quraeshi.sarathi.core.data.repository.ConversationRepository
import com.quraeshi.sarathi.core.data.repository.ConversationSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One conversation row on the memory screen. */
data class ConversationItem(
    val id: Long,
    val title: String,
    val preview: String,
    val startedAt: Long,
    val messageCount: Int,
    val isSideThread: Boolean,
)

/** Everything the memory screen renders. */
data class MemoryUiState(
    val loading: Boolean = true,
    val conversations: List<ConversationItem> = emptyList(),
    val pendingDelete: ConversationItem? = null,
)

/**
 * Shows the locally stored conversation history.
 *
 * Deletion is always two-step: the row asks first, then the confirmed id is removed with its
 * messages. Nothing here talks to a network.
 */
@HiltViewModel
class MemoryViewModel
    @Inject
    constructor(
        private val history: ConversationRepository,
        private val activeSession: ActiveSessionStore,
    ) : ViewModel() {
        private val _state = MutableStateFlow(MemoryUiState())
        val state: StateFlow<MemoryUiState> = _state.asStateFlow()

        init {
            viewModelScope.launch {
                history.observeConversations().collect { conversations ->
                    _state.update { current ->
                        current.copy(
                            loading = false,
                            conversations = conversations.map(ConversationSummary::toItem),
                        )
                    }
                }
            }
        }

        /** Opens a conversation in the chat screen on the next navigation. */
        fun open(id: Long) {
            activeSession.select(id)
        }

        fun requestDelete(item: ConversationItem) {
            _state.update { current -> current.copy(pendingDelete = item) }
        }

        fun cancelDelete() {
            _state.update { current -> current.copy(pendingDelete = null) }
        }

        fun confirmDelete() {
            val target = _state.value.pendingDelete ?: return
            _state.update { current -> current.copy(pendingDelete = null) }
            viewModelScope.launch {
                history.deleteSession(target.id)
                if (activeSession.sessionId.value == target.id) {
                    activeSession.select(null)
                }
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
