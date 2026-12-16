package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.SoulDao
import com.quraeshi.sarathi.core.data.db.SoulNoteEntity
import com.quraeshi.sarathi.core.data.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Room-backed store for the assistant's own rules.
 *
 * Writes happen on the IO dispatcher and are cleaned by [MemoryRedactor] first, so a rule can never
 * carry a password or a key into the database in clear form.
 */
class RoomSoulRepository
    @Inject
    constructor(
        private val dao: SoulDao,
        private val clock: ConversationClock,
        private val redactor: MemoryRedactor,
        @IoDispatcher private val io: CoroutineDispatcher,
    ) : SoulRepository {
        override fun observeNotes(): Flow<List<SoulNote>> =
            dao
                .observeAll()
                .map { rows -> rows.map(SoulNoteEntity::toNote) }
                .flowOn(io)

        override suspend fun add(text: String): SoulResult {
            val redaction = redactor.redact(text)
            if (redaction.status == RedactionStatus.REJECTED) {
                return SoulResult.Rejected
            }
            val entity =
                SoulNoteEntity(
                    content = redaction.text.take(SoulRepository.MAX_CONTENT_LENGTH),
                    createdAt = clock.now(),
                )
            val id = withContext(io) { dao.insert(entity) }
            return SoulResult.Stored(
                note = entity.copy(id = id).toNote(),
                redacted = redaction.status == RedactionStatus.REDACTED,
            )
        }

        override suspend fun forget(id: Long) {
            withContext(io) { dao.delete(id) }
        }

        override suspend fun forgetAll() {
            withContext(io) { dao.deleteAll() }
        }

        override suspend fun count(): Int = withContext(io) { dao.count() }
    }

internal fun SoulNoteEntity.toNote(): SoulNote =
    SoulNote(
        id = id,
        text = content,
        createdAt = createdAt,
    )
