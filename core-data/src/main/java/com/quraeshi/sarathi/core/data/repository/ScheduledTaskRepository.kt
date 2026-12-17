package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.model.schedule.ScheduledRunStatus
import com.quraeshi.sarathi.core.model.schedule.ScheduledTask
import com.quraeshi.sarathi.core.model.schedule.TaskKind
import com.quraeshi.sarathi.core.model.schedule.TaskRecurrence
import kotlinx.coroutines.flow.Flow

/** One recorded trigger attempt shown in the Scheduled screen history. */
data class ScheduledTaskRun(
    val id: Long,
    val taskId: Long,
    val taskTitle: String,
    val kind: TaskKind,
    val status: ScheduledRunStatus,
    val reason: String?,
    val scheduledFor: Long,
    val ranAt: Long,
)

/** Why a new task could not be saved. */
enum class ScheduledTaskError {
    EMPTY_TITLE,
    INVALID_TIME,
    ALREADY_EXISTS,
}

/** Outcome of creating or editing a scheduled task. */
sealed interface ScheduledTaskResult {
    data class Saved(
        val task: ScheduledTask,
    ) : ScheduledTaskResult

    data class Rejected(
        val error: ScheduledTaskError,
    ) : ScheduledTaskResult
}

/**
 * Stores reminders and user-approved automations and keeps their WorkManager alarms in sync.
 *
 * All validation happens here, before anything reaches the database or the scheduler, so a bad
 * time or blank title can never leave a half-scheduled task behind.
 */
interface ScheduledTaskRepository {
    /** Every task, soonest trigger first. */
    fun observeTasks(): Flow<List<ScheduledTask>>

    /** Recent trigger attempts across all tasks, newest first. */
    fun observeRuns(limit: Int = DEFAULT_HISTORY_LIMIT): Flow<List<ScheduledTaskRun>>

    suspend fun find(id: Long): ScheduledTask?

    suspend fun createReminder(
        title: String,
        triggerAt: Long,
        recurrence: TaskRecurrence = TaskRecurrence.ONCE,
        sourceSessionId: Long? = null,
    ): ScheduledTaskResult

    suspend fun createAutomation(
        title: String,
        prompt: String,
        triggerAt: Long,
        recurrence: TaskRecurrence = TaskRecurrence.ONCE,
        sourceSessionId: Long? = null,
    ): ScheduledTaskResult

    suspend fun update(
        id: Long,
        title: String,
        triggerAt: Long,
        recurrence: TaskRecurrence,
    ): ScheduledTaskResult

    suspend fun pause(id: Long)

    suspend fun resume(id: Long)

    /** Moves a task to [until] and makes it active again, used by notification snooze. */
    suspend fun snooze(
        id: Long,
        until: Long,
    )

    suspend fun delete(id: Long)

    /**
     * Records one attempt and moves the task forward: a recurring task gets its next trigger and
     * stays active, while a one-time task takes the outcome as its final status. The scheduler is
     * updated for recurring tasks, and old history beyond [historyLimit] is pruned.
     */
    suspend fun recordRun(
        taskId: Long,
        status: ScheduledRunStatus,
        reason: String?,
        ranAt: Long,
        historyLimit: Int = DEFAULT_HISTORY_LIMIT,
    ): ScheduledTask?

    companion object {
        const val DEFAULT_HISTORY_LIMIT = 100
    }
}
