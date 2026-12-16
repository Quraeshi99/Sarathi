package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MessageAuthor
import com.quraeshi.sarathi.core.data.db.SessionOutcome
import com.quraeshi.sarathi.core.data.db.StepOutcome
import kotlinx.coroutines.flow.Flow

/** A message as the UI reads it. */
data class StoredMessage(
    val id: Long,
    val author: MessageAuthor,
    val text: String,
    val createdAt: Long,
)

/** One row of the chat history list. */
data class ConversationSummary(
    val id: Long,
    val title: String,
    val preview: String,
    val startedAt: Long,
    val messageCount: Int,
    val isSideThread: Boolean,
)

/** One executed agent step, kept without screen contents. */
data class StoredStep(
    val stepIndex: Int,
    val actionType: String,
    val summary: String,
    val outcome: StepOutcome,
    val failureReason: String? = null,
)

/**
 * Local conversation history.
 *
 * Everything is stored on the device only; there is no upload path and no remote fallback.
 */
interface ConversationRepository {
    /** Messages of one conversation, oldest first. */
    fun observeMessages(sessionId: Long): Flow<List<StoredMessage>>

    /** Most recent conversations with a preview, newest first. */
    fun observeConversations(limit: Int = DEFAULT_LIMIT): Flow<List<ConversationSummary>>

    /** Id of the most recently started conversation, or null before the first message. */
    suspend fun latestSessionId(): Long?

    /** Creates an empty conversation and returns its id. */
    suspend fun startSession(): Long

    suspend fun appendUserMessage(
        sessionId: Long,
        text: String,
    )

    suspend fun appendAssistantMessage(
        sessionId: Long,
        text: String,
    )

    suspend fun appendStep(
        sessionId: Long,
        step: StoredStep,
    )

    suspend fun finishSession(
        sessionId: Long,
        outcome: SessionOutcome,
    )

    /** Removes a conversation and, by cascade, its messages and steps. */
    suspend fun deleteSession(sessionId: Long)

    companion object {
        const val DEFAULT_LIMIT = 50

        /** A conversation title is the first user message, shortened to something a list can show. */
        const val TITLE_MAX_LENGTH = 60
    }
}
