package com.quraeshi.sarathi.core.model.schedule

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException
import java.time.temporal.TemporalAdjusters

/** Why text that looks like a reminder could not be scheduled. */
enum class ReminderError {
    MISSING_TIME,
    INVALID_TIME,
    INVALID_DATE,
    PAST_TIME,
    EMPTY_TITLE,
    UNSUPPORTED_RECURRENCE,
}

/** Outcome of parsing one message as a reminder. */
sealed interface ReminderParseResult {
    /** A valid reminder ready for the confirmation card. */
    data class Parsed(
        val title: String,
        val triggerAt: Long,
        val recurrence: TaskRecurrence,
    ) : ReminderParseResult

    /** The message is a reminder request but needs a fix before it can be scheduled. */
    data class Invalid(
        val reason: ReminderError,
    ) : ReminderParseResult

    /** The message is an ordinary chat command, not a reminder request. */
    data object NotAReminder : ReminderParseResult
}

/**
 * Deterministic, offline reminder parser for English and common Hinglish phrasing.
 *
 * It understands "remind me to <title> at 8 pm", "remind me tomorrow at 09:30 to <title>",
 * "remind me in 15 minutes to <title>", ISO dates, weekday names, daily/weekly/weekday repeats,
 * and rejects past, malformed or title-less requests instead of guessing. All calculations use the
 * caller's time zone so tests and devices agree.
 */
object ReminderParser {
    private const val MAX_TITLE_CHARS = ScheduledTask.MAX_TITLE_LENGTH
    private const val HOURS_IN_HALF_DAY = 12
    private const val MAX_HOUR_24 = 23
    private const val MAX_MINUTE = 59
    private const val SECONDS_PER_MINUTE = 60.0
    private const val SECONDS_PER_HOUR = 3600.0

    private val PREFIXES =
        listOf(
            Regex("""^(?:please\s+)?remind\s+me(?:\s+(?:to|about|that|for))?\s+(.+)$""", RegexOption.IGNORE_CASE),
            Regex(
                """^(?:please\s+)?set\s+(?:a\s+)?reminder(?:\s+(?:to|about|for))?\s+(.+)$""",
                RegexOption.IGNORE_CASE,
            ),
            Regex(
                """^(?:mujhe\s+)?yaad\s+dilana(?:\s+(?:ki|to|about))?\s+(.+)$""",
                RegexOption.IGNORE_CASE,
            ),
        )
    private val UNSUPPORTED =
        Regex("""\b(every\s+month|monthly|every\s+year|yearly|har\s+mahine)\b""", RegexOption.IGNORE_CASE)
    private val RECURRENCE_DAILY = Regex("""\b(every\s+day|daily|har\s+din|roz)\b""", RegexOption.IGNORE_CASE)
    private val RECURRENCE_WEEKLY =
        Regex("""\b(every\s+week|weekly|har\s+hafta|har\s+hafte)\b""", RegexOption.IGNORE_CASE)
    private val RECURRENCE_WEEKDAYS = Regex("""\b(every\s+weekday|weekdays)\b""", RegexOption.IGNORE_CASE)
    private val RELATIVE =
        Regex("""\bin\s+(\d+)\s*(minutes?|mins?|hours?|hrs?|seconds?|secs?)\b""", RegexOption.IGNORE_CASE)
    private val ISO_DATE = Regex("""\b(\d{4}-\d{2}-\d{2})\b""")
    private val CLOCK =
        listOf(
            Regex("""\bat\s+(\d{1,2})(?::(\d{2}))?\s*(am|pm)?\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(\d{1,2})(?::(\d{2}))\s*(am|pm)?\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(\d{1,2})\s*(am|pm)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(\d{1,2})\s*baje\b""", RegexOption.IGNORE_CASE),
        )
    private val DAY_AFTER_TOMORROW = Regex("""\bday\s+after\s+tomorrow\b|\bparson\b""", RegexOption.IGNORE_CASE)
    private val TOMORROW = Regex("""\btomorrow\b|\bkal\b""", RegexOption.IGNORE_CASE)
    private val TODAY = Regex("""\btoday\b|\baaj\b""", RegexOption.IGNORE_CASE)
    private val WEEKDAY =
        Regex(
            """\b(?:on\s+|every\s+|next\s+)?(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\b""",
            RegexOption.IGNORE_CASE,
        )
    private val WHITESPACE = Regex("""\s+""")
    private val LEADING_FILLER = Regex("""^(?:on|at|by|to|about|that|for|ki)\s+""", RegexOption.IGNORE_CASE)
    private val EDGE_PUNCTUATION = Regex("""^[\s,.;:!?-]+|[\s,.;:!?-]+$""")

