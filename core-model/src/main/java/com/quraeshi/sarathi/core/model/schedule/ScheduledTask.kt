package com.quraeshi.sarathi.core.model.schedule

/** What a scheduled item does when its trigger time arrives. */
enum class TaskKind {
    /** Shows a local notification. */
    REMINDER,

    /** Invokes the agent runtime through the foreground-safe entry point. */
    AUTOMATION,
}

/** How often a scheduled item repeats. */
enum class TaskRecurrence {
    ONCE,
    DAILY,
    WEEKLY,
    WEEKDAYS,
}

/** Lifecycle state of a scheduled item. */
enum class TaskStatus {
    /** Waiting for its trigger time. */
    ACTIVE,

    /** Kept on the list but not scheduled. */
    PAUSED,

    /** Finished once, or no future occurrence remains. */
    COMPLETED,

    /** The last run was refused by a safety check. */
    BLOCKED,

    /** The trigger time passed before the device could run it. */
    MISSED,

    /** The last run failed. */
    FAILED,
}

/** Result recorded for one run of a scheduled item. */
enum class ScheduledRunStatus {
    SUCCEEDED,
    BLOCKED,
    MISSED,
    FAILED,
}

/**
 * One reminder or user-approved automation stored on the device.
 *
 * [triggerAt] is the next trigger time in epoch milliseconds. Recurring items move [triggerAt]
 * forward after each run instead of keeping a separate next-run column.
 */
data class ScheduledTask(
    val id: Long,
    val kind: TaskKind = TaskKind.REMINDER,
    val title: String,
    val prompt: String = "",
    val triggerAt: Long,
    val recurrence: TaskRecurrence = TaskRecurrence.ONCE,
    val status: TaskStatus = TaskStatus.ACTIVE,
    val createdAt: Long = 0L,
    val lastRunAt: Long? = null,
    val lastRunStatus: ScheduledRunStatus? = null,
    val lastRunReason: String? = null,
    val sourceSessionId: Long? = null,
) {
    /** True while the item still has a future run to deliver. */
    val isLive: Boolean
        get() = status == TaskStatus.ACTIVE || status == TaskStatus.PAUSED

    companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MAX_PROMPT_LENGTH = 500
    }
}

/**
 * Schedules and cancels local work for one task.
 *
 * Kept in `:core-model` so UI and data layers can ask for scheduling without depending on
 * WorkManager; the implementation lives in `:service-scheduler`.
 */
interface TaskScheduler {
    /** Replaces any pending work for [task] with one that fires at its current trigger time. */
    suspend fun schedule(task: ScheduledTask)

    /** Cancels pending work for [taskId]. */
    suspend fun cancel(taskId: Long)

    /** Cancels nothing and re-enqueues every active task, used after reboot or a clock change. */
    suspend fun reconcile()
}
