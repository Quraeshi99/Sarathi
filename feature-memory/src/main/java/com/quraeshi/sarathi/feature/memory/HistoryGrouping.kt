package com.quraeshi.sarathi.feature.memory

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Date buckets used to group conversations in the history list. */
enum class HistoryBucket {
    TODAY,
    YESTERDAY,
    LAST_7_DAYS,
    OLDER,
}

/** One dated group of conversations, newest group first. */
data class HistorySection(
    val bucket: HistoryBucket,
    val items: List<ConversationItem>,
)

/**
 * Groups conversations into Today, Yesterday, Last 7 days and Older using the given clock and
 * time zone. Items keep their incoming order inside each group, and a future timestamp counts as
 * today so clock changes cannot hide a conversation.
 */
fun groupConversationsByDate(
    items: List<ConversationItem>,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): List<HistorySection> {
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val grouped = mutableMapOf<HistoryBucket, MutableList<ConversationItem>>()
    items.forEach { item ->
        val date = Instant.ofEpochMilli(item.startedAt).atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(date, today)
        val bucket =
            when {
                days <= 0L -> HistoryBucket.TODAY
                days == 1L -> HistoryBucket.YESTERDAY
                days <= LAST_7_DAYS -> HistoryBucket.LAST_7_DAYS
                else -> HistoryBucket.OLDER
            }
        grouped.getOrPut(bucket) { mutableListOf() } += item
    }
    return HistoryBucket.entries.mapNotNull { bucket ->
        grouped[bucket]?.let { itemsInBucket -> HistorySection(bucket, itemsInBucket) }
    }
}

private const val LAST_7_DAYS = 7L
