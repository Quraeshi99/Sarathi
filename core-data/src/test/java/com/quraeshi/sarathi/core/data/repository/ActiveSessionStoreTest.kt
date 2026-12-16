package com.quraeshi.sarathi.core.data.repository

import com.quraeshi.sarathi.core.data.db.SessionOutcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ActiveSessionStoreTest {
    @Test
    fun `a cold start resumes the latest conversation`() =
        runTest(UnconfinedTestDispatcher()) {
            val store =
                ActiveSessionStore(
                    FakeConversationRepository(latest = 7L),
                    this,
                    UnconfinedTestDispatcher(testScheduler),
                )

            assertEquals(7L, store.sessionId.value)
        }

    @Test
    fun `a fresh install has no conversation until the first message`() =
        runTest(UnconfinedTestDispatcher()) {
            val repository = FakeConversationRepository(latest = null)
            val store = ActiveSessionStore(repository, this, UnconfinedTestDispatcher(testScheduler))

            assertNull(store.sessionId.value)
            assertEquals(0, repository.createdIds.size)
        }

    @Test
    fun `ensureSession creates one conversation and reuses it`() =
        runTest(UnconfinedTestDispatcher()) {
            val repository = FakeConversationRepository(latest = null)
            val store = ActiveSessionStore(repository, this, UnconfinedTestDispatcher(testScheduler))

            val first = store.ensureSession()
            val second = store.ensureSession()

            assertEquals(first, second)
            assertEquals(1, repository.createdIds.size)
        }

    @Test
    fun `selecting null starts a fresh conversation on the next message`() =
        runTest(UnconfinedTestDispatcher()) {
            val repository = FakeConversationRepository(latest = 4L)
            val store = ActiveSessionStore(repository, this, UnconfinedTestDispatcher(testScheduler))

            store.select(null)
            val fresh = store.ensureSession()

            assertEquals(fresh, store.sessionId.value)
            assertEquals(listOf(fresh), repository.createdIds)
        }

    @Test
    fun `starting a new chat closes the previous one`() =
        runTest(UnconfinedTestDispatcher()) {
            val repository = FakeConversationRepository(latest = 9L)
            val store = ActiveSessionStore(repository, this, UnconfinedTestDispatcher(testScheduler))

            store.startNewChat()

            assertEquals(SessionOutcome.COMPLETED, repository.finished[9L])
            assertNull(store.sessionId.value)
        }
}

/** Minimal repository used to test the active-session state machine. */
internal class FakeConversationRepository(
    private var latest: Long?,
) : ConversationRepository {
    val createdIds = mutableListOf<Long>()
    val finished = mutableMapOf<Long, SessionOutcome>()
    private var nextId = 100L

    override fun observeMessages(sessionId: Long): Flow<List<StoredMessage>> = flowOf(emptyList())

    override fun observeConversations(limit: Int): Flow<List<ConversationSummary>> = flowOf(emptyList())

    override suspend fun latestSessionId(): Long? = latest

    override suspend fun startSession(): Long {
        val id = nextId++
        createdIds += id
        latest = id
        return id
    }

    override suspend fun appendUserMessage(
        sessionId: Long,
        text: String,
    ) = Unit

    override suspend fun appendAssistantMessage(
        sessionId: Long,
        text: String,
    ) = Unit

    override suspend fun appendStep(
        sessionId: Long,
        step: StoredStep,
    ) = Unit

    override suspend fun finishSession(
        sessionId: Long,
        outcome: SessionOutcome,
    ) {
        finished[sessionId] = outcome
    }

    override suspend fun deleteSession(sessionId: Long) = Unit
}
