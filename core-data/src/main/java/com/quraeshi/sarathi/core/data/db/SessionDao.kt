package com.quraeshi.sarathi.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Read and write access to conversations. */
@Dao
interface SessionDao {
    @Insert
    suspend fun insert(session: SessionEntity): Long

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC, id DESC LIMIT 1")
    suspend fun latest(): SessionEntity?

    /** Fills the list screen in one query: title, preview and message count per conversation. */
    @Query(
        """
        SELECT s.id AS id,
               s.title AS title,
               s.startedAt AS startedAt,
               s.threadType AS threadType,
               (SELECT m.content FROM messages m
                 WHERE m.sessionId = s.id
                 ORDER BY m.createdAt DESC, m.id DESC LIMIT 1) AS preview,
               (SELECT COUNT(*) FROM messages m WHERE m.sessionId = s.id) AS messageCount
          FROM sessions s
         ORDER BY s.startedAt DESC, s.id DESC
         LIMIT :limit
        """,
    )
    fun observeSummaries(limit: Int): Flow<List<SessionSummaryRow>>

    /** Names a conversation from its first user message, leaving an existing title untouched. */
    @Query("UPDATE sessions SET title = :title WHERE id = :id AND title = ''")
    suspend fun setTitleIfBlank(
        id: Long,
        title: String,
    )

    @Query("UPDATE sessions SET endedAt = :endedAt, outcome = :outcome, summary = :summary WHERE id = :id")
    suspend fun setOutcome(
        id: Long,
        endedAt: Long,
        outcome: SessionOutcome,
        summary: String?,
    )

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun delete(id: Long)
}
