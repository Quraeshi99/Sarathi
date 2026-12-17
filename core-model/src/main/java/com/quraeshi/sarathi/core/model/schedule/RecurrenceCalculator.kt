package com.quraeshi.sarathi.core.model.schedule

import java.time.DayOfWeek
import java.time.ZonedDateTime

/** Computes the next trigger time of a recurring task in its own time zone. */
object RecurrenceCalculator {
    /** Returns the next occurrence after [trigger], or null for a one-time task. */
    fun nextOccurrence(
        recurrence: TaskRecurrence,
        trigger: ZonedDateTime,
    ): ZonedDateTime? =
        when (recurrence) {
            TaskRecurrence.ONCE -> null
            TaskRecurrence.DAILY -> trigger.plusDays(1)
            TaskRecurrence.WEEKLY -> trigger.plusWeeks(1)
            TaskRecurrence.WEEKDAYS -> nextWeekday(trigger)
        }

    private fun nextWeekday(trigger: ZonedDateTime): ZonedDateTime {
        var candidate = trigger.plusDays(1)
        while (isWeekend(candidate.dayOfWeek)) {
            candidate = candidate.plusDays(1)
        }
        return candidate
    }

    /** True for Saturday and Sunday. */
    fun isWeekend(day: DayOfWeek): Boolean = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
}
