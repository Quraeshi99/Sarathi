package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.model.schedule.ScheduledTask
import com.quraeshi.sarathi.core.model.schedule.TaskStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ScheduledGroupingTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val now = millisAt(2026, 12, 17, 12, 0)

    @Test
    fun `active tasks split into today and later and paused stays separate`() {
        val tasks =
            listOf(
                task(1, millisAt(2026, 12, 17, 18, 0), TaskStatus.ACTIVE),
                task(2, millisAt(2026, 12, 19, 9, 0), TaskStatus.ACTIVE),
                task(3, millisAt(2026, 12, 17, 20, 0), TaskStatus.PAUSED),
            )

        val sections = groupUpcomingTasks(tasks, now, zone)

        assertEquals(listOf(1L), sections.today.map { it.id })
        assertEquals(listOf(2L), sections.later.map { it.id })
        assertEquals(listOf(3L), sections.paused.map { it.id })
        assertEquals(emptyList<ScheduledTask>(), sections.needsAttention)
    }

    @Test
    fun `a task dated earlier today stays under today and future ones keep time order`() {
        val tasks =
            listOf(
                task(1, millisAt(2026, 12, 18, 9, 0), TaskStatus.ACTIVE),
                task(2, millisAt(2026, 12, 17, 8, 0), TaskStatus.ACTIVE),
                task(3, millisAt(2026, 12, 18, 7, 0), TaskStatus.ACTIVE),
            )

        val sections = groupUpcomingTasks(tasks, now, zone)

        assertEquals(listOf(2L), sections.today.map { it.id })
        assertEquals(listOf(3L, 1L), sections.later.map { it.id })
    }

    @Test
    fun `missed blocked and failed tasks need attention and completed tasks disappear`() {
        val tasks =
            listOf(
                task(1, now, TaskStatus.MISSED),
                task(2, now, TaskStatus.BLOCKED),
                task(3, now, TaskStatus.FAILED),
                task(4, now, TaskStatus.COMPLETED),
            )

        val sections = groupUpcomingTasks(tasks, now, zone)

        assertEquals(listOf(1L, 2L, 3L), sections.needsAttention.map { it.id })
        assertEquals(emptyList<ScheduledTask>(), sections.today)
        assertEquals(emptyList<ScheduledTask>(), sections.later)
    }

    private fun task(
        id: Long,
        triggerAt: Long,
        status: TaskStatus,
    ) = ScheduledTask(
        id = id,
        title = "Task $id",
        triggerAt = triggerAt,
        status = status,
    )

    private fun millisAt(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
    ): Long =
        LocalDateTime
            .of(year, month, day, hour, minute)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
}
