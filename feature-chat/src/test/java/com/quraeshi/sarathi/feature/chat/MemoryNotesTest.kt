package com.quraeshi.sarathi.feature.chat

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.repository.MemoryItem
import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.RememberIntentParser
import com.quraeshi.sarathi.core.data.repository.RememberResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MemoryNotesTest {
    private val strings = FixedChatStrings()
    private val parser = RememberIntentParser()

    @Test
    fun `only remember messages become requests`() {
        val notes = MemoryNotes(FakeMemoryRepository(), parser, strings)

        assertNotNull(notes.requestIn("remember that I like filter coffee"))
        assertNull(notes.requestIn("open YouTube"))
    }

    @Test
    fun `a stored memory is reported as saved`() =
        runTest {
            val repository = FakeMemoryRepository(redacted = true)
            val notes = MemoryNotes(repository, parser, strings)
            val request = notes.requestIn("remember that my password is hunter2")

            val outcome = notes.save(requireNotNull(request), sessionId = 4)

            assertTrue(outcome.saved)
            assertEquals("saved-redacted", outcome.reply)
            assertEquals(4L, repository.lastSourceSessionId)
            assertEquals(MemoryCategory.FACT, repository.lastCategory)
        }

    @Test
    fun `a rejected note says nothing was kept`() =
        runTest {
            val notes = MemoryNotes(FakeMemoryRepository(reject = true), parser, strings)
            val request = notes.requestIn("remember that")

            val outcome = notes.save(requireNotNull(request), sessionId = null)

            assertFalse(outcome.saved)
            assertEquals("rejected", outcome.reply)
        }

    @Test
    fun `a repository failure is reported instead of pretending`() =
        runTest {
            val notes = MemoryNotes(FakeMemoryRepository(failure = true), parser, strings)
            val request = notes.requestIn("remember that the gate code is 4411")

            val outcome = notes.save(requireNotNull(request), sessionId = 1)

            assertFalse(outcome.saved)
            assertEquals("failed", outcome.reply)
        }

    private class FakeMemoryRepository(
        private val redacted: Boolean = false,
        private val reject: Boolean = false,
        private val failure: Boolean = false,
    ) : MemoryRepository {
        var lastSourceSessionId: Long? = null
        var lastCategory: MemoryCategory? = null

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
            return if (reject) {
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
                    redacted = redacted,
                )
            }
        }

        override suspend fun setPinned(
            id: Long,
            pinned: Boolean,
        ) = Unit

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
    }
}
