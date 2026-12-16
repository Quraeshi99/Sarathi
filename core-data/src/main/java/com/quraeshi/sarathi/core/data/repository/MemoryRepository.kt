package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import kotlinx.coroutines.flow.Flow

/** One memory item as the UI reads it. */
data class MemoryItem(
    val id: Long,
    val category: MemoryCategory,
    val text: String,
    val pinned: Boolean,
    val createdAt: Long,
    val expiresAt: Long?,
    val sourceSessionId: Long?,
)

/** Outcome of a request to remember something. */
sealed interface RememberResult {
    /** The text was stored, possibly with secret-looking parts replaced by placeholders. */
    data class Stored(
        val item: MemoryItem,
        val redacted: Boolean,
    ) : RememberResult

    /** Nothing was stored because the text was empty or entirely sensitive. */
    data object Rejected : RememberResult
}

/**
 * Durable facts about the user, kept on this phone only.
 *
 * Nothing here has an upload path. Text passes through [MemoryRedactor] before it is written, so a
 * password or a key the user typed in passing never reaches the database in clear form.
 */
interface MemoryRepository {
    /** Every memory that has not expired, pinned first and then newest first. */
    fun observeMemories(): Flow<List<MemoryItem>>

    /** Case-insensitive text search over stored memories. */
    fun search(query: String): Flow<List<MemoryItem>>

    /** Cleans and stores one memory, rejecting text that is empty or entirely sensitive. */
    suspend fun remember(
        text: String,
        category: MemoryCategory = MemoryCategory.FACT,
        sourceSessionId: Long? = null,
        expiresAt: Long? = null,
    ): RememberResult

    suspend fun setPinned(
        id: Long,
        pinned: Boolean,
    )

    /** Removes one memory from the device. */
    suspend fun forget(id: Long)

    /** Removes every memory from the device. */
    suspend fun forgetAll()

    suspend fun count(): Int

    companion object {
        /** Longer notes are cut down so one memory cannot grow into a whole transcript. */
        const val MAX_CONTENT_LENGTH = 500
    }
}
