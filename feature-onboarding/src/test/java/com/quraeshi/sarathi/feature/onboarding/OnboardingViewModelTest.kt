package com.quraeshi.sarathi.feature.onboarding

import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.settings.AppTheme
import com.quraeshi.sarathi.core.model.settings.OnboardingStep
import com.quraeshi.sarathi.core.model.settings.ProviderSelection
import com.quraeshi.sarathi.core.model.settings.SafetyLimits
import com.quraeshi.sarathi.core.model.settings.StorageLimits
import com.quraeshi.sarathi.core.model.settings.ThemeMode
import com.quraeshi.sarathi.core.model.settings.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

class OnboardingViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeSettingsRepository
    private lateinit var viewModel: OnboardingViewModel

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeSettingsRepository()
        viewModel = OnboardingViewModel(repository)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `stored step and profile are restored on start`() {
        val stored =
            UserSettings(
                assistantProfile = AssistantProfile(assistantName = "Nova", role = AssistantRole.COACH),
                onboardingStep = OnboardingStep.PERMISSIONS,
            )
        val restored = OnboardingViewModel(FakeSettingsRepository(stored))

        assertEquals(OnboardingStep.PERMISSIONS, restored.uiState.value.step)
        assertEquals("Nova", restored.uiState.value.profile.assistantName)
        assertEquals(AssistantRole.COACH, restored.uiState.value.profile.role)
        assertFalse(restored.uiState.value.loading)
    }

    @Test
    fun `profile edits update state and repository`() =
        runTest {
            viewModel.onAssistantNameChange("Nova")
            viewModel.onUserPreferredNameChange("Alex")
            viewModel.onRoleSelected(AssistantRole.STUDY_PARTNER)

            assertEquals("Nova", viewModel.uiState.value.profile.assistantName)
            assertEquals("Alex", viewModel.uiState.value.profile.userPreferredName)
            assertEquals(AssistantRole.STUDY_PARTNER, repository.current().assistantProfile.role)
        }

    @Test
    fun `next and back move through steps and persist progress`() =
        runTest {
            viewModel.onNext()
            assertEquals(OnboardingStep.PERSONALIZE, viewModel.uiState.value.step)
            assertEquals(OnboardingStep.PERSONALIZE, repository.current().onboardingStep)

            viewModel.onNext()
            assertEquals(OnboardingStep.VOICE_PROVIDER, viewModel.uiState.value.step)

            viewModel.onBack()
            assertEquals(OnboardingStep.PERSONALIZE, viewModel.uiState.value.step)
            assertEquals(OnboardingStep.PERSONALIZE, repository.current().onboardingStep)

            viewModel.onBack()
            viewModel.onBack()
            assertEquals(OnboardingStep.WELCOME, viewModel.uiState.value.step)
        }

    @Test
    fun `provider selection and clearing are persisted`() =
        runTest {
            val preset = VoiceProviderPresets.first()
            viewModel.onVoiceProviderSelected(preset)
            assertEquals(preset.id, repository.current().voiceProvider.providerId)

            viewModel.onVoiceProviderCleared()
            assertTrue(
                repository
                    .current()
                    .voiceProvider.providerId
                    .isEmpty(),
            )

            val actionPreset = ActionProviderPresets.first()
            viewModel.onActionProviderSelected(actionPreset)
            assertEquals(actionPreset.id, repository.current().actionProvider.providerId)

            viewModel.onActionProviderCleared()
            assertTrue(
                repository
                    .current()
                    .actionProvider.providerId
                    .isEmpty(),
            )
        }

    @Test
    fun `avatar selection is persisted`() =
        runTest {
            viewModel.onAvatarSelected(AvatarChoice.CHARACTER)

            assertEquals(AvatarChoice.CHARACTER, viewModel.uiState.value.avatarChoice)
            assertEquals(AvatarChoice.CHARACTER, repository.current().avatarChoice)
        }

    @Test
    fun `finishing marks onboarding complete`() =
        runTest {
            viewModel.onFinish()

            assertTrue(viewModel.uiState.value.completed)
            assertTrue(repository.current().onboardingCompleted)
        }

    @Test
    fun `next on the last step does not overflow`() =
        runTest {
            repeat(OnboardingStep.entries.size + 2) { viewModel.onNext() }

            assertEquals(OnboardingStep.READY, viewModel.uiState.value.step)
        }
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
