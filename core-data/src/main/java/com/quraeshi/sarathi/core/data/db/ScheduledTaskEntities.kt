package com.quraeshi.sarathi.core.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One reminder or automation stored on the phone. Enum fields are stored as stable strings. */
@Entity(
    tableName = "scheduled_tasks",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceSessionId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("triggerAt"),
        Index("sourceSessionId"),
    ],
)
data class ScheduledTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val title: String,
    val prompt: String = "",
    val triggerAt: Long,
    val recurrence: String,
    val status: String,
    val createdAt: Long,
    val lastRunAt: Long? = null,
    val lastRunStatus: String? = null,
    val lastRunReason: String? = null,
    val sourceSessionId: Long? = null,
)

/** One recorded trigger attempt, kept so the Scheduled screen can show a short history. */
@Entity(
    tableName = "scheduled_task_runs",
    foreignKeys = [
        ForeignKey(
            entity = ScheduledTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["taskId", "ranAt"])],
)
data class ScheduledTaskRunEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val status: String,
    val reason: String?,
    val scheduledFor: Long,
    val ranAt: Long,
)

/** History row joined with the task title so the screen renders in one query. */
data class ScheduledTaskRunRow(
    val id: Long,
    val taskId: Long,
    val taskTitle: String,
    val kind: String,
    val status: String,
    val reason: String?,
    val scheduledFor: Long,
    val ranAt: Long,
)
