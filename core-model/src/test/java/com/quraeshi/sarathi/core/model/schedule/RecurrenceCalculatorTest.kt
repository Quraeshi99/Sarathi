package com.quraeshi.sarathi.core.model.schedule

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class RecurrenceCalculatorTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun `a one-time task has no next occurrence`() {
        val trigger = ZonedDateTime.of(2026, 12, 17, 9, 0, 0, 0, zone)

        assertNull(RecurrenceCalculator.nextOccurrence(TaskRecurrence.ONCE, trigger))
    }

    @Test
    fun `daily keeps the local time across a time-zone offset change`() {
        val trigger = ZonedDateTime.of(2026, 12, 17, 9, 0, 0, 0, zone)

        val next = RecurrenceCalculator.nextOccurrence(TaskRecurrence.DAILY, trigger)

        assertEquals(ZonedDateTime.of(2026, 12, 18, 9, 0, 0, 0, zone), next)
    }

    @Test
    fun `weekly adds seven days and weekdays skip the weekend`() {
        val friday = ZonedDateTime.of(2026, 12, 18, 18, 0, 0, 0, zone)

        assertEquals(
            ZonedDateTime.of(2026, 12, 25, 18, 0, 0, 0, zone),
            RecurrenceCalculator.nextOccurrence(TaskRecurrence.WEEKLY, friday),
        )
        assertEquals(
            ZonedDateTime.of(2026, 12, 21, 18, 0, 0, 0, zone),
            RecurrenceCalculator.nextOccurrence(TaskRecurrence.WEEKDAYS, friday),
        )
    }

    @Test
    fun `next occurrence keeps the wall clock time in the task zone`() {
        val trigger = ZonedDateTime.of(2026, 3, 28, 9, 30, 0, 0, ZoneId.of("Europe/Berlin"))

        val next = RecurrenceCalculator.nextOccurrence(TaskRecurrence.DAILY, trigger)

        assertEquals(9, next?.hour)
        assertEquals(30, next?.minute)
    }
}
