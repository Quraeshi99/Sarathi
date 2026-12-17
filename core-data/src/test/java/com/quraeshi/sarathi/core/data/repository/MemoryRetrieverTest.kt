package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.common.text.TokenEstimator
import com.quraeshi.sarathi.core.data.db.MemoryCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MemoryRetrieverTest {
    @Test
    fun `pinned memory comes first even when unpinned matches the keywords`() {
        val memories =
            listOf(
                memory(id = 1, text = "I drink coffee", pinned = true, createdAt = 1),
                memory(id = 2, text = "Lives in Pune", createdAt = 50),
            )

        val result = MemoryRetriever.retrieve(memories, MemoryQuery(text = "where do I live in Pune"))

        assertEquals(listOf(1L, 2L), result.items.map { it.id })
    }

    @Test
    fun `keyword overlap outranks recency`() {
        val memories =
            listOf(
                memory(id = 1, text = "I like filter coffee", createdAt = 10),
                memory(id = 2, text = "Lives in Pune", createdAt = 80),
            )

        val result = MemoryRetriever.retrieve(memories, MemoryQuery(text = "make me coffee"))

        assertEquals(listOf(1L, 2L), result.items.map { it.id })
    }

    @Test
    fun `more keyword hits rank above fewer hits`() {
        val memories =
            listOf(
                memory(id = 1, text = "Coffee every morning", createdAt = 10),
                memory(id = 2, text = "Coffee at noon", createdAt = 90),
            )

        val result = MemoryRetriever.retrieve(memories, MemoryQuery(text = "coffee morning"))

        assertEquals(listOf(1L, 2L), result.items.map { it.id })
    }

    @Test
    fun `recency and then id break ties`() {
        val memories =
            listOf(
                memory(id = 1, text = "Older fact", createdAt = 10),
                memory(id = 2, text = "Newer fact", createdAt = 50),
                memory(id = 4, text = "Same time high id", createdAt = 50),
                memory(id = 3, text = "Same time low id", createdAt = 50),
            )

        val result = MemoryRetriever.retrieve(memories, MemoryQuery(text = "weather"))

        assertEquals(listOf(4L, 3L, 2L, 1L), result.items.map { it.id })
    }

    @Test
    fun `category filter excludes other categories`() {
        val memories =
            listOf(
                memory(id = 1, text = "Lives in Pune", category = MemoryCategory.IDENTITY),
                memory(id = 2, text = "I like tea", category = MemoryCategory.PREFERENCE),
            )

        val result =
            MemoryRetriever.retrieve(memories, MemoryQuery(category = MemoryCategory.PREFERENCE))

        assertEquals(listOf(2L), result.items.map { it.id })
    }

    @Test
    fun `expired memories are hidden when a time is given`() {
        val memories =
            listOf(
                memory(id = 1, text = "Old trip", expiresAt = 50),
                memory(id = 2, text = "Current fact"),
            )

        val result = MemoryRetriever.retrieve(memories, MemoryQuery(now = 100))

        assertEquals(listOf(2L), result.items.map { it.id })
    }

    @Test
    fun `selection stops at the first memory that does not fit`() {
        val first = "a".repeat(10)
        val second = "b".repeat(10)
        val small = "c"
        val memories =
            listOf(
                memory(id = 1, text = first, createdAt = 30),
                memory(id = 2, text = second, createdAt = 20),
                memory(id = 3, text = small, createdAt = 10),
            )
        val firstCost = TokenEstimator.estimate("- $first")

        val result = MemoryRetriever.retrieve(memories, MemoryQuery(budgetTokens = firstCost + 1))

        assertEquals(listOf(1L), result.items.map { it.id })
        assertEquals(firstCost, result.usedTokens)
        assertEquals(2, result.omitted)
    }

    @Test
    fun `a budget smaller than the first memory returns nothing`() {
        val memories = listOf(memory(id = 1, text = "Lives in Pune"))

        val result = MemoryRetriever.retrieve(memories, MemoryQuery(budgetTokens = 1))

        assertTrue(result.items.isEmpty())
        assertEquals(0, result.usedTokens)
        assertEquals(1, result.omitted)
    }

    @Test
    fun `stop words and single letters do not create keyword hits`() {
        val memories =
            listOf(
                memory(id = 1, text = "I like tea", createdAt = 10),
                memory(id = 2, text = "Lives in Pune", createdAt = 80),
            )

        val result = MemoryRetriever.retrieve(memories, MemoryQuery(text = "I a in to"))

        assertEquals(listOf(2L, 1L), result.items.map { it.id })
    }

    @Test
    fun `empty input returns nothing`() {
        val result = MemoryRetriever.retrieve(emptyList(), MemoryQuery(text = "coffee"))

        assertTrue(result.items.isEmpty())
        assertFalse(result.omitted > 0)
    }

    private fun memory(
        id: Long,
        text: String,
        category: MemoryCategory = MemoryCategory.FACT,
        pinned: Boolean = false,
        createdAt: Long = 0,
        expiresAt: Long? = null,
    ) = MemoryItem(
        id = id,
        category = category,
        text = text,
        pinned = pinned,
        createdAt = createdAt,
        expiresAt = expiresAt,
        sourceSessionId = null,
    )
}
