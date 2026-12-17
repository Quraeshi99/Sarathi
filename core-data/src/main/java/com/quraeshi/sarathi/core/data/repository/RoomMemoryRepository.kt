package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.db.MemoryDao
import com.quraeshi.sarathi.core.data.db.MemoryItemEntity
import com.quraeshi.sarathi.core.data.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Room-backed memory store.
 *
 * Writes happen on the IO dispatcher, and every write is cleaned by [MemoryRedactor] first so the
 * database never holds a password, a card number, or a key the user mentioned in passing.
 */
class RoomMemoryRepository
    @Inject
    constructor(
        private val dao: MemoryDao,
        private val clock: ConversationClock,
        private val redactor: MemoryRedactor,
        @IoDispatcher private val io: CoroutineDispatcher,
    ) : MemoryRepository {
        override fun observeMemories(): Flow<List<MemoryItem>> =
            dao
                .observeActive(now = clock.now())
                .map { rows -> rows.map(MemoryItemEntity::toItem) }
                .flowOn(io)

        override fun search(query: String): Flow<List<MemoryItem>> =
            dao
                .search(query.trim(), clock.now())
                .map { rows -> rows.map(MemoryItemEntity::toItem) }
                .flowOn(io)

        override suspend fun remember(
            text: String,
            category: MemoryCategory,
            sourceSessionId: Long?,
            expiresAt: Long?,
        ): RememberResult {
            val redaction = redactor.redact(text)
            if (redaction.status == RedactionStatus.REJECTED) {
                return RememberResult.Rejected
            }
            val entity =
                MemoryItemEntity(
                    category = category,
                    content = redaction.text,
                    sourceSessionId = sourceSessionId,
                    createdAt = clock.now(),
                    expiresAt = expiresAt,
                )
            val id = withContext(io) { dao.insert(entity) }
            return RememberResult.Stored(
                item = entity.copy(id = id).toItem(),
                redacted = redaction.status == RedactionStatus.REDACTED,
            )
        }

        override suspend fun edit(
            id: Long,
            text: String,
        ): MemoryEditResult {
            val redaction = redactor.redact(text)
            if (redaction.status == RedactionStatus.REJECTED) {
                return MemoryEditResult.Rejected
            }
            val changed = withContext(io) { dao.updateContent(id, redaction.text) }
            return if (changed > 0) {
                MemoryEditResult.Updated(redacted = redaction.status == RedactionStatus.REDACTED)
            } else {
                MemoryEditResult.NotFound
            }
        }

        override suspend fun setPinned(
            id: Long,
            pinned: Boolean,
        ) {
            withContext(io) { dao.setPinned(id, pinned) }
        }

        override suspend fun forget(id: Long) {
            withContext(io) { dao.delete(id) }
        }

        override suspend fun forgetAll() {
            withContext(io) { dao.deleteAll() }
        }

        override suspend fun count(): Int = withContext(io) { dao.count() }
    }

internal fun MemoryItemEntity.toItem(): MemoryItem =
    MemoryItem(
        id = id,
        category = category,
        text = content,
        pinned = pinned,
        createdAt = createdAt,
        expiresAt = expiresAt,
        sourceSessionId = sourceSessionId,
    )
