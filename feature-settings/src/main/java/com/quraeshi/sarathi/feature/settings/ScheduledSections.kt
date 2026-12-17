package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.model.schedule.ScheduledTask
import com.quraeshi.sarathi.core.model.schedule.TaskStatus
import java.time.Instant
import java.time.ZoneId

/** Upcoming tasks split into the three groups shown above the history tab. */
data class ScheduledSections(
    val today: List<ScheduledTask> = emptyList(),
    val later: List<ScheduledTask> = emptyList(),
    val paused: List<ScheduledTask> = emptyList(),
    val needsAttention: List<ScheduledTask> = emptyList(),
)

/**
 * Splits tasks into Today, Later, Paused, and Needs attention.
 *
 * A failed, blocked, or missed one-time task has no future run, so it moves to Needs attention
 * where it can be retried instead of looking like a live reminder. Completed tasks are left to
 * history. Active tasks keep soonest-first order, and a task dated before today stays under Today
 * so nothing silently disappears.
 */
fun groupUpcomingTasks(
    tasks: List<ScheduledTask>,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): ScheduledSections {
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val todayItems = mutableListOf<ScheduledTask>()
    val laterItems = mutableListOf<ScheduledTask>()
    val pausedItems = mutableListOf<ScheduledTask>()
    val attentionItems = mutableListOf<ScheduledTask>()
    tasks.forEach { task ->
        when {
            task.status == TaskStatus.PAUSED -> pausedItems += task
            task.status == TaskStatus.ACTIVE &&
                Instant.ofEpochMilli(task.triggerAt).atZone(zone).toLocalDate() <= today -> todayItems += task
            task.status == TaskStatus.ACTIVE -> laterItems += task
            task.status == TaskStatus.MISSED || task.status == TaskStatus.BLOCKED || task.status == TaskStatus.FAILED ->
                attentionItems += task
            else -> Unit
        }
    }
    val order = compareBy<ScheduledTask>({ it.triggerAt }, { it.id })
    return ScheduledSections(
        today = todayItems.sortedWith(order),
        later = laterItems.sortedWith(order),
        paused = pausedItems.sortedWith(order),
        needsAttention = attentionItems.sortedWith(order),
    )
}
