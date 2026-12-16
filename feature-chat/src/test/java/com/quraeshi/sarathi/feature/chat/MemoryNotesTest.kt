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
    fun `a stored memory reports the text that reached the database`() =
        runTest {
            val repository = FakeMemoryRepository(redacted = true)
            val notes = MemoryNotes(repository, parser, strings)
            val request = notes.requestIn("remember that my password is hunter2")

            val outcome = notes.save(requireNotNull(request), sessionId = 4)

            assertEquals(1L, outcome.notice.memoryId)
            assertEquals("my [redacted] is hunter2", outcome.notice.text)
            assertTrue(outcome.notice.redacted)
            assertTrue(outcome.notice.saved)
            assertEquals("saved-redacted", outcome.reply)
            assertEquals(4L, repository.lastSourceSessionId)
            assertEquals(MemoryCategory.FACT, repository.lastCategory)
        }

    @Test
    fun `a rejected note has no id and says nothing was kept`() =
        runTest {
            val notes = MemoryNotes(FakeMemoryRepository(reject = true), parser, strings)
            val request = notes.requestIn("remember that")

            val outcome = notes.save(requireNotNull(request), sessionId = null)

            assertNull(outcome.notice.memoryId)
            assertFalse(outcome.notice.saved)
            assertEquals("rejected", outcome.reply)
        }

    @Test
    fun `a repository failure is reported instead of pretending`() =
        runTest {
            val notes = MemoryNotes(FakeMemoryRepository(failure = true), parser, strings)
            val request = notes.requestIn("remember that the gate code is 4411")

            val outcome = notes.save(requireNotNull(request), sessionId = 1)

            assertNull(outcome.notice.memoryId)
            assertFalse(outcome.notice.saved)
            assertEquals("failed", outcome.reply)
        }

    @Test
    fun `undo forgets the stored row`() =
        runTest {
            val repository = FakeMemoryRepository()
            val notes = MemoryNotes(repository, parser, strings)

            notes.forget(11L)

            assertEquals(listOf(11L), repository.forgotten)
        }

    private class FakeMemoryRepository(
        private val redacted: Boolean = false,
        private val reject: Boolean = false,
        private val failure: Boolean = false,
    ) : MemoryRepository {
        var lastSourceSessionId: Long? = null
        var lastCategory: MemoryCategory? = null
        val forgotten = mutableListOf<Long>()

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
                            text = if (redacted) "my [redacted] is hunter2" else text,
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

        override suspend fun forget(id: Long) {
            forgotten += id
        }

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

        override fun memoryForgotten(): String = "forgotten"
    }
}
