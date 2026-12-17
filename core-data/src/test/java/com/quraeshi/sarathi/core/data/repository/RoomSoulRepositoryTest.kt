package com.quraeshi.sarathi.core.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoomSoulRepositoryTest {
    private val dao = FakeSoulDao()
    private val repository =
        RoomSoulRepository(
            dao = dao,
            clock = TestClock,
            redactor = MemoryRedactor(),
            io = UnconfinedTestDispatcher(),
        )

    @Test
    fun `a rule is stored and listed newest first`() =
        runTest {
            repository.add("Always reply in Hindi")
            repository.add("Be brief")

            val listed = repository.observeNotes().first()

            assertEquals(listOf("Be brief", "Always reply in Hindi"), listed.map { note -> note.text })
        }

    @Test
    fun `secrets are masked before a rule is stored`() =
        runTest {
            val result = repository.add("Use token abcdef1234567890abcdef1234 for the call")

            assertTrue(result is SoulResult.Stored)
            val stored = result as SoulResult.Stored
            assertEquals("Use token [redacted] for the call", stored.note.text)
            assertFalse(stored.note.text.contains("abcdef1234567890abcdef1234"))
            assertTrue(stored.redacted)
        }

    @Test
    fun `a blank or too-short rule is rejected`() =
        runTest {
            assertEquals(SoulResult.Rejected, repository.add("   "))
            assertEquals(SoulResult.Rejected, repository.add("ok"))
            assertEquals(0, repository.count())
        }

    @Test
    fun `a very long rule is bounded`() =
        runTest {
            repository.add("a".repeat(SoulRepository.MAX_CONTENT_LENGTH + 120))

            val stored = repository.observeNotes().first().single()
            assertEquals(SoulRepository.MAX_CONTENT_LENGTH, stored.text.length)
        }

    @Test
    fun `forgetting removes one rule and forgetting all empties the store`() =
        runTest {
            val first = (repository.add("Always reply in Hindi") as SoulResult.Stored).note
            repository.add("Be brief")

            repository.forget(first.id)
            assertEquals(listOf("Be brief"), repository.observeNotes().first().map { note -> note.text })

            repository.forgetAll()
            assertTrue(repository.observeNotes().first().isEmpty())
            assertEquals(0, repository.count())
        }
}