    /** Parses [text] relative to [now]; never throws on user input. */
    @Suppress("ReturnCount")
    fun parse(
        text: String,
        now: ZonedDateTime,
    ): ReminderParseResult {
        val body = bodyOf(text) ?: return ReminderParseResult.NotAReminder
        if (UNSUPPORTED.containsMatchIn(body)) {
            return ReminderParseResult.Invalid(ReminderError.UNSUPPORTED_RECURRENCE)
        }
        val recurrence = recurrenceOf(body)
        val relative = RELATIVE.find(body)
        if (relative != null) {
            val title = cleanTitle(body, parseRanges(body, relative, recurrence))
            if (title.isEmpty()) {
                return ReminderParseResult.Invalid(ReminderError.EMPTY_TITLE)
            }
            return parseRelative(relative, title, now, recurrence)
        }
        val clock = findTime(body) ?: return ReminderParseResult.Invalid(ReminderError.MISSING_TIME)
        if (clock.error != null || clock.time == null) {
            return ReminderParseResult.Invalid(clock.error ?: ReminderError.INVALID_TIME)
        }
        val title = cleanTitle(body, parseRanges(body, null, recurrence, clock.range))
        if (title.isEmpty()) {
            return ReminderParseResult.Invalid(ReminderError.EMPTY_TITLE)
        }
        val date = resolveDate(body, now, recurrence)
        if (date.error != null) {
            return ReminderParseResult.Invalid(date.error)
        }
        val combined = ZonedDateTime.of(date.date, clock.time, now.zone)
        val trigger = adjust(combined, date, now)
        return if (trigger == null) {
            ReminderParseResult.Invalid(ReminderError.PAST_TIME)
        } else {
            ReminderParseResult.Parsed(
                title = title,
                triggerAt = trigger.toInstant().toEpochMilli(),
                recurrence = recurrence,
            )
        }
    }

    private fun bodyOf(text: String): String? {
        val trimmed = text.trim()
        return PREFIXES.firstNotNullOfOrNull { pattern ->
            pattern
                .find(trimmed)
                ?.groupValues
                ?.get(1)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        }
    }

    private fun recurrenceOf(body: String): TaskRecurrence =
        when {
            RECURRENCE_WEEKDAYS.containsMatchIn(body) -> TaskRecurrence.WEEKDAYS
            RECURRENCE_DAILY.containsMatchIn(body) -> TaskRecurrence.DAILY
            RECURRENCE_WEEKLY.containsMatchIn(body) -> TaskRecurrence.WEEKLY
            else -> TaskRecurrence.ONCE
        }

    private fun parseRelative(
        match: MatchResult,
        title: String,
        now: ZonedDateTime,
        recurrence: TaskRecurrence,
    ): ReminderParseResult {
        val amount =
            match.groupValues[1].toLongOrNull()
                ?: return ReminderParseResult.Invalid(ReminderError.INVALID_TIME)
        val unit = match.groupValues[2].lowercase()
        val trigger =
            when {
                unit.startsWith("hour") || unit.startsWith("hr") ->
                    now.plusSeconds((amount * SECONDS_PER_HOUR).toLong())
                unit.startsWith("min") -> now.plusSeconds((amount * SECONDS_PER_MINUTE).toLong())
                else -> now.plusSeconds(amount)
            }
        return ReminderParseResult.Parsed(
            title = title,
            triggerAt = trigger.toInstant().toEpochMilli(),
            recurrence = recurrence,
        )
    }

    @Suppress("ReturnCount", "CyclomaticComplexMethod")
    private fun findTime(body: String): ParsedTime? {
        val match = CLOCK.firstNotNullOfOrNull { pattern -> pattern.find(body) } ?: return null
        val hour =
            match.groupValues[1].toIntOrNull()
                ?: return ParsedTime(null, ReminderError.INVALID_TIME, match.range)
        val minuteText = match.groupValues.getOrNull(2).orEmpty()
        val minute =
            if (minuteText.isEmpty()) {
                0
            } else {
                minuteText.toIntOrNull()
                    ?: return ParsedTime(null, ReminderError.INVALID_TIME, match.range)
            }
        if (minute > MAX_MINUTE) {
            return ParsedTime(null, ReminderError.INVALID_TIME, match.range)
        }
        val marker =
            match.groupValues.drop(1).lastOrNull { value ->
                value.equals("am", true) || value.equals("pm", true)
            }
        val isBaje = match.value.contains("baje", ignoreCase = true)
        val normalized =
            when {
                marker == null && hour in 0..MAX_HOUR_24 ->
                    if (isBaje && hour in 1 until HOURS_IN_HALF_DAY) hour + HOURS_IN_HALF_DAY else hour
                marker != null && hour in 1..HOURS_IN_HALF_DAY -> to24Hour(hour, marker)
                else -> null
            } ?: return ParsedTime(null, ReminderError.INVALID_TIME, match.range)
        return ParsedTime(LocalTime.of(normalized, minute), null, match.range)
    }

