package com.quraeshi.sarathi.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Read and write access to messages. */
@Dao
interface MessageDao {
    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    fun observeForSession(sessionId: Long): Flow<List<MessageEntity>>

    /** One-shot read used when a session ends and its summary is written. */
    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    suspend fun messagesForSession(sessionId: Long): List<MessageEntity>

    @Query("SELECT COUNT(*) FROM messages WHERE sessionId = :sessionId")
    suspend fun countForSession(sessionId: Long): Int

    /** Selected messages of one conversation, oldest first, used when merging a side thread. */
    @Query(
        """
        SELECT * FROM messages
         WHERE sessionId = :sessionId AND id IN (:ids)
         ORDER BY createdAt ASC, id ASC
        """,
    )
    suspend fun messagesByIds(
        sessionId: Long,
        ids: List<Long>,
    ): List<MessageEntity>

    /** Every message across all sessions, oldest first, for local export. */
    @Query("SELECT * FROM messages ORDER BY sessionId ASC, createdAt ASC, id ASC")
    suspend fun allForExport(): List<MessageEntity>
}
