package com.quraeshi.sarathi.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Read and write access to executed agent steps. */
@Dao
interface StepDao {
    @Insert
    suspend fun insert(step: StepEntity): Long

    @Query("SELECT * FROM steps WHERE sessionId = :sessionId ORDER BY stepIndex ASC, id ASC")
    fun observeForSession(sessionId: Long): Flow<List<StepEntity>>
}
