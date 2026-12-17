package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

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

    /**
     * The new text names the same single-valued fact as a pinned memory, so the pinned one stays
     * and nothing was written.
     */
    data class Conflict(
        val kept: MemoryItem,
    ) : RememberResult
}

/** Outcome of editing an existing memory in place. */
sealed interface MemoryEditResult {
    /** The new text was stored, possibly with secret-looking parts masked. */
    data class Updated(
        val redacted: Boolean,
    ) : MemoryEditResult

    /** Nothing usable was left after masking, so the old text was kept. */
    data object Rejected : MemoryEditResult

    /** No memory with that id exists any more. */
    data object NotFound : MemoryEditResult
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

    /** Replaces the text of one existing memory after the same cleaning as [remember]. */
    suspend fun edit(
        id: Long,
        text: String,
    ): MemoryEditResult

    /**
     * Picks memories for one prompt by category, pinned status, keyword overlap, recency and id
     * within [MemoryQuery.budgetTokens]. Defaults to reading the active memories from this store.
     */
    suspend fun retrieve(query: MemoryQuery): RetrievedMemories =
        MemoryRetriever.retrieve(observeMemories().first(), query)

    /**
     * Cleans and stores one memory, rejecting text that is empty or entirely sensitive.
     *
     * An exact duplicate (ignoring case and spacing) is not stored twice. A different value for a
     * single-valued fact replaces unpinned older values, while a pinned value wins and is returned
     * as [RememberResult.Conflict].
     */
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
