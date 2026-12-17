package com.quraeshi.sarathi.feature.settings

import com.quraeshi.sarathi.core.data.repository.SettingsRepository
import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.provider.ProviderRegistry
import com.quraeshi.sarathi.core.model.provider.ProviderRoute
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
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ModelsViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val settings = FakeModelsSettings()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `empty settings load an unconfigured session route`() =
        runTest(dispatcher) {
            val viewModel = ModelsViewModel(settings)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.loading)
            assertFalse(
                viewModel.state.value.route
                    ?.ready ?: true,
            )
            assertTrue(
                viewModel.state.value.route
                    ?.conversation is ProviderRoute.Unconfigured,
            )
        }

    @Test
    fun `conversation and action providers are selected independently`() =
        runTest(dispatcher) {
            val viewModel = ModelsViewModel(settings)
            advanceUntilIdle()

            viewModel.selectConversationProvider(ProviderRegistry.GEMINI_LIVE)
            viewModel.selectActionProvider(ProviderRegistry.OPENROUTER)
            advanceUntilIdle()

            assertEquals(ProviderRegistry.GEMINI_LIVE, settings.state.value.voiceProvider.providerId)
            assertEquals("gemini-2.5-flash", settings.state.value.voiceProvider.modelId)
            assertEquals(ProviderRegistry.OPENROUTER, settings.state.value.actionProvider.providerId)
            assertEquals("openai/gpt-4o-mini", settings.state.value.actionProvider.modelId)
            assertTrue(
                viewModel.state.value.route
                    ?.ready ?: false,
            )
            val route =
                viewModel.state.value.route
                    ?.conversation as ProviderRoute.Ready
            assertEquals("gemini-2.5-flash", route.modelId)
        }

    @Test
    fun `model editing trims blanks and bounds length`() =
        runTest(dispatcher) {
            val viewModel = ModelsViewModel(settings)
            viewModel.selectConversationProvider(ProviderRegistry.OPENAI)
            advanceUntilIdle()

            viewModel.setConversationModel("  gpt-4o  ")
            advanceUntilIdle()
            assertEquals("gpt-4o", settings.state.value.voiceProvider.modelId)

            viewModel.setConversationModel("m".repeat(200))
            advanceUntilIdle()
            assertEquals(120, settings.state.value.voiceProvider.modelId.length)
        }

    @Test
    fun `routing mode switch to single model reuses conversation provider and warns`() =
        runTest(dispatcher) {
            val viewModel = ModelsViewModel(settings)
            viewModel.selectConversationProvider(ProviderRegistry.GEMINI_LIVE)
            viewModel.selectActionProvider(ProviderRegistry.OPENROUTER)
            advanceUntilIdle()

            viewModel.setRoutingMode(RoutingMode.SINGLE_MODEL)
            advanceUntilIdle()

            assertEquals(RoutingMode.SINGLE_MODEL, settings.state.value.routingMode)
            val route = viewModel.state.value.route
            assertNotNull(route)
            assertTrue(route!!.singleModelMode)
            assertEquals(
                ProviderRegistry.GEMINI_LIVE,
                (route.action as ProviderRoute.Ready).provider.id,
            )
            assertNotNull(route.warning)
        }

    @Test
    fun `presets configure both selections and mode`() =
        runTest(dispatcher) {
            val viewModel = ModelsViewModel(settings)
            advanceUntilIdle()
            val customPreset = ProviderRegistry.presets.first { preset -> preset.singleModelWarning }

            viewModel.applyPreset(customPreset)
            advanceUntilIdle()

            assertEquals(RoutingMode.SINGLE_MODEL, settings.state.value.routingMode)
            assertEquals(ProviderRegistry.CUSTOM_OPENAI, settings.state.value.voiceProvider.providerId)
            assertEquals(ProviderRegistry.CUSTOM_OPENAI, settings.state.value.actionProvider.providerId)
            assertEquals(ModelsNotice.UPDATED, viewModel.state.value.notice)
            viewModel.clearNotice()
            assertEquals(null, viewModel.state.value.notice)
        }

    @Test
    fun `unknown provider ids are ignored`() =
        runTest(dispatcher) {
            val viewModel = ModelsViewModel(settings)
            advanceUntilIdle()

            viewModel.selectConversationProvider("missing")
            viewModel.selectActionProvider("missing")
            advanceUntilIdle()

            assertFalse(settings.state.value.voiceProvider.isConfigured)
            assertFalse(settings.state.value.actionProvider.isConfigured)
        }

    private class FakeModelsSettings : SettingsRepository {
        val state = MutableStateFlow(UserSettings())
        override val settings: Flow<UserSettings> = state

        override suspend fun updateAssistantProfile(profile: AssistantProfile) = Unit

        override suspend fun updateVoiceProvider(selection: ProviderSelection) {
            state.value = state.value.copy(voiceProvider = selection)
        }

        override suspend fun updateActionProvider(selection: ProviderSelection) {
            state.value = state.value.copy(actionProvider = selection)
        }

        override suspend fun updateAvatarChoice(choice: AvatarChoice) = Unit

        override suspend fun updateRoutingMode(mode: RoutingMode) {
            state.value = state.value.copy(routingMode = mode)
        }

        override suspend fun setOnboardingStep(step: OnboardingStep) = Unit

        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit

        override suspend fun updateSafetyLimits(limits: SafetyLimits) = Unit

        override suspend fun updateThemeMode(mode: ThemeMode) = Unit

        override suspend fun updateAppTheme(theme: AppTheme) = Unit

        override suspend fun updateAutomaticMemory(enabled: Boolean) = Unit

        override suspend fun updateStorageLimits(limits: StorageLimits) = Unit
    }
}
