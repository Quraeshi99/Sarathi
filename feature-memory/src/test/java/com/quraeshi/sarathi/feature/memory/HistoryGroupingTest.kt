package com.quraeshi.sarathi.feature.memory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.time.ZoneId

class HistoryGroupingTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun `conversations are grouped into today, yesterday, last week and older`() {
        val now = millisAt(2026, 12, 17, 12, 0)
        val items =
            listOf(
                item(1, millisAt(2026, 12, 17, 9, 0)),
                item(2, millisAt(2026, 12, 16, 23, 0)),
                item(3, millisAt(2026, 12, 12, 8, 0)),
                item(4, millisAt(2026, 12, 1, 8, 0)),
            )

        val sections = groupConversationsByDate(items, now, zone)

        assertEquals(
            listOf(HistoryBucket.TODAY, HistoryBucket.YESTERDAY, HistoryBucket.LAST_7_DAYS, HistoryBucket.OLDER),
            sections.map { it.bucket },
        )
        assertEquals(listOf(1L), sections[0].items.map { it.id })
        assertEquals(listOf(2L), sections[1].items.map { it.id })
        assertEquals(listOf(3L), sections[2].items.map { it.id })
        assertEquals(listOf(4L), sections[3].items.map { it.id })
    }

    @Test
    fun `day boundaries follow the given time zone`() {
        val now = millisAt(2026, 12, 17, 0, 30)
        val lateYesterday = millisAt(2026, 12, 16, 23, 30)

        val sections = groupConversationsByDate(listOf(item(1, lateYesterday)), now, zone)

        assertEquals(HistoryBucket.YESTERDAY, sections.single().bucket)
    }

    @Test
    fun `a future timestamp counts as today and empty input gives no sections`() {
        val now = millisAt(2026, 12, 17, 12, 0)
        val future = millisAt(2026, 12, 18, 12, 0)

        assertEquals(
            HistoryBucket.TODAY,
            groupConversationsByDate(listOf(item(1, future)), now, zone).single().bucket,
        )
        assertEquals(emptyList<HistorySection>(), groupConversationsByDate(emptyList(), now, zone))
    }

    @Test
    fun `seven days ago is last week and eight days ago is older`() {
        val now = millisAt(2026, 12, 17, 12, 0)
        val seven = millisAt(2026, 12, 10, 12, 0)
        val eight = millisAt(2026, 12, 9, 12, 0)

        val sections = groupConversationsByDate(listOf(item(1, seven), item(2, eight)), now, zone)

        assertEquals(listOf(HistoryBucket.LAST_7_DAYS, HistoryBucket.OLDER), sections.map { it.bucket })
    }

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

    private fun item(
        id: Long,
        startedAt: Long,
    ) = ConversationItem(
        id = id,
        title = "Chat $id",
        preview = "preview",
        startedAt = startedAt,
        messageCount = 1,
        isSideThread = false,
    )
}
