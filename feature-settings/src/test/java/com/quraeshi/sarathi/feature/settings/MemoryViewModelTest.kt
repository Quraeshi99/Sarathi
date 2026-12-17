package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.repository.MemoryEditResult
import com.quraeshi.sarathi.core.data.repository.MemoryItem
import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.RememberResult
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.settings.AppTheme
import com.quraeshi.sarathi.core.model.settings.OnboardingStep
import com.quraeshi.sarathi.core.model.settings.ProviderSelection
import com.quraeshi.sarathi.core.model.settings.SafetyLimits
import com.quraeshi.sarathi.core.model.settings.StorageLimits
import com.quraeshi.sarathi.core.model.settings.ThemeMode
import com.quraeshi.sarathi.core.model.settings.UserSettings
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
            val viewModel = MemoryViewModel(repository, FakeSettingsRepository())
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
            val viewModel = MemoryViewModel(repository, FakeSettingsRepository())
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
            val viewModel = MemoryViewModel(repository, FakeSettingsRepository())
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
            val viewModel = MemoryViewModel(repository, FakeSettingsRepository())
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
            val viewModel = MemoryViewModel(repository, FakeSettingsRepository())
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

    @Test
    fun `editing opens with the current text and saves the new text`() =
        runTest(dispatcher) {
            val repository = FakeMemoryRepository(listOf(coffee(), pune()))
            val viewModel = MemoryViewModel(repository, FakeSettingsRepository())
            val job = launch(dispatcher) { viewModel.state.collect {} }

            viewModel.onEditRequested(coffee())
            assertEquals(
                1L,
                viewModel.state.value.editing
                    ?.id,
            )
            assertEquals("I like filter coffee", viewModel.state.value.editText)

            viewModel.onEditTextChange("I like black coffee")
            viewModel.onEditSave()

            assertTrue(viewModel.state.value.editing == null)
            assertEquals(listOf(1L to "I like black coffee"), repository.editCalls)
            assertEquals(
                listOf("I like black coffee", "Lives in Pune"),
                viewModel.state.value.items
                    .map { it.text },
            )
            job.cancel()
        }

    @Test
    fun `a rejected edit keeps the dialog open and explains why`() =
        runTest(dispatcher) {
            val repository = FakeMemoryRepository(listOf(coffee(), pune()))
            val viewModel = MemoryViewModel(repository, FakeSettingsRepository())
            val job = launch(dispatcher) { viewModel.state.collect {} }

            viewModel.onEditRequested(coffee())
            viewModel.onEditTextChange("ok")
            viewModel.onEditSave()

            assertEquals(
                1L,
                viewModel.state.value.editing
                    ?.id,
            )
            assertTrue(viewModel.state.value.editRejected)
            assertFalse(viewModel.state.value.editFailed)

            viewModel.onEditTextChange("I like black coffee")
            assertFalse(viewModel.state.value.editRejected)
            job.cancel()
        }

    @Test
    fun `a failed edit keeps the dialog open without losing the draft`() =
        runTest(dispatcher) {
            val repository = FakeMemoryRepository(listOf(coffee(), pune()))
            repository.editFailure = true
            val viewModel = MemoryViewModel(repository, FakeSettingsRepository())
            val job = launch(dispatcher) { viewModel.state.collect {} }

            viewModel.onEditRequested(coffee())
            viewModel.onEditTextChange("I like black coffee")
            viewModel.onEditSave()

            assertTrue(viewModel.state.value.editFailed)
            assertEquals("I like black coffee", viewModel.state.value.editText)
            job.cancel()
        }

    @Test
    fun `dismissing the editor discards the draft`() =
        runTest(dispatcher) {
            val repository = FakeMemoryRepository(listOf(coffee(), pune()))
            val viewModel = MemoryViewModel(repository, FakeSettingsRepository())
            val job = launch(dispatcher) { viewModel.state.collect {} }

            viewModel.onEditRequested(coffee())
            viewModel.onEditTextChange("draft")
            viewModel.onEditDismissed()

            assertTrue(viewModel.state.value.editing == null)
            assertTrue(repository.editCalls.isEmpty())
            assertEquals(
                "I like filter coffee",
                viewModel.state.value.items
                    .first()
                    .text,
            )
            job.cancel()
        }

    @Test
    fun `automatic memory starts enabled and reflects the stored setting`() =
        runTest(dispatcher) {
            val repository = FakeMemoryRepository(listOf(coffee()))
            val settings = FakeSettingsRepository(initial = false)
            val viewModel = MemoryViewModel(repository, settings)
            val job = launch(dispatcher) { viewModel.state.collect {} }

            assertFalse(viewModel.state.value.automaticMemory)
            job.cancel()
        }

    @Test
    fun `toggling automatic memory saves the new value`() =
        runTest(dispatcher) {
            val repository = FakeMemoryRepository(listOf(coffee()))
            val settings = FakeSettingsRepository()
            val viewModel = MemoryViewModel(repository, settings)
            val job = launch(dispatcher) { viewModel.state.collect {} }

            assertTrue(viewModel.state.value.automaticMemory)

            viewModel.onAutomaticMemoryChange(false)

            assertEquals(listOf(false), settings.autoMemoryCalls)
            assertFalse(viewModel.state.value.automaticMemory)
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
        val editCalls = mutableListOf<Pair<Long, String>>()
        var clearCount = 0
        var editFailure = false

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

        override suspend fun edit(
            id: Long,
            text: String,
        ): MemoryEditResult {
            editCalls += id to text
            if (editFailure) error("disk full")
            val items = rows.value
            val existing = items.firstOrNull { item -> item.id == id }
            val result =
                when {
                    existing == null -> {
                        MemoryEditResult.NotFound
                    }

                    text.trim().length < 3 -> {
                        MemoryEditResult.Rejected
                    }

                    else -> {
                        rows.value =
                            items.map { item ->
                                if (item.id == existing.id) item.copy(text = text.trim()) else item
                            }
                        MemoryEditResult.Updated(redacted = false)
                    }
                }
            return result
        }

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

    private class FakeSettingsRepository(
        initial: Boolean = true,
    ) : SettingsRepository {
        private val state = MutableStateFlow(UserSettings(automaticMemory = initial))
        val autoMemoryCalls = mutableListOf<Boolean>()

        override val settings: Flow<UserSettings> = state

        override suspend fun updateAssistantProfile(profile: AssistantProfile) = Unit

        override suspend fun updateVoiceProvider(selection: ProviderSelection) = Unit

        override suspend fun updateActionProvider(selection: ProviderSelection) = Unit

        override suspend fun updateAvatarChoice(choice: AvatarChoice) = Unit

        override suspend fun updateRoutingMode(mode: RoutingMode) = Unit

        override suspend fun setOnboardingStep(step: OnboardingStep) = Unit

        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit

        override suspend fun updateSafetyLimits(limits: SafetyLimits) = Unit

        override suspend fun updateThemeMode(mode: ThemeMode) = Unit

        override suspend fun updateAppTheme(theme: AppTheme) = Unit

        override suspend fun updateStorageLimits(limits: StorageLimits) = Unit

        override suspend fun updateAutomaticMemory(enabled: Boolean) {
            autoMemoryCalls += enabled
            state.value = state.value.copy(automaticMemory = enabled)
        }
    }
}
