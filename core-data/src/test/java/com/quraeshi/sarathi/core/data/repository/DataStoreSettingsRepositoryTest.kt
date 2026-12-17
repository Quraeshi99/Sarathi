package com.quraeshi.sarathi.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone
import com.quraeshi.sarathi.core.model.settings.AppTheme
import com.quraeshi.sarathi.core.model.settings.OnboardingStep
import com.quraeshi.sarathi.core.model.settings.ProviderSelection
import com.quraeshi.sarathi.core.model.settings.SafetyLimits
import com.quraeshi.sarathi.core.model.settings.ThemeMode
import com.quraeshi.sarathi.core.model.settings.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path

class DataStoreSettingsRepositoryTest {
    @TempDir
    lateinit var tempDir: Path

    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: DataStoreSettingsRepository

    @BeforeEach
    fun setUp() {
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore = createDataStore(tempDir.resolve("settings.preferences_pb").toFile())
        repository = DataStoreSettingsRepository(dataStore)
    }

    @AfterEach
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `defaults are returned for an empty store`() {
        val settings = readSettings()

        assertEquals(UserSettings(), settings)
    }

    @Test
    fun `automatic memory can be turned off and on again`() {
        runBlocking { repository.updateAutomaticMemory(false) }
        assertFalse(readSettings().automaticMemory)

        runBlocking { repository.updateAutomaticMemory(true) }
        assertTrue(readSettings().automaticMemory)
    }

    @Test
    fun `profile update trims fields and keeps the chosen role and tone`() {
        runBlocking {
            repository.updateAssistantProfile(
                AssistantProfile(
                    assistantName = "  Nova  ",
                    role = AssistantRole.COACH,
                    tone = AssistantTone.CALM,
                    customInstructions = "  keep answers short  ",
                    userPreferredName = "  Alex  ",
                    userCity = "  Pune  ",
                    userLanguages = "  Hindi, English  ",
                    userAbout = "  Works night shifts  ",
                ),
            )
        }

        val profile = readSettings().assistantProfile

        assertEquals("Nova", profile.assistantName)
        assertEquals(AssistantRole.COACH, profile.role)
        assertEquals(AssistantTone.CALM, profile.tone)
        assertEquals("keep answers short", profile.customInstructions)
        assertEquals("Alex", profile.userPreferredName)
        assertEquals("Pune", profile.userCity)
        assertEquals("Hindi, English", profile.userLanguages)
        assertEquals("Works night shifts", profile.userAbout)
    }

    @Test
    fun `blank assistant name falls back to the default`() {
        runBlocking {
            repository.updateAssistantProfile(AssistantProfile(assistantName = "   "))
        }

        assertEquals(
            AssistantProfile.DEFAULT_ASSISTANT_NAME,
            readSettings().assistantProfile.assistantName,
        )
    }

    @Test
    fun `provider selections and avatar choice persist`() {
        runBlocking {
            repository.updateVoiceProvider(ProviderSelection(providerId = "openai-realtime"))
            repository.updateActionProvider(
                ProviderSelection(providerId = "gemini", modelId = "gemini-2.5-pro"),
            )
            repository.updateAvatarChoice(AvatarChoice.CHARACTER)
        }

        val settings = readSettings()

        assertEquals("openai-realtime", settings.voiceProvider.providerId)
        assertEquals("gemini", settings.actionProvider.providerId)
        assertEquals("gemini-2.5-pro", settings.actionProvider.modelId)
        assertEquals(AvatarChoice.CHARACTER, settings.avatarChoice)
    }

    @Test
    fun `onboarding progress persists and completion is stored`() {
        runBlocking {
            repository.setOnboardingStep(OnboardingStep.AVATAR)
        }

        assertEquals(OnboardingStep.AVATAR, readSettings().onboardingStep)
        assertFalse(readSettings().onboardingCompleted)

        runBlocking {
            repository.setOnboardingCompleted(true)
        }

        assertTrue(readSettings().onboardingCompleted)
    }

    @Test
    fun `invalid enum values fall back to defaults`() {
        runBlocking {
            dataStore.edit { preferences ->
                preferences[stringPreferencesKey("avatar_choice")] = "HOLOGRAM"
                preferences[stringPreferencesKey("assistant_role")] = "WIZARD"
                preferences[stringPreferencesKey("onboarding_step")] = "UNKNOWN"
            }
        }

        val settings = readSettings()

        assertEquals(AvatarChoice.ORB, settings.avatarChoice)
        assertEquals(AssistantRole.PERSONAL_ASSISTANT, settings.assistantProfile.role)
        assertEquals(OnboardingStep.WELCOME, settings.onboardingStep)
    }

    @Test
    fun `appearance defaults to the system mode with wallpaper colours`() {
        val settings = readSettings()

        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(AppTheme.DYNAMIC, settings.appTheme)
    }

    @Test
    fun `theme mode and palette persist`() =
        runBlocking {
            repository.updateThemeMode(ThemeMode.DARK)
            repository.updateAppTheme(AppTheme.FOREST)

            val settings = withTimeout(READ_TIMEOUT_MS) { repository.settings.first() }

            assertEquals(ThemeMode.DARK, settings.themeMode)
            assertEquals(AppTheme.FOREST, settings.appTheme)
        }

    @Test
    fun `an unknown stored palette falls back to the wallpaper palette`() =
        runBlocking {
            dataStore.edit { preferences ->
                preferences[stringPreferencesKey("app_theme")] = "NOT_A_THEME"
                preferences[stringPreferencesKey("theme_mode")] = "NOT_A_MODE"
            }

            val settings = withTimeout(READ_TIMEOUT_MS) { repository.settings.first() }

            assertEquals(AppTheme.DYNAMIC, settings.appTheme)
            assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        }

    @Test
    fun `routing mode persists`() {
        runBlocking {
            repository.updateRoutingMode(RoutingMode.SINGLE_MODEL)
        }

        assertEquals(RoutingMode.SINGLE_MODEL, readSettings().routingMode)
    }

    @Test
    fun `safety limits are clamped to safe bounds`() {
        runBlocking {
            repository.updateSafetyLimits(
                SafetyLimits(maxStepsPerTask = 0, maxSessionMinutes = 5_000),
            )
        }

        val limits = readSettings().safetyLimits

        assertEquals(1, limits.maxStepsPerTask)
        assertEquals(120, limits.maxSessionMinutes)
    }

    @Test
    fun `corrupt datastore file recovers to defaults`() {
        val corruptFile = tempDir.resolve("corrupt.preferences_pb").toFile()
        corruptFile.parentFile?.mkdirs()
        corruptFile.writeBytes(byteArrayOf(0x00, 0x01, 0x02, 0x03, 0x04))

        val recoveredStore = createDataStore(corruptFile)
        val recoveredRepository = DataStoreSettingsRepository(recoveredStore)

        val settings =
            runBlocking {
                withTimeout(READ_TIMEOUT_MS) { recoveredRepository.settings.first() }
            }

        assertEquals(UserSettings(), settings)
    }

    private fun readSettings(): UserSettings =
        runBlocking {
            withTimeout(READ_TIMEOUT_MS) { repository.settings.first() }
        }

    private fun createDataStore(file: File): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = scope,
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { file },
        )

    private companion object {
        const val READ_TIMEOUT_MS = 5_000L
    }
}
