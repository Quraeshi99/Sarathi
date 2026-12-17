package com.quraeshi.sarathi.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Read and write access to the memory store. */
@Dao
interface MemoryDao {
    @Insert
    suspend fun insert(item: MemoryItemEntity): Long

    /** Every memory that has not expired yet, pinned first and then newest first. */
    @Query(
        """
        SELECT * FROM memory_items
         WHERE expiresAt IS NULL OR expiresAt > :now
         ORDER BY pinned DESC, createdAt DESC, id DESC
        """,
    )
    fun observeActive(now: Long): Flow<List<MemoryItemEntity>>

    /** Case-insensitive substring search over memories that have not expired yet. */
    @Query(
        """
        SELECT * FROM memory_items
         WHERE (expiresAt IS NULL OR expiresAt > :now)
           AND content LIKE '%' || :query || '%' COLLATE NOCASE
         ORDER BY pinned DESC, createdAt DESC, id DESC
        """,
    )
    fun search(
        query: String,
        now: Long,
    ): Flow<List<MemoryItemEntity>>

    /** One-shot active read used when resolving duplicates and conflicts on insert. */
    @Query(
        """
        SELECT * FROM memory_items
         WHERE expiresAt IS NULL OR expiresAt > :now
        """,
    )
    suspend fun active(now: Long): List<MemoryItemEntity>

    @Query("DELETE FROM memory_items WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM memory_items")
    suspend fun count(): Int

    /** Every memory row regardless of expiry, oldest first, for local export and pruning. */
    @Query("SELECT * FROM memory_items ORDER BY createdAt ASC, id ASC")
    suspend fun all(): List<MemoryItemEntity>

    /** Oldest non-pinned memories, used when the database exceeds its size ceiling. */
    @Query("SELECT * FROM memory_items WHERE pinned = 0 ORDER BY createdAt ASC, id ASC LIMIT :limit")
    suspend fun oldestUnpinned(limit: Int): List<MemoryItemEntity>

    /** Removes non-pinned memories older than [cutoff]; pinned items are never touched. */
    @Query("DELETE FROM memory_items WHERE pinned = 0 AND createdAt < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long): Int

    @Query("UPDATE memory_items SET content = :content WHERE id = :id")
    suspend fun updateContent(
        id: Long,
        content: String,
    ): Int

    @Query("UPDATE memory_items SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(
        id: Long,
        pinned: Boolean,
    )

    @Query("DELETE FROM memory_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM memory_items")
    suspend fun deleteAll()
}
