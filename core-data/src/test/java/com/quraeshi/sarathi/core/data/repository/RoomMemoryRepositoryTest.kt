package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.db.MemoryItemEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoomMemoryRepositoryTest {
    private val dao = FakeMemoryDao()
    private val repository =
        RoomMemoryRepository(
            dao = dao,
            clock = TestClock,
            redactor = MemoryRedactor(),
            io = UnconfinedTestDispatcher(),
        )

    @Test
    fun `remembering a fact stores the trimmed text and category`() =
        runTest {
            val result = repository.remember("  Prefers morning walks  ", MemoryCategory.PREFERENCE)

            val stored = (result as RememberResult.Stored).item
            assertEquals("Prefers morning walks", stored.text)
            assertEquals(MemoryCategory.PREFERENCE, stored.category)
            assertEquals(1_000L, stored.createdAt)
            assertNull(stored.sourceSessionId)
            assertFalse(result.redacted)
            assertEquals(1, repository.count())
        }

    @Test
    fun `remembering links the memory to the conversation that produced it`() =
        runTest {
            val result = repository.remember("Trip to Goa", sourceSessionId = 42L)

            assertEquals(42L, (result as RememberResult.Stored).item.sourceSessionId)
        }

    @Test
    fun `blank input is rejected and nothing is stored`() =
        runTest {
            assertEquals(RememberResult.Rejected, repository.remember("   "))
            assertEquals(0, repository.count())
        }

    @Test
    fun `a secret is masked before it reaches the database`() =
        runTest {
            val result = repository.remember("my password is hunter2")

            assertTrue((result as RememberResult.Stored).redacted)
            assertTrue(
                dao.stored
                    .single()
                    .content
                    .contains("[redacted]"),
            )
            assertTrue("hunter2" !in dao.stored.single().content)
        }

    @Test
    fun `memories are listed pinned first and expired ones are hidden`() =
        runTest {
            repository.remember("Old fact")
            val pinned = repository.remember("Pinned fact") as RememberResult.Stored
            repository.setPinned(pinned.item.id, true)
            repository.remember("Expired fact", expiresAt = 999L)

            val listed = repository.observeMemories().first()

            assertEquals(listOf("Pinned fact", "Old fact"), listed.map { item -> item.text })
        }

    @Test
    fun `search matches text ignoring case`() =
        runTest {
            repository.remember("Lives in Pune")
            repository.remember("Works in Mumbai")

            val found = repository.search("PUNE").first()

            assertEquals(listOf("Lives in Pune"), found.map { item -> item.text })
        }

    @Test
    fun `search hides expired memories`() =
        runTest {
            repository.remember("Expired fact about Pune", expiresAt = 999L)
            repository.remember("Current fact about Pune")

            val found = repository.search("pune").first()

            assertEquals(listOf("Current fact about Pune"), found.map { item -> item.text })
        }

    @Test
    fun `an exact duplicate is not stored twice and returns the existing item`() =
        runTest {
            val first = repository.remember("Lives in Pune") as RememberResult.Stored

            val second = repository.remember("  lives   in PUNE!!!  ")

            assertTrue(second is RememberResult.Stored)
            assertEquals(first.item.id, (second as RememberResult.Stored).item.id)
            assertEquals(1, dao.stored.size)
        }

    @Test
    fun `a newer value replaces an older unpinned value for the same fact`() =
        runTest {
            repository.remember("I live in Pune", MemoryCategory.IDENTITY)

            val result = repository.remember("I live in Mumbai", MemoryCategory.IDENTITY)

            assertTrue(result is RememberResult.Stored)
            assertEquals(listOf("I live in Mumbai"), dao.stored.map { item -> item.content })
            assertEquals(1, dao.stored.size)
        }

    @Test
    fun `a pinned value wins over a newer conflicting value`() =
        runTest {
            val old = repository.remember("Lives in Pune", MemoryCategory.IDENTITY) as RememberResult.Stored
            repository.setPinned(old.item.id, true)

            val result = repository.remember("I live in Mumbai", MemoryCategory.IDENTITY)

            assertTrue(result is RememberResult.Conflict)
            assertEquals("Lives in Pune", (result as RememberResult.Conflict).kept.text)
            assertEquals(listOf("Lives in Pune"), dao.stored.map { item -> item.content })
        }

    @Test
    fun `the newest pinned conflict is the one reported as kept`() =
        runTest {
            dao.insert(
                MemoryItemEntity(
                    category = MemoryCategory.IDENTITY,
                    content = "Lives in Pune",
                    pinned = true,
                    createdAt = 100,
                ),
            )
            dao.insert(
                MemoryItemEntity(
                    category = MemoryCategory.IDENTITY,
                    content = "Lives in Delhi",
                    pinned = true,
                    createdAt = 300,
                ),
            )

            val result = repository.remember("I live in Mumbai", MemoryCategory.IDENTITY)

            assertTrue(result is RememberResult.Conflict)
            assertEquals("Lives in Delhi", (result as RememberResult.Conflict).kept.text)
        }

    @Test
    fun `multi-valued facts in the same category do not conflict`() =
        runTest {
            repository.remember("I like filter coffee", MemoryCategory.PREFERENCE)
            repository.remember("I like green tea", MemoryCategory.PREFERENCE)

            assertEquals(2, dao.stored.size)
        }

    @Test
    fun `different single-valued facts coexist`() =
        runTest {
            repository.remember("My name is Alex", MemoryCategory.IDENTITY)
            repository.remember("I live in Pune", MemoryCategory.IDENTITY)

            assertEquals(2, dao.stored.size)
        }

    @Test
    fun `expired memories do not conflict with a new value`() =
        runTest {
            repository.remember("I live in Pune", MemoryCategory.IDENTITY, expiresAt = 999)

            repository.remember("I live in Mumbai", MemoryCategory.IDENTITY)

            val active = repository.observeMemories().first()
            assertEquals(listOf("I live in Mumbai"), active.map { item -> item.text })
        }

    @Test
    fun `retrieval reads active memories within the budget`() =
        runTest {
            repository.remember("I like filter coffee")
            repository.remember("Expired fact", expiresAt = 999)

            val retrieved = repository.retrieve(MemoryQuery(text = "coffee", budgetTokens = 10))

            assertEquals(listOf("I like filter coffee"), retrieved.items.map { item -> item.text })
        }

    @Test
    fun `editing replaces the text and keeps the category and pin`() =
        runTest {
            val stored =
                repository.remember("Lives in Pune", MemoryCategory.IDENTITY) as RememberResult.Stored
            repository.setPinned(stored.item.id, true)

            val result = repository.edit(stored.item.id, "  Lives in Mumbai  ")

            assertEquals(MemoryEditResult.Updated(redacted = false), result)
            val edited = repository.observeMemories().first().single()
            assertEquals("Lives in Mumbai", edited.text)
            assertEquals(MemoryCategory.IDENTITY, edited.category)
            assertTrue(edited.pinned)
        }

    @Test
    fun `editing masks secrets before saving`() =
        runTest {
            val stored = repository.remember("Lives in Pune") as RememberResult.Stored

            val result = repository.edit(stored.item.id, "Use token abcdef1234567890abcdef1234 daily")

            assertEquals(MemoryEditResult.Updated(redacted = true), result)
            val edited = repository.observeMemories().first().single()
            assertTrue(edited.text.contains("[redacted]"), edited.text)
            assertFalse(edited.text.contains("abcdef1234567890abcdef1234"))
        }

    @Test
    fun `editing a blank or secret-only text is rejected and keeps the old text`() =
        runTest {
            val stored = repository.remember("Lives in Pune") as RememberResult.Stored

            assertEquals(MemoryEditResult.Rejected, repository.edit(stored.item.id, "   "))
            assertEquals(MemoryEditResult.Rejected, repository.edit(stored.item.id, "ok"))
            assertEquals(
                "Lives in Pune",
                repository
                    .observeMemories()
                    .first()
                    .single()
                    .text,
            )
        }

    @Test
    fun `editing a missing memory reports not found`() =
        runTest {
            assertEquals(MemoryEditResult.NotFound, repository.edit(999L, "Lives in Mumbai"))
        }

    @Test
    fun `forgetting one memory leaves the others in place`() =
        runTest {
            val first = repository.remember("First fact") as RememberResult.Stored
            repository.remember("Second fact")

            repository.forget(first.item.id)

            assertEquals(listOf("Second fact"), repository.observeMemories().first().map { it.text })
        }

    @Test
    fun `forgetting everything empties the store`() =
        runTest {
            repository.remember("First fact")
            repository.remember("Second fact")

            repository.forgetAll()

            assertEquals(0, repository.count())
            assertTrue(repository.observeMemories().first().isEmpty())
        }
}
