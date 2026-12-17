package com.quraeshi.sarathi.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Reads and writes scheduled tasks and their short run history. */
@Dao
interface ScheduledTaskDao {
    @Query("SELECT * FROM scheduled_tasks ORDER BY triggerAt ASC, id ASC")
    fun observeAll(): Flow<List<ScheduledTaskEntity>>

    @Query("SELECT * FROM scheduled_tasks WHERE id = :id")
    suspend fun find(id: Long): ScheduledTaskEntity?

    @Query("SELECT * FROM scheduled_tasks ORDER BY triggerAt ASC, id ASC")
    suspend fun all(): List<ScheduledTaskEntity>

    @Query("SELECT * FROM scheduled_tasks WHERE status = 'ACTIVE' ORDER BY triggerAt ASC, id ASC")
    suspend fun active(): List<ScheduledTaskEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(task: ScheduledTaskEntity): Long

    @Update
    suspend fun update(task: ScheduledTaskEntity)

    @Query("UPDATE scheduled_tasks SET status = :status WHERE id = :id")
    suspend fun setStatus(
        id: Long,
        status: String,
    )

    @Query("DELETE FROM scheduled_tasks WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insertRun(run: ScheduledTaskRunEntity)

    @Query(
        """
        SELECT r.id AS id,
               r.taskId AS taskId,
               t.title AS taskTitle,
               t.kind AS kind,
               r.status AS status,
               r.reason AS reason,
               r.scheduledFor AS scheduledFor,
               r.ranAt AS ranAt
          FROM scheduled_task_runs r
          JOIN scheduled_tasks t ON t.id = r.taskId
         ORDER BY r.ranAt DESC, r.id DESC
         LIMIT :limit
        """,
    )
    fun observeRuns(limit: Int): Flow<List<ScheduledTaskRunRow>>

    @Query(
        """
        DELETE FROM scheduled_task_runs
         WHERE id NOT IN (
             SELECT id FROM scheduled_task_runs ORDER BY ranAt DESC, id DESC LIMIT :limit
         )
        """,
    )
    suspend fun trimRuns(limit: Int)

    @Query("DELETE FROM scheduled_task_runs WHERE taskId = :taskId")
    suspend fun deleteRunsFor(taskId: Long)

    /** Every recorded run, newest first, for local export and storage reporting. */
    @Query(
        """
        SELECT r.id AS id,
               r.taskId AS taskId,
               t.title AS taskTitle,
               t.kind AS kind,
               r.status AS status,
               r.reason AS reason,
               r.scheduledFor AS scheduledFor,
               r.ranAt AS ranAt
          FROM scheduled_task_runs r
          JOIN scheduled_tasks t ON t.id = r.taskId
         ORDER BY r.ranAt DESC, r.id DESC
        """,
    )
    suspend fun allRuns(): List<ScheduledTaskRunRow>
}
