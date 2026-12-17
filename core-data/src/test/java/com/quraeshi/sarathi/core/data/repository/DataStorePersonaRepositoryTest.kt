package com.quraeshi.sarathi.core.data.repository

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DataStorePersonaRepositoryTest {
    private val settings = FakeSettingsRepository()
    private val repository = DataStorePersonaRepository(settings)

    @Test
    fun `the default persona is returned before anything is saved`() =
        runTest {
            assertEquals(AssistantProfile.Default, repository.persona())
        }

    @Test
    fun `a saved persona is returned with its own fields`() =
        runTest {
            val saved =
                AssistantProfile(
                    assistantName = "Mitra",
                    role = AssistantRole.STUDY_PARTNER,
                    customInstructions = "Keep answers short.",
                    userPreferredName = "Alex",
                )
            settings.updateAssistantProfile(saved)

            assertEquals(saved, repository.observePersona().first())
            assertEquals(saved, repository.persona())
        }

    private class FakeSettingsRepository : SettingsRepository {
        private val state = MutableStateFlow(UserSettings())

        override val settings: Flow<UserSettings> = state

        override suspend fun updateAssistantProfile(profile: AssistantProfile) {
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
