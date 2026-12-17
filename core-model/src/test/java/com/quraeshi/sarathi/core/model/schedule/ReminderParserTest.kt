package com.quraeshi.sarathi.core.model.schedule

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderParserTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val now = ZonedDateTime.of(2026, 12, 17, 10, 0, 0, 0, zone)

    @Test
    fun `a plain reminder parses title and time`() {
        val result = ReminderParser.parse("Remind me to drink water at 8 PM", now)

        val parsed = result as ReminderParseResult.Parsed
        assertEquals("drink water", parsed.title)
        assertEquals(TaskRecurrence.ONCE, parsed.recurrence)
        assertEquals(
            ZonedDateTime.of(2026, 12, 17, 20, 0, 0, 0, zone).toInstant().toEpochMilli(),
            parsed.triggerAt,
        )
    }

    @Test
    fun `a time that already passed today rolls to tomorrow when no date is given`() {
        val result = ReminderParser.parse("remind me to stretch at 8 am", now)

        val parsed = result as ReminderParseResult.Parsed
        assertEquals(
            ZonedDateTime.of(2026, 12, 18, 8, 0, 0, 0, zone).toInstant().toEpochMilli(),
            parsed.triggerAt,
        )
    }

    @Test
    fun `tomorrow and explicit ISO dates are used as given`() {
        val tomorrow = ReminderParser.parse("remind me tomorrow at 09:30 to call Alex", now)
        val iso = ReminderParser.parse("remind me on 2026-12-25 at 18:00 to buy gifts", now)

        assertEquals(
            ZonedDateTime.of(2026, 12, 18, 9, 30, 0, 0, zone).toInstant().toEpochMilli(),
            (tomorrow as ReminderParseResult.Parsed).triggerAt,
        )
        assertEquals("call Alex", tomorrow.title)
        assertEquals(
            ZonedDateTime.of(2026, 12, 25, 18, 0, 0, 0, zone).toInstant().toEpochMilli(),
            (iso as ReminderParseResult.Parsed).triggerAt,
        )
        assertEquals("buy gifts", iso.title)
    }

    @Test
    fun `relative reminders use minutes hours and seconds`() {
        val minutes = ReminderParser.parse("remind me in 15 minutes to stretch", now) as ReminderParseResult.Parsed
        val hours = ReminderParser.parse("remind me in 2 hours to check the oven", now) as ReminderParseResult.Parsed

        assertEquals(now.plusMinutes(15).toInstant().toEpochMilli(), minutes.triggerAt)
        assertEquals("stretch", minutes.title)
        assertEquals(now.plusHours(2).toInstant().toEpochMilli(), hours.triggerAt)
    }

    @Test
    fun `recurrence words set daily weekly and weekdays`() {
        val daily =
            ReminderParser.parse(
                "remind me every day at 8 am to take medicine",
                now,
            ) as ReminderParseResult.Parsed
        val weekly =
            ReminderParser.parse(
                "remind me every week at 8 pm to water plants",
                now,
            ) as ReminderParseResult.Parsed
        val weekdays =
            ReminderParser.parse("remind me every weekday at 9 am to check email", now) as ReminderParseResult.Parsed

        assertEquals(TaskRecurrence.DAILY, daily.recurrence)
        assertEquals("take medicine", daily.title)
        assertEquals(TaskRecurrence.WEEKLY, weekly.recurrence)
        assertEquals(TaskRecurrence.WEEKDAYS, weekdays.recurrence)
        assertEquals("check email", weekdays.title)
    }

    @Test
    fun `a weekday name schedules on or after that day`() {
        val friday =
            ReminderParser.parse(
                "remind me on friday at 5 pm to send report",
                now,
            ) as ReminderParseResult.Parsed

        assertEquals(
            ZonedDateTime.of(2026, 12, 18, 17, 0, 0, 0, zone).toInstant().toEpochMilli(),
            friday.triggerAt,
        )
    }

    @Test
    fun `hinglish phrasing is understood`() {
        val result = ReminderParser.parse("Mujhe yaad dilana ki 8 baje dawa lena", now)

        val parsed = result as ReminderParseResult.Parsed
        assertEquals(20, ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(parsed.triggerAt), zone).hour)
        assertTrue(parsed.title.contains("dawa"), parsed.title)
    }

    @Test
    fun `past explicit dates and today in the past are rejected`() {
        assertEquals(
            ReminderParseResult.Invalid(ReminderError.PAST_TIME),
            ReminderParser.parse("remind me on 2020-01-01 at 9 am to pay rent", now),
        )
        assertEquals(
            ReminderParseResult.Invalid(ReminderError.PAST_TIME),
            ReminderParser.parse("remind me today at 8 am to pay rent", now),
        )
    }

    @Test
    fun `invalid dates, invalid times, unsupported recurrence and missing time are rejected`() {
        assertEquals(
            ReminderParseResult.Invalid(ReminderError.INVALID_DATE),
            ReminderParser.parse("remind me on 2026-02-30 at 9 am to pay rent", now),
        )
        assertEquals(
            ReminderParseResult.Invalid(ReminderError.INVALID_TIME),
            ReminderParser.parse("remind me at 25:00 to pay rent", now),
        )
        assertEquals(
            ReminderParseResult.Invalid(ReminderError.UNSUPPORTED_RECURRENCE),
            ReminderParser.parse("remind me to pay rent every month at 9 am", now),
        )
        assertEquals(
            ReminderParseResult.Invalid(ReminderError.MISSING_TIME),
            ReminderParser.parse("remind me to pay rent", now),
        )
    }

    @Test
    fun `a reminder without a title is rejected and normal text is not a reminder`() {
        assertEquals(
            ReminderParseResult.Invalid(ReminderError.EMPTY_TITLE),
            ReminderParser.parse("remind me at 8 pm", now),
        )
        assertEquals(
            ReminderParseResult.NotAReminder,
            ReminderParser.parse("open settings", now),
        )
    }

    @Test
    fun `numbers in the title are not mistaken for the time`() {
        val result = ReminderParser.parse("remind me at 8 pm to read chapter 3", now) as ReminderParseResult.Parsed

        assertEquals("read chapter 3", result.title)
    }
}
