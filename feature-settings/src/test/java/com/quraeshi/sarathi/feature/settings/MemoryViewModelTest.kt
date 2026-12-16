package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.repository.MemoryItem
import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.RememberResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MemoryViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setUpMainDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDownMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `stored memories appear in the list`() =
        runTest(dispatcher) {
            val repository = FakeMemoryRepository(listOf(coffee(), pune()))
            val viewModel = MemoryViewModel(repository)
            val job = launch(dispatcher) { viewModel.state.collect {} }

            assertEquals(
                listOf("I like filter coffee", "Lives in Pune"),
                viewModel.state.value.items
                    .map { it.text },
            )
            job.cancel()
        }

    @Test
    fun `searching narrows the list`() =
        runTest(dispatcher) {
            val repository = FakeMemoryRepository(listOf(coffee(), pune()))
            val viewModel = MemoryViewModel(repository)
            val job = launch(dispatcher) { viewModel.state.collect {} }

            viewModel.onQueryChange("coffee")

            assertEquals("coffee", viewModel.state.value.query)
            assertEquals(
                listOf("I like filter coffee"),
                viewModel.state.value.items
                    .map { it.text },
            )
            job.cancel()
        }

    @Test
    fun `pinning flips the current state of the item`() =
        runTest(dispatcher) {
            val repository = FakeMemoryRepository(listOf(coffee(), pune()))
            val viewModel = MemoryViewModel(repository)
            val job = launch(dispatcher) { viewModel.state.collect {} }

            viewModel.togglePin(coffee())
            viewModel.togglePin(coffee().copy(pinned = true))

            assertEquals(listOf(1L to true, 1L to false), repository.pinCalls)
            job.cancel()
        }

    @Test
    fun `deleting removes one item`() =
        runTest(dispatcher) {
            val repository = FakeMemoryRepository(listOf(coffee(), pune()))
            val viewModel = MemoryViewModel(repository)
            val job = launch(dispatcher) { viewModel.state.collect {} }

            viewModel.delete(coffee())

            assertEquals(listOf(1L), repository.forgotten)
            assertEquals(
                listOf("Lives in Pune"),
                viewModel.state.value.items
                    .map { it.text },
            )
            job.cancel()
        }

    @Test
    fun `delete all waits for confirmation`() =
        runTest(dispatcher) {
            val repository = FakeMemoryRepository(listOf(coffee(), pune()))
            val viewModel = MemoryViewModel(repository)
            val job = launch(dispatcher) { viewModel.state.collect {} }

            viewModel.onDeleteAllRequested()
            assertTrue(viewModel.state.value.confirmDeleteAll)
            assertEquals(2, viewModel.state.value.items.size)

            viewModel.onDeleteAllDismissed()
            assertFalse(viewModel.state.value.confirmDeleteAll)
            assertEquals(2, viewModel.state.value.items.size)

            viewModel.onDeleteAllRequested()
            viewModel.onDeleteAllConfirmed()
            assertFalse(viewModel.state.value.confirmDeleteAll)
            assertTrue(
                viewModel.state.value.items
                    .isEmpty(),
            )
            assertEquals(1, repository.clearCount)
            job.cancel()
        }

    private fun coffee() =
        MemoryItem(
            id = 1,
            category = MemoryCategory.PREFERENCE,
            text = "I like filter coffee",
            pinned = false,
            createdAt = 10,
            expiresAt = null,
            sourceSessionId = null,
        )

    private fun pune() =
        MemoryItem(
            id = 2,
            category = MemoryCategory.IDENTITY,
            text = "Lives in Pune",
            pinned = false,
            createdAt = 5,
            expiresAt = null,
            sourceSessionId = null,
        )

    private class FakeMemoryRepository(
        initial: List<MemoryItem>,
    ) : MemoryRepository {
        private val rows = MutableStateFlow(initial)
        val pinCalls = mutableListOf<Pair<Long, Boolean>>()
        val forgotten = mutableListOf<Long>()
        var clearCount = 0

        override fun observeMemories(): Flow<List<MemoryItem>> = rows

        override fun search(query: String): Flow<List<MemoryItem>> =
            rows.map { items ->
                items.filter { item -> item.text.contains(query, ignoreCase = true) }
            }

        override suspend fun remember(
            text: String,
            category: MemoryCategory,
            sourceSessionId: Long?,
            expiresAt: Long?,
        ): RememberResult = RememberResult.Rejected

        override suspend fun setPinned(
            id: Long,
            pinned: Boolean,
        ) {
            pinCalls += id to pinned
            rows.value =
                rows.value.map { item ->
                    if (item.id == id) item.copy(pinned = pinned) else item
                }
        }

        override suspend fun forget(id: Long) {
            forgotten += id
            rows.value = rows.value.filterNot { item -> item.id == id }
        }

        override suspend fun forgetAll() {
            clearCount++
            rows.value = emptyList()
        }

        override suspend fun count(): Int = rows.value.size
    }
}
