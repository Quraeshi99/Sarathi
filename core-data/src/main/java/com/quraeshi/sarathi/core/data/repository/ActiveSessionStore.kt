package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.SessionOutcome
import com.quraeshi.sarathi.core.data.di.ApplicationScope
import com.quraeshi.sarathi.core.data.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remembers which conversation is open right now.
 *
 * On a cold start it resumes the most recent conversation; choosing a conversation in the history
 * screen or starting a new chat swaps the selection, and the chat screen follows it.
 */
@Singleton
class ActiveSessionStore
    @Inject
    constructor(
        private val repository: ConversationRepository,
        @ApplicationScope private val scope: CoroutineScope,
        @IoDispatcher private val io: CoroutineDispatcher,
    ) {
        private val _sessionId = MutableStateFlow<Long?>(null)

        /** The open conversation, or null when the next message should start a fresh one. */
        val sessionId: StateFlow<Long?> = _sessionId.asStateFlow()

        init {
            scope.launch {
                _sessionId.value = repository.latestSessionId()
            }
        }

        /** Switches to a conversation, or clears the selection to begin a new chat. */
        fun select(id: Long?) {
            _sessionId.value = id
        }

        /** Returns the open conversation, creating one when none is selected. */
        suspend fun ensureSession(): Long =
            _sessionId.value ?: repository.startSession().also { created -> select(created) }

        /** Closes the current conversation and starts a fresh one on the next message. */
        suspend fun startNewChat() {
            val previous = _sessionId.value
            if (previous != null) {
                withContext(io) { repository.finishSession(previous, SessionOutcome.COMPLETED) }
            }
            select(null)
        }
    }
