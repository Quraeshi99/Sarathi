package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.data.repository.SettingsRepository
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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
class UserProfileViewModelTest {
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
    fun `the stored profile is loaded`() =
        runTest(dispatcher) {
            val repository =
                FakeSettingsRepository(
                    AssistantProfile(
                        userPreferredName = "Alex",
                        userCity = "Pune",
                        userLanguages = "Hindi, English",
                        userAbout = "Works night shifts.",
                    ),
                )
            val viewModel = UserProfileViewModel(repository)

            advanceUntilIdle()

            assertFalse(viewModel.state.value.loading)
            assertEquals("Alex", viewModel.state.value.profile.userPreferredName)
            assertEquals("Pune", viewModel.state.value.profile.userCity)
            assertEquals("Hindi, English", viewModel.state.value.profile.userLanguages)
            assertEquals("Works night shifts.", viewModel.state.value.profile.userAbout)
        }

    @Test
    fun `edits stay in the draft until save`() =
        runTest(dispatcher) {
            val repository = FakeSettingsRepository()
            val viewModel = UserProfileViewModel(repository)
            advanceUntilIdle()

            viewModel.onPreferredNameChange("Sam")
            viewModel.onCityChange("Mumbai")

            assertEquals("Sam", viewModel.state.value.profile.userPreferredName)
            assertEquals("Mumbai", viewModel.state.value.profile.userCity)
            assertEquals(null, repository.savedProfile)
        }

    @Test
    fun `save trims user fields and keeps the assistant identity`() =
        runTest(dispatcher) {
            val repository =
                FakeSettingsRepository(
                    AssistantProfile(
                        assistantName = "Nova",
                        role = AssistantRole.COACH,
                        tone = AssistantTone.CALM,
                        customInstructions = "Keep answers short.",
                    ),
                )
            val viewModel = UserProfileViewModel(repository)
            advanceUntilIdle()

            viewModel.onPreferredNameChange("  Sam  ")
            viewModel.onCityChange("  Mumbai  ")
            viewModel.onLanguagesChange("  Hindi, English  ")
            viewModel.onAboutChange("  Works night shifts.  ")
            viewModel.onSave()
            advanceUntilIdle()

            val saved = requireNotNull(repository.savedProfile)
            assertEquals("Sam", saved.userPreferredName)
            assertEquals("Mumbai", saved.userCity)
            assertEquals("Hindi, English", saved.userLanguages)
            assertEquals("Works night shifts.", saved.userAbout)
            assertEquals("Nova", saved.assistantName)
            assertEquals(AssistantRole.COACH, saved.role)
            assertEquals(AssistantTone.CALM, saved.tone)
            assertEquals("Keep answers short.", saved.customInstructions)
            assertTrue(viewModel.state.value.saved)
            assertFalse(viewModel.state.value.failed)
        }

    @Test
    fun `a failed save keeps the draft and reports the failure`() =
        runTest(dispatcher) {
            val repository = FakeSettingsRepository()
            repository.failSave = true
            val viewModel = UserProfileViewModel(repository)
            advanceUntilIdle()

            viewModel.onPreferredNameChange("Sam")
            viewModel.onSave()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.failed)
            assertFalse(viewModel.state.value.saved)
            assertEquals("Sam", viewModel.state.value.profile.userPreferredName)
        }

    @Test
    fun `consumeSaved clears the one-shot flag`() =
        runTest(dispatcher) {
            val repository = FakeSettingsRepository()
            val viewModel = UserProfileViewModel(repository)
            advanceUntilIdle()

            viewModel.onSave()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.saved)

            viewModel.consumeSaved()

            assertFalse(viewModel.state.value.saved)
        }

    private class FakeSettingsRepository(
        initial: AssistantProfile = AssistantProfile.Default,
    ) : SettingsRepository {
        private val state = MutableStateFlow(UserSettings(assistantProfile = initial))
        var savedProfile: AssistantProfile? = null
        var failSave = false

        override val settings: Flow<UserSettings> = state

        override suspend fun updateAssistantProfile(profile: AssistantProfile) {
            if (failSave) error("disk full")
            savedProfile = profile
            state.value = state.value.copy(assistantProfile = profile)
        }

        override suspend fun updateVoiceProvider(selection: ProviderSelection) = Unit

        override suspend fun updateActionProvider(selection: ProviderSelection) = Unit

        override suspend fun updateAvatarChoice(choice: AvatarChoice) = Unit

        override suspend fun updateRoutingMode(mode: RoutingMode) = Unit

        override suspend fun setOnboardingStep(step: OnboardingStep) = Unit

        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit

        override suspend fun updateSafetyLimits(limits: SafetyLimits) = Unit

        override suspend fun updateThemeMode(mode: ThemeMode) = Unit

        override suspend fun updateAppTheme(theme: AppTheme) = Unit

        override suspend fun updateAutomaticMemory(enabled: Boolean) = Unit

        override suspend fun updateStorageLimits(limits: StorageLimits) = Unit
    }
}
