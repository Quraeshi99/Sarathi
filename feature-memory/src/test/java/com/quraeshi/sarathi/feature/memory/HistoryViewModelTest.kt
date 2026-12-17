package com.quraeshi.sarathi.feature.memory

import com.quraeshi.sarathi.core.data.db.SessionOutcome
import com.quraeshi.sarathi.core.data.db.ThreadType
import com.quraeshi.sarathi.core.data.repository.ActiveSessionStore
import com.quraeshi.sarathi.core.data.repository.ConversationRepository
import com.quraeshi.sarathi.core.data.repository.ConversationSummary
import com.quraeshi.sarathi.core.data.repository.StoredMessage
import com.quraeshi.sarathi.core.data.repository.StoredStep
import com.quraeshi.sarathi.core.data.repository.ThreadFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = FakeHistoryRepository()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `list is grouped and search and filter reach the repository`() =
        runTest(dispatcher) {
            repository.summaries.value =
                listOf(
                    summary(1, "Coffee plan", startedAt = 10_000),
                    summary(2, "Old trip", startedAt = 1_000),
                )
            val viewModel = HistoryViewModel(repository, activeSession(), clock = { 10_000 })
            advanceUntilIdle()

            assertEquals(
                2,
                viewModel.state.value.sections
                    .flatMap { it.items }
                    .size,
            )

            viewModel.onQueryChange("coffee")
            viewModel.onFilterChange(ThreadFilter.SIDE)
            advanceUntilIdle()

            assertEquals("coffee", repository.lastQuery)
            assertEquals(ThreadFilter.SIDE, repository.lastFilter)
        }

    @Test
    fun `delete is two step and clears the active selection`() =
        runTest(dispatcher) {
            val item = summary(5, "Delete me", startedAt = 10_000)
            repository.summaries.value = listOf(item)
            val active = activeSession(selected = 5L)
            val viewModel = HistoryViewModel(repository, active, clock = { 10_000 })
            advanceUntilIdle()

            viewModel.requestDelete(
                viewModel.state.value.conversations
                    .single(),
            )
            assertNull(repository.deleted.singleOrNull())
            viewModel.confirmDelete()
            advanceUntilIdle()

            assertEquals(listOf(5L), repository.deleted)
            assertNull(active.sessionId.value)
        }

    @Test
    fun `rename delegates to the repository and closes the dialog`() =
        runTest(dispatcher) {
            repository.summaries.value = listOf(summary(7, "Old", startedAt = 10_000))
            val viewModel = HistoryViewModel(repository, activeSession(), clock = { 10_000 })
            advanceUntilIdle()

            viewModel.requestRename(
                viewModel.state.value.conversations
                    .single(),
            )
            assertEquals("Old", viewModel.state.value.renameText)
            viewModel.onRenameTextChange("New name")
            viewModel.confirmRename()
            advanceUntilIdle()

            assertEquals(listOf(7L to "New name"), repository.renamed)
            assertNull(viewModel.state.value.pendingRename)
        }

    private fun activeSession(selected: Long? = null): ActiveSessionStore =
        ActiveSessionStore(
            repository,
            CoroutineScope(dispatcher),
            dispatcher,
        ).also { if (selected != null) it.select(selected) }

    private fun summary(
        id: Long,
        title: String,
        startedAt: Long,
    ) = ConversationSummary(
        id = id,
        title = title,
        preview = "preview",
        startedAt = startedAt,
        messageCount = 1,
        isSideThread = false,
    )

    private class FakeHistoryRepository : ConversationRepository {
        val summaries = MutableStateFlow<List<ConversationSummary>>(emptyList())
        val deleted = mutableListOf<Long>()
        val renamed = mutableListOf<Pair<Long, String>>()
        var lastQuery = ""
        var lastFilter = ThreadFilter.ALL

        override fun observeMessages(sessionId: Long): Flow<List<StoredMessage>> = flowOf(emptyList())

        override fun observeConversations(
            limit: Int,
            query: String,
            filter: ThreadFilter,
        ): Flow<List<ConversationSummary>> {
            lastQuery = query
            lastFilter = filter
            return summaries
        }

        override suspend fun latestSessionId(): Long? = summaries.value.firstOrNull()?.id

        override suspend fun startSession(
            threadType: ThreadType,
            title: String,
        ): Long = 1

        override suspend fun renameSession(
            sessionId: Long,
            title: String,
        ) {
            renamed += sessionId to title
        }

        override suspend fun messagesForSession(sessionId: Long): List<StoredMessage> = emptyList()

        override suspend fun mergeMessages(
            sourceSessionId: Long,
            targetSessionId: Long,
            messageIds: List<Long>,
        ): Int = 0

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
        ) = Unit

        override suspend fun deleteSession(sessionId: Long) {
            deleted += sessionId
        }
    }
}
