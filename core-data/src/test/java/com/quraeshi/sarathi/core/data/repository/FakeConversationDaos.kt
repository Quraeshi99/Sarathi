package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MessageDao
import com.quraeshi.sarathi.core.data.db.MessageEntity
import com.quraeshi.sarathi.core.data.db.SessionDao
import com.quraeshi.sarathi.core.data.db.SessionEntity
import com.quraeshi.sarathi.core.data.db.SessionOutcome
import com.quraeshi.sarathi.core.data.db.SessionSummaryRow
import com.quraeshi.sarathi.core.data.db.StepDao
import com.quraeshi.sarathi.core.data.db.StepEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** In-memory stand-in for the Room message table, enough to test repository behaviour. */
internal class FakeMessageDao : MessageDao {
    val messages = mutableListOf<MessageEntity>()
    private var nextId = 1L

    override suspend fun insert(message: MessageEntity): Long {
        val id = nextId++
        messages += message.copy(id = id)
        return id
    }

    override fun observeForSession(sessionId: Long): Flow<List<MessageEntity>> =
        flowOf(
            messages
                .filter { message -> message.sessionId == sessionId }
                .sortedWith(compareBy({ it.createdAt }, { it.id })),
        )

    override suspend fun messagesForSession(sessionId: Long): List<MessageEntity> =
        messages
            .filter { message -> message.sessionId == sessionId }
            .sortedWith(compareBy({ it.createdAt }, { it.id }))

    override suspend fun countForSession(sessionId: Long): Int =
        messages.count { message -> message.sessionId == sessionId }

    override suspend fun messagesByIds(
        sessionId: Long,
        ids: List<Long>,
    ): List<MessageEntity> =
        messages
            .filter { message -> message.sessionId == sessionId && message.id in ids }
            .sortedWith(compareBy({ it.createdAt }, { it.id }))

    override suspend fun allForExport(): List<MessageEntity> =
        messages.sortedWith(compareBy({ it.sessionId }, { it.createdAt }, { it.id }))
}

/** In-memory stand-in for the Room session table. */
internal class FakeSessionDao(
    private val messages: FakeMessageDao,
) : SessionDao {
    private var nextId = 1L
    private val rows = mutableListOf<SessionEntity>()

    val sessions: List<SessionEntity> get() = rows.toList()

    override suspend fun insert(session: SessionEntity): Long {
        val id = nextId++
        rows += session.copy(id = id)
        return id
    }

    override suspend fun latest(): SessionEntity? = rows.maxWithOrNull(compareBy({ it.startedAt }, { it.id }))

    override fun observeSummaries(
        limit: Int,
        query: String,
        threadType: String?,
    ): Flow<List<SessionSummaryRow>> =
        flowOf(rows)
            .map { sessions ->
                sessions
                    .asSequence()
                    .filter { session -> threadType == null || session.threadType.name == threadType }
                    .filter { session -> matchesQuery(session, query) }
                    .sortedWith(compareByDescending<SessionEntity> { it.startedAt }.thenByDescending { it.id })
                    .take(limit)
                    .map { session -> session.toSummaryRow() }
                    .toList()
            }

    override suspend fun find(id: Long): SessionEntity? = rows.firstOrNull { session -> session.id == id }

    override suspend fun titleOf(id: Long): String? = find(id)?.title

    override suspend fun rename(
        id: Long,
        title: String,
    ) {
        replace(id) { session -> session.copy(title = title) }
    }

    private fun matchesQuery(
        session: SessionEntity,
        query: String,
    ): Boolean {
        if (query.isEmpty()) {
            return true
        }
        return session.title.contains(query, ignoreCase = true) ||
            messages.messages.any { message ->
                message.sessionId == session.id && message.content.contains(query, ignoreCase = true)
            }
    }

    override suspend fun setTitleIfBlank(
        id: Long,
        title: String,
    ) {
        replace(id) { session -> if (session.title.isEmpty()) session.copy(title = title) else session }
    }

    override suspend fun setOutcome(
        id: Long,
        endedAt: Long,
        outcome: SessionOutcome,
        summary: String?,
    ) {
        replace(id) { session -> session.copy(endedAt = endedAt, outcome = outcome, summary = summary) }
    }

    override suspend fun delete(id: Long) {
        rows.removeAll { session -> session.id == id }
    }

    override suspend fun allForExport(): List<SessionEntity> = rows.sortedWith(compareBy({ it.startedAt }, { it.id }))

    private fun SessionEntity.toSummaryRow(): SessionSummaryRow {
        val own = messages.messages.filter { message -> message.sessionId == id }
        val last = own.maxWithOrNull(compareBy({ it.createdAt }, { it.id }))
        return SessionSummaryRow(
            id = id,
            title = title,
            startedAt = startedAt,
            threadType = threadType,
            preview = last?.content,
            messageCount = own.size,
        )
    }

    private fun replace(
        id: Long,
        transform: (SessionEntity) -> SessionEntity,
    ) {
        val index = rows.indexOfFirst { session -> session.id == id }
        if (index >= 0) {
            rows[index] = transform(rows[index])
        }
    }
}

/** In-memory stand-in for the Room step table. */
internal class FakeStepDao : StepDao {
    val steps = mutableListOf<StepEntity>()
    private var nextId = 1L

    override suspend fun insert(step: StepEntity): Long {
        val id = nextId++
        steps += step.copy(id = id)
        return id
    }

    override fun observeForSession(sessionId: Long): Flow<List<StepEntity>> =
        flowOf(steps.filter { step -> step.sessionId == sessionId })
}
