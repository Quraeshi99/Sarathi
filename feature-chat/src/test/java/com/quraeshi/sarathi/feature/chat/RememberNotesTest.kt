package com.quraeshi.sarathi.feature.chat

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.repository.MemoryEditResult
import com.quraeshi.sarathi.core.data.repository.MemoryItem
import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.RememberIntentParser
import com.quraeshi.sarathi.core.data.repository.RememberResult
import com.quraeshi.sarathi.core.data.repository.SoulNote
import com.quraeshi.sarathi.core.data.repository.SoulRepository
import com.quraeshi.sarathi.core.data.repository.SoulResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RememberNotesTest {
    private val strings = FixedChatStrings()
    private val parser = RememberIntentParser()
    private val memories = FakeMemoryRepository()
    private val soul = FakeSoulRepository()

    private fun notes() = RememberNotes(memories, soul, parser, strings)

    @Test
    fun `only remember messages become requests`() {
        assertNotNull(notes().requestIn("remember that I like filter coffee"))
        assertNull(notes().requestIn("open YouTube"))
    }

    @Test
    fun `a fact about the user is stored in memory`() =
        runTest {
            val request = notes().requestIn("remember that my password is hunter2")

            val outcome = notes().save(requireNotNull(request), sessionId = 4)

            assertTrue(outcome.saved)
            assertEquals("saved-redacted", outcome.reply)
            assertEquals(4L, memories.lastSourceSessionId)
            assertEquals(MemoryCategory.FACT, memories.lastCategory)
            assertTrue(soul.added.isEmpty(), "a fact about the user must not reach the soul")
        }

    @Test
    fun `a rule about the assistant is stored in the soul`() =
        runTest {
            val request = notes().requestIn("remember that you always reply in Hindi")

            val outcome = notes().save(requireNotNull(request), sessionId = 4)

            assertTrue(outcome.saved)
            assertEquals("soul-saved", outcome.reply)
            assertEquals(listOf("you always reply in Hindi"), soul.added)
            assertTrue(memories.remembered.isEmpty(), "a rule about the assistant must not reach memory")
        }

    @Test
    fun `a soul rule can be redacted too`() =
        runTest {
            val secretiveSoul = FakeSoulRepository(redacted = true)
            val request = notes().requestIn("remember you are careful with my token abc123")
            val routed = RememberNotes(memories, secretiveSoul, parser, strings)

            val outcome = routed.save(requireNotNull(request), sessionId = null)

            assertTrue(outcome.saved)
            assertEquals("soul-saved-redacted", outcome.reply)
        }

    @Test
    fun `a rejected note says nothing was kept`() =
        runTest {
            val rejecting = FakeMemoryRepository(reject = true)
            val request = notes().requestIn("remember that")
            val routed = RememberNotes(rejecting, soul, parser, strings)

            val outcome = routed.save(requireNotNull(request), sessionId = null)

            assertFalse(outcome.saved)
            assertEquals("rejected", outcome.reply)
        }

    @Test
    fun `a pinned conflict is reported with the kept text`() =
        runTest {
            val pinned = FakeMemoryRepository(conflict = true)
            val request = notes().requestIn("remember that I live in Mumbai")
            val routed = RememberNotes(pinned, soul, parser, strings)

            val outcome = routed.save(requireNotNull(request), sessionId = 1)

            assertFalse(outcome.saved)
            assertEquals("conflict:Lives in Pune", outcome.reply)
        }

    @Test
    fun `a memory failure is reported instead of pretending`() =
        runTest {
            val failing = FakeMemoryRepository(failure = true)
            val request = notes().requestIn("remember that the gate code is 4411")
            val routed = RememberNotes(failing, soul, parser, strings)

            val outcome = routed.save(requireNotNull(request), sessionId = 1)

            assertFalse(outcome.saved)
            assertEquals("failed", outcome.reply)
        }

    @Test
    fun `a soul failure is reported instead of pretending`() =
        runTest {
            val failingSoul = FakeSoulRepository(failure = true)
            val request = notes().requestIn("remember you are my study partner")
            val routed = RememberNotes(memories, failingSoul, parser, strings)

            val outcome = routed.save(requireNotNull(request), sessionId = 1)

            assertFalse(outcome.saved)
            assertEquals("soul-failed", outcome.reply)
        }

    private class FakeMemoryRepository(
        private val reject: Boolean = false,
        private val failure: Boolean = false,
        private val conflict: Boolean = false,
    ) : MemoryRepository {
        var lastSourceSessionId: Long? = null
        var lastCategory: MemoryCategory? = null
        val remembered = mutableListOf<String>()

        override fun observeMemories(): Flow<List<MemoryItem>> = flowOf(emptyList())

        override fun search(query: String): Flow<List<MemoryItem>> = flowOf(emptyList())

        override suspend fun remember(
            text: String,
            category: MemoryCategory,
            sourceSessionId: Long?,
            expiresAt: Long?,
        ): RememberResult {
            if (failure) {
                error("disk full")
            }
            lastSourceSessionId = sourceSessionId
            lastCategory = category
            remembered += text
            return if (conflict) {
                RememberResult.Conflict(
                    kept =
                        MemoryItem(
                            id = 9,
                            category = MemoryCategory.IDENTITY,
                            text = "Lives in Pune",
                            pinned = true,
                            createdAt = 0,
                            expiresAt = null,
                            sourceSessionId = null,
                        ),
                )
            } else if (reject) {
                RememberResult.Rejected
            } else {
                RememberResult.Stored(
                    item =
                        MemoryItem(
                            id = 1,
                            category = category,
                            text = text,
                            pinned = false,
                            createdAt = 0,
                            expiresAt = null,
                            sourceSessionId = sourceSessionId,
                        ),
                    redacted = true,
                )
            }
        }

        override suspend fun edit(
            id: Long,
            text: String,
        ): MemoryEditResult = MemoryEditResult.NotFound

        override suspend fun setPinned(
            id: Long,
            pinned: Boolean,
        ) = Unit

        override suspend fun forget(id: Long) = Unit

        override suspend fun forgetAll() = Unit

        override suspend fun count(): Int = 0
    }

    private class FakeSoulRepository(
        private val redacted: Boolean = false,
        private val failure: Boolean = false,
    ) : SoulRepository {
        val added = mutableListOf<String>()

        override fun observeNotes(): Flow<List<SoulNote>> = flowOf(emptyList())

        override suspend fun add(text: String): SoulResult {
            if (failure) {
                error("disk full")
            }
            added += text
            return SoulResult.Stored(
                note = SoulNote(id = 1, text = text, createdAt = 0),
                redacted = redacted,
            )
        }

        override suspend fun forget(id: Long) = Unit

        override suspend fun forgetAll() = Unit

        override suspend fun count(): Int = 0
    }

    private class FixedChatStrings : ChatStrings {
        override fun accessibilityOff(): String = "accessibility-off"

        override fun stopped(): String = "stopped"

        override fun declined(): String = "declined"

        override fun memorySaved(redacted: Boolean): String = if (redacted) "saved-redacted" else "saved"

        override fun memoryRejected(): String = "rejected"

        override fun memoryFailed(): String = "failed"

        override fun memoryConflict(kept: String): String = "conflict:$kept"

        override fun soulSaved(redacted: Boolean): String = if (redacted) "soul-saved-redacted" else "soul-saved"

        override fun soulFailed(): String = "soul-failed"

        override fun mainChatTitle(): String = "Main chat"

        override fun sideChatTitle(): String = "Side chat"

        override fun reminderSaved(): String = "reminder-saved"

        override fun reminderCancelled(): String = "reminder-cancelled"

        override fun reminderInvalid(): String = "reminder-invalid"

        override fun reminderFailed(): String = "reminder-failed"
    }
}
