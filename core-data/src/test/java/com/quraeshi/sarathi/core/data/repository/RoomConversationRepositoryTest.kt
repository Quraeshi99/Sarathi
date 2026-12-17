package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.MessageAuthor
import com.quraeshi.sarathi.core.data.db.SessionOutcome
import com.quraeshi.sarathi.core.data.db.StepOutcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoomConversationRepositoryTest {
    private var clockValue = 1_000L
    private val messages = FakeMessageDao()
    private val sessions = FakeSessionDao(messages)
    private val steps = FakeStepDao()
    private val repository =
        RoomConversationRepository(
            sessionDao = sessions,
            messageDao = messages,
            stepDao = steps,
            clock = { clockValue++ },
            transcriptRedactor = TranscriptRedactor(),
            summarizer = LocalSessionSummarizer(),
            io = UnconfinedTestDispatcher(),
        )

    @Test
    fun `a new conversation starts open`() =
        runTest {
            val id = repository.startSession()

            val stored = sessions.sessions.single { it.id == id }
            assertEquals(SessionOutcome.OPEN, stored.outcome)
            assertNull(stored.endedAt)
            assertTrue(stored.title.isEmpty())
        }

    @Test
    fun `the first user message names the conversation`() =
        runTest {
            val id = repository.startSession()

            repository.appendUserMessage(id, "  open   settings and search battery ")

            assertEquals("open settings and search battery", sessions.sessions.single { it.id == id }.title)
        }

    @Test
    fun `the second user message keeps the original title`() =
        runTest {
            val id = repository.startSession()

            repository.appendUserMessage(id, "open settings")
            repository.appendUserMessage(id, "search battery")

            assertEquals("open settings", sessions.sessions.single { it.id == id }.title)
        }

    @Test
    fun `an assistant message never names the conversation`() =
        runTest {
            val id = repository.startSession()

            repository.appendAssistantMessage(id, "Opened com.android.settings.")

            assertTrue(
                sessions.sessions
                    .single { it.id == id }
                    .title
                    .isEmpty(),
            )
        }

    @Test
    fun `stored messages keep their author and order`() =
        runTest {
            val id = repository.startSession()

            repository.appendUserMessage(id, "open settings")
            repository.appendAssistantMessage(id, "Opened com.android.settings.")

            val stored = repository.observeMessages(id).first()
            assertEquals(listOf(MessageAuthor.USER, MessageAuthor.ASSISTANT), stored.map { it.author })
            assertEquals(listOf("open settings", "Opened com.android.settings."), stored.map { it.text })
        }

    @Test
    fun `steps are stored with their outcome`() =
        runTest {
            val id = repository.startSession()

            repository.appendStep(
                id,
                StoredStep(
                    stepIndex = 0,
                    actionType = "Tap",
                    summary = "Tap \"Send\"",
                    outcome = StepOutcome.FAILED,
                    failureReason = "The control moved.",
                ),
            )

            val stored = steps.steps.single()
            assertEquals(StepOutcome.FAILED, stored.outcome)
            assertEquals("The control moved.", stored.failureReason)
        }

    @Test
    fun `finishing a conversation records the outcome and time`() =
        runTest {
            val id = repository.startSession()

            repository.finishSession(id, SessionOutcome.CANCELLED)

            val stored = sessions.sessions.single { it.id == id }
            assertEquals(SessionOutcome.CANCELLED, stored.outcome)
            assertNotNull(stored.endedAt)
        }

    @Test
    fun `the latest conversation is the newest one`() =
        runTest {
            repository.startSession()
            val newest = repository.startSession()

            assertEquals(newest, repository.latestSessionId())
        }

    @Test
    fun `deleting a conversation removes it from the list`() =
        runTest {
            val id = repository.startSession()
            repository.appendUserMessage(id, "open settings")

            repository.deleteSession(id)

            assertTrue(repository.observeConversations().first().isEmpty())
        }

    @Test
    fun `the list shows the last message as a preview`() =
        runTest {
            val id = repository.startSession()
            repository.appendUserMessage(id, "open settings")
            repository.appendAssistantMessage(id, "Opened com.android.settings.")

            val summary = repository.observeConversations().first().single()

            assertEquals("open settings", summary.title)
            assertEquals("Opened com.android.settings.", summary.preview)
            assertEquals(2, summary.messageCount)
        }

    @Test
    fun `a user message with a password is stored masked and the title stays clean`() =
        runTest {
            val id = repository.startSession()

            repository.appendUserMessage(id, "my password is hunter2")

            val stored = repository.observeMessages(id).first().single()
            assertFalse("hunter2" in stored.text, stored.text)
            assertTrue(stored.text.contains("[redacted]"), stored.text)
            val summary = repository.observeConversations().first().single()
            assertFalse("hunter2" in summary.title, summary.title)
        }

    @Test
    fun `an assistant message with a token is stored masked`() =
        runTest {
            val id = repository.startSession()

            repository.appendAssistantMessage(id, "Open this: abcdef1234567890abcdef1234")

            val stored = repository.observeMessages(id).first().single()
            assertFalse("abcdef1234567890abcdef1234" in stored.text, stored.text)
            assertTrue(stored.text.contains("[redacted token]"), stored.text)
        }

    @Test
    fun `a normal message is stored unchanged`() =
        runTest {
            val id = repository.startSession()

            repository.appendUserMessage(id, "open settings")

            assertEquals(
                "open settings",
                repository
                    .observeMessages(id)
                    .first()
                    .single()
                    .text,
            )
        }

    @Test
    fun `finishing a session stores a summary of its requests`() =
        runTest {
            val id = repository.startSession()
            repository.appendUserMessage(id, "open settings")
            repository.appendUserMessage(id, "search for battery")

            repository.finishSession(id, SessionOutcome.COMPLETED)

            val stored = sessions.sessions.single { it.id == id }
            assertEquals("User asked: open settings; search for battery", stored.summary)
            assertEquals(SessionOutcome.COMPLETED, stored.outcome)
        }

    @Test
    fun `finishing a session without user messages leaves the summary null`() =
        runTest {
            val id = repository.startSession()

            repository.finishSession(id, SessionOutcome.CANCELLED)

            assertNull(sessions.sessions.single { it.id == id }.summary)
        }

    @Test
    fun `a masked secret never reaches the session summary`() =
        runTest {
            val id = repository.startSession()
            repository.appendUserMessage(id, "my password is hunter2")

            repository.finishSession(id, SessionOutcome.COMPLETED)

            val summary = sessions.sessions.single { it.id == id }.summary
            assertNotNull(summary)
            assertFalse("hunter2" in summary.orEmpty(), summary.orEmpty())
        }

    @Test
    fun `the list is capped by the requested limit`() =
        runTest {
            repeat(3) { index ->
                val id = repository.startSession()
                repository.appendUserMessage(id, "conversation $index")
            }

            assertEquals(2, repository.observeConversations(limit = 2).first().size)
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationTitleTest {
    @Test
    fun `blank input stays blank`() {
        assertEquals("", conversationTitle("   "))
    }

    @Test
    fun `whitespace and newlines collapse`() {
        assertEquals("open settings", conversationTitle("open\n settings"))
    }

    @Test
    fun `a long message is shortened with an ellipsis`() {
        val long = "a".repeat(ConversationRepository.TITLE_MAX_LENGTH + 10)

        val title = conversationTitle(long)

        assertEquals(ConversationRepository.TITLE_MAX_LENGTH, title.length)
        assertTrue(title.endsWith("…"))
    }

    @Test
    fun `a message at the limit is kept as is`() {
        val exact = "b".repeat(ConversationRepository.TITLE_MAX_LENGTH)

        assertEquals(exact, conversationTitle(exact))
    }
}
