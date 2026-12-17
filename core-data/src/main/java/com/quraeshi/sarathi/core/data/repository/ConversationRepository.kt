package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MessageAuthor
import com.quraeshi.sarathi.core.data.db.SessionOutcome
import com.quraeshi.sarathi.core.data.db.StepOutcome
import com.quraeshi.sarathi.core.data.db.ThreadType
import kotlinx.coroutines.flow.Flow

/** Which kind of thread the history list should show. */
enum class ThreadFilter {
    ALL,
    MAIN,
    SIDE,
}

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

    /**
     * Most recent conversations with a preview, newest first.
     *
     * [query] matches the title or any message in the conversation, ignoring case. [filter]
     * narrows the list to main chats or side chats.
     */
    fun observeConversations(
        limit: Int = DEFAULT_LIMIT,
        query: String = "",
        filter: ThreadFilter = ThreadFilter.ALL,
    ): Flow<List<ConversationSummary>>

    /** Id of the most recently started conversation, or null before the first message. */
    suspend fun latestSessionId(): Long?

    /** Creates an empty conversation of [threadType] with an optional [title] and returns its id. */
    suspend fun startSession(
        threadType: ThreadType = ThreadType.MAIN,
        title: String = "",
    ): Long

    /** Replaces a conversation's title with a cleaned, bounded version; blank input is ignored. */
    suspend fun renameSession(
        sessionId: Long,
        title: String,
    )

    /** One-shot read of a conversation's messages, oldest first. */
    suspend fun messagesForSession(sessionId: Long): List<StoredMessage>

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

    /**
     * Copies the selected messages from the side thread [sourceSessionId] into
     * [targetSessionId], adds a system audit line naming the source, and returns how many
     * messages were copied. Secrets are masked again on the way across.
     */
    suspend fun mergeMessages(
        sourceSessionId: Long,
        targetSessionId: Long,
        messageIds: List<Long>,
    ): Int

    /** Removes a conversation and, by cascade, its messages and steps. */
    suspend fun deleteSession(sessionId: Long)

    companion object {
        const val DEFAULT_LIMIT = 50

        /** A conversation title is the first user message, shortened to something a list can show. */
        const val TITLE_MAX_LENGTH = 60
    }
}