    private fun to24Hour(
        hour: Int,
        marker: String,
    ): Int =
        when {
            marker.equals("am", true) -> if (hour == HOURS_IN_HALF_DAY) 0 else hour
            hour == HOURS_IN_HALF_DAY -> HOURS_IN_HALF_DAY
            else -> hour + HOURS_IN_HALF_DAY
        }

    private fun resolveDate(
        body: String,
        now: ZonedDateTime,
        recurrence: TaskRecurrence,
    ): DateResult {
        val iso = ISO_DATE.find(body)
        if (iso != null) {
            return try {
                DateResult(LocalDate.parse(iso.value), specified = true)
            } catch (_: DateTimeParseException) {
                DateResult(now.toLocalDate(), specified = true, error = ReminderError.INVALID_DATE)
            }
        }
        val today = now.toLocalDate()
        return when {
            DAY_AFTER_TOMORROW.containsMatchIn(body) -> DateResult(today.plusDays(2), specified = true)
            TOMORROW.containsMatchIn(body) -> DateResult(today.plusDays(1), specified = true)
            TODAY.containsMatchIn(body) -> DateResult(today, specified = true)
            recurrence == TaskRecurrence.WEEKDAYS -> DateResult(today, specified = true, weekdayRecurrence = true)
            else -> resolveWeekday(body, today)
        }
    }

    private fun resolveWeekday(
        body: String,
        today: LocalDate,
    ): DateResult {
        val match = WEEKDAY.find(body) ?: return DateResult(today, specified = false)
        val day = dayOf(match.groupValues[1]) ?: return DateResult(today, specified = false)
        val date = today.with(TemporalAdjusters.nextOrSame(day))
        return DateResult(date, specified = true, weekday = day)
    }

    private fun dayOf(name: String): DayOfWeek? =
        DayOfWeek.entries.firstOrNull { day -> day.name.equals(name, ignoreCase = true) }

    private fun adjust(
        combined: ZonedDateTime,
        date: DateResult,
        now: ZonedDateTime,
    ): ZonedDateTime? =
        when {
            combined.isAfter(now) -> combined
            date.weekdayRecurrence -> nextWeekdayTime(combined)
            !date.specified -> combined.plusDays(1)
            date.weekday != null -> combined.with(TemporalAdjusters.next(date.weekday))
            else -> null
        }

    private fun nextWeekdayTime(trigger: ZonedDateTime): ZonedDateTime {
        var candidate = trigger.plusDays(1)
        while (RecurrenceCalculator.isWeekend(candidate.dayOfWeek)) {
            candidate = candidate.plusDays(1)
        }
        return candidate
    }

    private fun parseRanges(
        body: String,
        relative: MatchResult?,
        recurrence: TaskRecurrence,
        extra: IntRange? = null,
    ): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        relative?.let { match -> ranges.add(match.range) }
        extra?.let { range -> ranges.add(range) }

        fun add(pattern: Regex) {
            pattern.findAll(body).forEach { match -> ranges.add(match.range) }
        }
        add(ISO_DATE)
        add(DAY_AFTER_TOMORROW)
        add(TOMORROW)
        add(TODAY)
        add(WEEKDAY)
        add(RECURRENCE_DAILY)
        add(RECURRENCE_WEEKLY)
        add(RECURRENCE_WEEKDAYS)
        if (recurrence == TaskRecurrence.WEEKDAYS) {
            add(RECURRENCE_WEEKDAYS)
        }
        return ranges
    }

    private fun cleanTitle(
        body: String,
        ranges: List<IntRange>,
    ): String {
        val removed = BooleanArray(body.length)
        ranges.forEach { range ->
            range.forEach { index ->
                if (index in body.indices) {
                    removed[index] = true
                }
            }
        }
        val remaining =
            buildString {
                body.forEachIndexed { index, character ->
                    append(if (removed[index]) ' ' else character)
                }
            }
        var cleaned = remaining.replace(WHITESPACE, " ").trim()
        while (LEADING_FILLER.containsMatchIn(cleaned)) {
            cleaned = cleaned.replaceFirst(LEADING_FILLER, "").trim()
        }
        cleaned = cleaned.replace(EDGE_PUNCTUATION, "").trim()
        return cleaned.take(MAX_TITLE_CHARS).trimEnd()
    }

    private data class ParsedTime(
        val time: LocalTime?,
        val error: ReminderError?,
        val range: IntRange,
    )

    private data class DateResult(
        val date: LocalDate,
        val specified: Boolean,
        val weekday: DayOfWeek? = null,
        val weekdayRecurrence: Boolean = false,
        val error: ReminderError? = null,
    )
}
