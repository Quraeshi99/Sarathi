package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.db.SessionOutcome
import com.quraeshi.sarathi.core.data.db.ThreadType
import com.quraeshi.sarathi.core.data.repository.ConversationRepository
import com.quraeshi.sarathi.core.data.repository.ConversationSummary
import com.quraeshi.sarathi.core.data.repository.MemoryEditResult
import com.quraeshi.sarathi.core.data.repository.MemoryItem
import com.quraeshi.sarathi.core.data.repository.MemoryRepository
import com.quraeshi.sarathi.core.data.repository.PersonaRepository
import com.quraeshi.sarathi.core.data.repository.RememberResult
import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.data.repository.SoulNote
import com.quraeshi.sarathi.core.data.repository.SoulRepository
import com.quraeshi.sarathi.core.data.repository.SoulResult
import com.quraeshi.sarathi.core.data.repository.StoredMessage
import com.quraeshi.sarathi.core.data.repository.StoredStep
import com.quraeshi.sarathi.core.data.repository.ThreadFilter
import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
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
class AssistantIdentityViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeSettingsRepository
    private val soulRepository = FakeSoulRepository()
    private val memoryRepository = FakeMemoryRepository()
    private val conversationRepository = FakeConversationRepository()

    private fun viewModel(): AssistantIdentityViewModel =
        AssistantIdentityViewModel(
            settingsRepository = repository,
            personaRepository = FakePersonaRepository(repository),
            soulRepository = soulRepository,
            memoryRepository = memoryRepository,
            conversationRepository = conversationRepository,
        )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository =
            FakeSettingsRepository(
                UserSettings(
                    assistantProfile =
                        AssistantProfile(
                            assistantName = "Nova",
                            role = AssistantRole.COACH,
                            tone = AssistantTone.CALM,
                            userPreferredName = "Alex",
                        ),
                ),
            )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `stored profile is loaded into state`() {
        val viewModel = viewModel()

        assertFalse(viewModel.uiState.value.loading)
        assertEquals("Nova", viewModel.uiState.value.profile.assistantName)
        assertEquals(AssistantRole.COACH, viewModel.uiState.value.profile.role)
    }

    @Test
    fun `edits are kept in state until saved`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onAssistantNameChange("Saathi")
            viewModel.onRoleSelected(AssistantRole.COMPANION)
            viewModel.onToneSelected(AssistantTone.PLAYFUL)

            assertEquals("Saathi", viewModel.uiState.value.profile.assistantName)
            assertEquals("Nova", repository.current().assistantProfile.assistantName)

            viewModel.onSave()

            assertEquals("Saathi", repository.current().assistantProfile.assistantName)
            assertEquals(AssistantRole.COMPANION, repository.current().assistantProfile.role)
            assertEquals(AssistantTone.PLAYFUL, repository.current().assistantProfile.tone)
            assertTrue(viewModel.uiState.value.saved)
            assertFalse(viewModel.uiState.value.saving)

            viewModel.consumeSaved()
            assertFalse(viewModel.uiState.value.saved)
        }

    @Test
    fun `custom instructions and preferred name persist on save`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onUserPreferredNameChange("Sam")
            viewModel.onCustomInstructionsChange("Always answer briefly")
            viewModel.onSave()

            assertEquals("Sam", repository.current().assistantProfile.userPreferredName)
            assertEquals(
                "Always answer briefly",
                repository.current().assistantProfile.customInstructions,
            )
        }

    @Test
    fun `persona and soul rules appear in the context preview`() =
        runTest {
            soulRepository.add("Always reply in Hindi")
            memoryRepository.remember("Likes filter coffee", MemoryCategory.PREFERENCE)
            val viewModel = viewModel()

            val state = viewModel.uiState.value
            assertTrue(state.contextPreview.contains("You are Nova, a coach."), state.contextPreview)
            assertTrue(state.contextPreview.contains("Always reply in Hindi"), state.contextPreview)
            assertTrue(state.contextPreview.contains("Likes filter coffee"), state.contextPreview)
            assertTrue(state.contextTokens > 0)
        }

    @Test
    fun `an unsaved edit is reflected in the preview`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onAssistantNameChange("Saathi")

            assertTrue(
                viewModel.uiState.value.contextPreview
                    .contains("You are Saathi,"),
                viewModel.uiState.value.contextPreview,
            )
        }

    @Test
    fun `soul rules are listed and can be deleted`() =
        runTest {
            soulRepository.add("Always reply in Hindi")
            val viewModel = viewModel()

            val listed = viewModel.uiState.value.soulNotes
            assertEquals(listOf("Always reply in Hindi"), listed.map { note -> note.text })

            viewModel.onSoulNoteDelete(listed.single())

            assertTrue(
                viewModel.uiState.value.soulNotes
                    .isEmpty(),
            )
            assertEquals(listOf(listed.single().id), soulRepository.forgotten)
        }
}

