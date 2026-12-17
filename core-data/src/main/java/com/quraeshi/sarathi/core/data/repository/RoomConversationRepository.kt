package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MessageAuthor
import com.quraeshi.sarathi.core.data.db.MessageDao
import com.quraeshi.sarathi.core.data.db.MessageEntity
import com.quraeshi.sarathi.core.data.db.SessionDao
import com.quraeshi.sarathi.core.data.db.SessionEntity
import com.quraeshi.sarathi.core.data.db.SessionOutcome
import com.quraeshi.sarathi.core.data.db.SessionSummaryRow
import com.quraeshi.sarathi.core.data.db.StepDao
import com.quraeshi.sarathi.core.data.db.StepEntity
import com.quraeshi.sarathi.core.data.db.ThreadType
import com.quraeshi.sarathi.core.data.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Supplies the current time so storage behaviour stays testable. */
fun interface ConversationClock {
    fun now(): Long
}

/**
 * Room-backed conversation history.
 *
 * Writes are serialised on the IO dispatcher, and reads are exposed as flows so the UI follows the
 * database instead of keeping a second copy of the conversation in memory.
 */
class RoomConversationRepository
    @Inject
    constructor(
        private val sessionDao: SessionDao,
        private val messageDao: MessageDao,
        private val stepDao: StepDao,
        private val clock: ConversationClock,
        private val transcriptRedactor: TranscriptRedactor,
        private val summarizer: SessionSummarizer,
        @IoDispatcher private val io: CoroutineDispatcher,
    ) : ConversationRepository {
        override fun observeMessages(sessionId: Long): Flow<List<StoredMessage>> =
            messageDao
                .observeForSession(sessionId)
                .map { rows -> rows.map(MessageEntity::toStored) }
                .flowOn(io)

        override fun observeConversations(
            limit: Int,
            query: String,
            filter: ThreadFilter,
        ): Flow<List<ConversationSummary>> {
            val type =
                when (filter) {
                    ThreadFilter.ALL -> null
                    ThreadFilter.MAIN -> ThreadType.MAIN.name
                    ThreadFilter.SIDE -> ThreadType.SIDE.name
                }
            return sessionDao
                .observeSummaries(limit = limit, query = query.trim(), threadType = type)
                .map { rows -> rows.map(SessionSummaryRow::toSummary) }
                .flowOn(io)
        }

        override suspend fun latestSessionId(): Long? = withContext(io) { sessionDao.latest()?.id }

        override suspend fun startSession(
            threadType: ThreadType,
            title: String,
        ): Long =
            withContext(io) {
                sessionDao.insert(
                    SessionEntity(
                        threadType = threadType,
                        title = conversationTitle(title),
                        startedAt = clock.now(),
                    ),
                )
            }

        override suspend fun renameSession(
            sessionId: Long,
            title: String,
        ) {
            val cleaned = conversationTitle(title)
            if (cleaned.isNotEmpty()) {
                withContext(io) { sessionDao.rename(sessionId, cleaned) }
            }
        }

        override suspend fun messagesForSession(sessionId: Long): List<StoredMessage> =
            withContext(io) { messageDao.messagesForSession(sessionId).map(MessageEntity::toStored) }

        override suspend fun appendUserMessage(
            sessionId: Long,
            text: String,
        ) {
            val safe = transcriptRedactor.redact(text).text
            withContext(io) {
                messageDao.insert(
                    MessageEntity(
                        sessionId = sessionId,
                        author = MessageAuthor.USER,
                        content = safe,
                        createdAt = clock.now(),
                    ),
                )
                val title = conversationTitle(safe)
                if (title.isNotEmpty()) {
                    sessionDao.setTitleIfBlank(sessionId, title)
                }
            }
        }

        override suspend fun appendAssistantMessage(
            sessionId: Long,
            text: String,
        ) {
            val safe = transcriptRedactor.redact(text).text
            withContext(io) {
                messageDao.insert(
                    MessageEntity(
                        sessionId = sessionId,
                        author = MessageAuthor.ASSISTANT,
                        content = safe,
                        createdAt = clock.now(),
                    ),
                )
            }
        }

        override suspend fun appendStep(
            sessionId: Long,
            step: StoredStep,
        ) {
            withContext(io) {
                stepDao.insert(
                    StepEntity(
                        sessionId = sessionId,
                        stepIndex = step.stepIndex,
                        actionType = step.actionType,
                        summary = step.summary,
                        outcome = step.outcome,
                        failureReason = step.failureReason,
                        createdAt = clock.now(),
                    ),
                )
            }
        }

        override suspend fun finishSession(
            sessionId: Long,
            outcome: SessionOutcome,
        ) {
            withContext(io) {
                val stored = messageDao.messagesForSession(sessionId).map(MessageEntity::toStored)
                sessionDao.setOutcome(sessionId, clock.now(), outcome, summarizer.summarize(stored))
            }
        }

        override suspend fun mergeMessages(
            sourceSessionId: Long,
            targetSessionId: Long,
            messageIds: List<Long>,
        ): Int {
            if (messageIds.isEmpty()) {
                return 0
            }
            return withContext(io) {
                val selected = messageDao.messagesByIds(sourceSessionId, messageIds)
                if (selected.isEmpty()) {
                    return@withContext 0
                }
                val base = clock.now()
                selected.forEachIndexed { index, message ->
                    messageDao.insert(
                        MessageEntity(
                            sessionId = targetSessionId,
                            author = message.author,
                            content = transcriptRedactor.redact(message.content).text,
                            createdAt = base + index,
                        ),
                    )
                }
                val sourceTitle = sessionDao.titleOf(sourceSessionId).orEmpty().ifBlank { "Side chat" }
                val audit = "Merged ${selected.size} message(s) from side chat: $sourceTitle"
                messageDao.insert(
                    MessageEntity(
                        sessionId = targetSessionId,
                        author = MessageAuthor.SYSTEM,
                        content = transcriptRedactor.redact(audit).text,
                        createdAt = base + selected.size,
                    ),
                )
                selected.size
            }
        }

        override suspend fun deleteSession(sessionId: Long) {
            withContext(io) { sessionDao.delete(sessionId) }
        }
    }

/**
 * Shortens a user message into a conversation title: one line, whitespace collapsed, bounded
 * length. Blank input stays blank so the title is set later by the first real message.
 */
fun conversationTitle(text: String): String {
    val collapsed = text.trim().replace(WHITESPACE, " ")
    if (collapsed.length <= ConversationRepository.TITLE_MAX_LENGTH) {
        return collapsed
    }
    val head = collapsed.take(ConversationRepository.TITLE_MAX_LENGTH - 1).trimEnd()
    return "$head$ELLIPSIS"
}

private fun MessageEntity.toStored(): StoredMessage =
    StoredMessage(id = id, author = author, text = content, createdAt = createdAt)

private fun SessionSummaryRow.toSummary(): ConversationSummary =
    ConversationSummary(
        id = id,
        title = title.ifBlank { preview.orEmpty() },
        preview = preview.orEmpty(),
        startedAt = startedAt,
        messageCount = messageCount,
        isSideThread = threadType == ThreadType.SIDE,
    )

private val WHITESPACE = Regex("\\s+")
private const val ELLIPSIS = "…"
