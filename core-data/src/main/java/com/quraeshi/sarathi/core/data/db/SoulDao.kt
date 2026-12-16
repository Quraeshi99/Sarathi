package com.quraeshi.sarathi.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Read and write access to the assistant's own standing rules. */
@Dao
interface SoulDao {
    @Insert
    suspend fun insert(note: SoulNoteEntity): Long

    /** Newest rule first, because the most recent instruction is usually the one being checked. */
    @Query("SELECT * FROM soul_notes ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<SoulNoteEntity>>

    @Query("SELECT COUNT(*) FROM soul_notes")
    suspend fun count(): Int

    @Query("DELETE FROM soul_notes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM soul_notes")
    suspend fun deleteAll()
}
