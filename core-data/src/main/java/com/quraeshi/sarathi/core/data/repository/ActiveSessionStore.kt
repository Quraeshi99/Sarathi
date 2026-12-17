package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.SessionOutcome
import com.quraeshi.sarathi.core.data.db.ThreadType
import com.quraeshi.sarathi.core.data.di.ApplicationScope
import com.quraeshi.sarathi.core.data.di.IoDispatcher
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remembers which conversation is open right now.
 *
 * On a cold start it resumes the most recent conversation, but a user choice always wins: starting
 * a new chat or opening one from history switches the selection at once, before any database write
 * finishes, so the chat screen reacts immediately instead of waiting on disk.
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

        private val mutex = Mutex()
        private val restored = CompletableDeferred<Unit>()

        @Volatile
        private var userPicked = false

        init {
            scope.launch {
                try {
                    // Read first, then decide: the user may have started a new chat while the
                    // database was still answering, and that choice must win.
                    val latest = repository.latestSessionId()
                    if (!userPicked) {
                        _sessionId.value = latest
                    }
                } finally {
                    restored.complete(Unit)
                }
            }
        }

        /** Switches to a conversation, or clears the selection to begin a new chat. */
        fun select(id: Long?) {
            userPicked = true
            _sessionId.value = id
        }

        /** Returns the open conversation, creating one when none is selected. */
        suspend fun ensureSession(): Long {
            restored.await()
            return mutex.withLock {
                _sessionId.value ?: repository.startSession().also { created -> select(created) }
            }
        }

        /** Creates a side chat, selects it at once and returns its id. */
        suspend fun startSideChat(title: String = ""): Long {
            restored.await()
            return repository.startSession(ThreadType.SIDE, title).also { created -> select(created) }
        }

        /**
         * Clears the screen for a new chat first, then closes the previous conversation.
         *
         * The order matters: the selection is cleared synchronously so the chat screen cannot flash
         * the old messages back while the database write is still running.
         */
        suspend fun startNewChat() {
            restored.await()
            val previous =
                mutex.withLock {
                    val open = _sessionId.value
                    select(null)
                    open
                }
            if (previous != null) {
                // The screen has already moved on, so a failed close must not crash the app.
                runCatching {
                    withContext(io) { repository.finishSession(previous, SessionOutcome.COMPLETED) }
                }
            }
        }
    }