private class FakePersonaRepository(
    private val settings: FakeSettingsRepository,
) : PersonaRepository {
    override fun observePersona(): Flow<AssistantProfile> =
        settings.settings.map { snapshot -> snapshot.assistantProfile }

    override suspend fun persona(): AssistantProfile = observePersona().first()
}

private class FakeMemoryRepository : MemoryRepository {
    private val rows = MutableStateFlow<List<MemoryItem>>(emptyList())
    private var nextId = 1L

    override fun observeMemories(): Flow<List<MemoryItem>> = rows

    override fun search(query: String): Flow<List<MemoryItem>> = rows

    override suspend fun remember(
        text: String,
        category: MemoryCategory,
        sourceSessionId: Long?,
        expiresAt: Long?,
    ): RememberResult {
        val item =
            MemoryItem(
                id = nextId++,
                category = category,
                text = text,
                pinned = false,
                createdAt = nextId,
                expiresAt = expiresAt,
                sourceSessionId = sourceSessionId,
            )
        rows.update { current -> listOf(item) + current }
        return RememberResult.Stored(item = item, redacted = false)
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

    override suspend fun count(): Int = rows.value.size
}

private class FakeConversationRepository : ConversationRepository {
    override fun observeMessages(sessionId: Long): Flow<List<StoredMessage>> = flowOf(emptyList())

    override fun observeConversations(
        limit: Int,
        query: String,
        filter: ThreadFilter,
    ): Flow<List<ConversationSummary>> = flowOf(emptyList())

    override suspend fun latestSessionId(): Long? = null

    override suspend fun startSession(
        threadType: ThreadType,
        title: String,
    ): Long = 1

    override suspend fun renameSession(
        sessionId: Long,
        title: String,
    ) = Unit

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

    override suspend fun deleteSession(sessionId: Long) = Unit
}

private class FakeSoulRepository : SoulRepository {
    private val rows = MutableStateFlow<List<SoulNote>>(emptyList())
    val forgotten = mutableListOf<Long>()
    private var nextId = 1L

    override fun observeNotes(): Flow<List<SoulNote>> = rows

    override suspend fun add(text: String): SoulResult {
        val note = SoulNote(id = nextId++, text = text, createdAt = 0)
        rows.update { current -> listOf(note) + current }
        return SoulResult.Stored(note = note, redacted = false)
    }

    override suspend fun forget(id: Long) {
        forgotten += id
        rows.update { current -> current.filterNot { note -> note.id == id } }
    }

    override suspend fun forgetAll() {
        rows.value = emptyList()
    }

    override suspend fun count(): Int = rows.value.size
}

private class FakeSettingsRepository(
    initial: UserSettings = UserSettings(),
) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: Flow<UserSettings> = state

    fun current(): UserSettings = state.value

    override suspend fun updateAssistantProfile(profile: AssistantProfile) {
        state.update { it.copy(assistantProfile = profile) }
    }

    override suspend fun updateVoiceProvider(selection: ProviderSelection) {
        state.update { it.copy(voiceProvider = selection) }
    }

    override suspend fun updateActionProvider(selection: ProviderSelection) {
        state.update { it.copy(actionProvider = selection) }
    }

    override suspend fun updateAvatarChoice(choice: AvatarChoice) {
        state.update { it.copy(avatarChoice = choice) }
    }

    override suspend fun updateRoutingMode(mode: RoutingMode) {
        state.update { it.copy(routingMode = mode) }
    }

    override suspend fun setOnboardingStep(step: OnboardingStep) {
        state.update { it.copy(onboardingStep = step) }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        state.update { it.copy(onboardingCompleted = completed) }
    }

    override suspend fun updateSafetyLimits(limits: SafetyLimits) {
        state.update { it.copy(safetyLimits = limits) }
    }

    override suspend fun updateThemeMode(mode: ThemeMode) {
        state.update { it.copy(themeMode = mode) }
    }

    override suspend fun updateAppTheme(theme: AppTheme) {
        state.update { it.copy(appTheme = theme) }
    }

    override suspend fun updateAutomaticMemory(enabled: Boolean) {
        state.update { it.copy(automaticMemory = enabled) }
    }

    override suspend fun updateStorageLimits(limits: StorageLimits) = Unit
}
