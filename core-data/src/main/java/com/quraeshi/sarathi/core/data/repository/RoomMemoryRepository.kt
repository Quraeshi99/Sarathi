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
            return if (redaction.status == RedactionStatus.REJECTED) {
                RememberResult.Rejected
            } else {
                withContext(io) {
                    storeCleaned(redaction, category, sourceSessionId, expiresAt)
                }
            }
        }

        /** Resolves duplicates and single-valued conflicts, then inserts when the new text wins. */
        private suspend fun storeCleaned(
            redaction: RedactionResult,
            category: MemoryCategory,
            sourceSessionId: Long?,
            expiresAt: Long?,
        ): RememberResult {
            val now = clock.now()
            val active = dao.active(now)
            val cleaned = redaction.text
            val normalized = normalizeMemoryText(cleaned)
            val duplicate = active.firstOrNull { item -> normalizeMemoryText(item.content) == normalized }
            return if (duplicate != null) {
                RememberResult.Stored(
                    item = duplicate.toItem(),
                    redacted = redaction.status == RedactionStatus.REDACTED,
                )
            } else {
                storeAfterConflictCheck(
                    redaction = redaction,
                    normalized = normalized,
                    active = active,
                    category = category,
                    sourceSessionId = sourceSessionId,
                    expiresAt = expiresAt,
                    now = now,
                )
            }
        }

        private suspend fun storeAfterConflictCheck(
            redaction: RedactionResult,
            normalized: String,
            active: List<MemoryItemEntity>,
            category: MemoryCategory,
            sourceSessionId: Long?,
            expiresAt: Long?,
            now: Long,
        ): RememberResult {
            val slot = memorySlot(redaction.text)
            val conflicts =
                if (slot == null) {
                    emptyList()
                } else {
                    active.filter { item ->
                        normalizeMemoryText(item.content) != normalized && memorySlot(item.content) == slot
                    }
                }
            val pinned =
                conflicts
                    .filter { item -> item.pinned }
                    .sortedWith(
                        compareByDescending<MemoryItemEntity> { item ->
                            item.createdAt
                        }.thenByDescending { it.id },
                    )
            return if (pinned.isNotEmpty()) {
                RememberResult.Conflict(kept = pinned.first().toItem())
            } else {
                val staleIds = conflicts.map { item -> item.id }
                if (staleIds.isNotEmpty()) {
                    dao.deleteByIds(staleIds)
                }
                val entity =
                    MemoryItemEntity(
                        category = category,
                        content = redaction.text,
                        sourceSessionId = sourceSessionId,
                        createdAt = now,
                        expiresAt = expiresAt,
                    )
                val id = dao.insert(entity)
                RememberResult.Stored(
                    item = entity.copy(id = id).toItem(),
                    redacted = redaction.status == RedactionStatus.REDACTED,
                )
            }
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
