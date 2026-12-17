package com.quraeshi.sarathi.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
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
import com.quraeshi.sarathi.core.model.settings.StorageLimits
import com.quraeshi.sarathi.core.model.settings.ThemeMode
import com.quraeshi.sarathi.core.model.settings.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** [SettingsRepository] implementation backed by Preferences DataStore. */
@Singleton
class DataStoreSettingsRepository
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : SettingsRepository {
        override val settings: Flow<UserSettings> =
            dataStore.data
                .catch { throwable ->
                    if (throwable is IOException) {
                        emit(emptyPreferences())
                    } else {
                        throw throwable
                    }
                }.map { preferences -> preferences.toUserSettings() }

        override suspend fun updateAssistantProfile(profile: AssistantProfile) {
            dataStore.edit { preferences ->
                preferences[Keys.ASSISTANT_NAME] = profile.resolvedAssistantName
                preferences[Keys.ASSISTANT_ROLE] = profile.role.name
                preferences[Keys.ASSISTANT_TONE] = profile.tone.name
                preferences[Keys.CUSTOM_INSTRUCTIONS] = profile.customInstructions.trim()
                preferences[Keys.USER_PREFERRED_NAME] = profile.userPreferredName.trim()
                preferences[Keys.USER_CITY] =
                    profile.userCity.trim().take(AssistantProfile.MAX_USER_CITY_CHARS)
                preferences[Keys.USER_LANGUAGES] =
                    profile.userLanguages.trim().take(AssistantProfile.MAX_USER_LANGUAGES_CHARS)
                preferences[Keys.USER_ABOUT] =
                    profile.userAbout.trim().take(AssistantProfile.MAX_USER_ABOUT_CHARS)
            }
        }

        override suspend fun updateVoiceProvider(selection: ProviderSelection) {
            dataStore.edit { preferences ->
                preferences[Keys.VOICE_PROVIDER_ID] = selection.providerId.trim()
                preferences[Keys.VOICE_MODEL_ID] = selection.modelId.trim()
            }
        }

        override suspend fun updateActionProvider(selection: ProviderSelection) {
            dataStore.edit { preferences ->
                preferences[Keys.ACTION_PROVIDER_ID] = selection.providerId.trim()
                preferences[Keys.ACTION_MODEL_ID] = selection.modelId.trim()
            }
        }

        override suspend fun updateAvatarChoice(choice: AvatarChoice) {
            dataStore.edit { preferences -> preferences[Keys.AVATAR_CHOICE] = choice.name }
        }

        override suspend fun updateRoutingMode(mode: RoutingMode) {
            dataStore.edit { preferences -> preferences[Keys.ROUTING_MODE] = mode.name }
        }

        override suspend fun setOnboardingStep(step: OnboardingStep) {
            dataStore.edit { preferences -> preferences[Keys.ONBOARDING_STEP] = step.name }
        }

        override suspend fun setOnboardingCompleted(completed: Boolean) {
            dataStore.edit { preferences ->
                preferences[Keys.ONBOARDING_COMPLETED] = completed
                if (completed) {
                    preferences[Keys.ONBOARDING_STEP] = OnboardingStep.READY.name
                }
            }
        }

        override suspend fun updateThemeMode(mode: ThemeMode) {
            dataStore.edit { preferences -> preferences[Keys.THEME_MODE] = mode.name }
        }

        override suspend fun updateAppTheme(theme: AppTheme) {
            dataStore.edit { preferences -> preferences[Keys.APP_THEME] = theme.name }
        }

        override suspend fun updateAutomaticMemory(enabled: Boolean) {
            dataStore.edit { preferences -> preferences[Keys.AUTOMATIC_MEMORY] = enabled }
        }

        override suspend fun updateStorageLimits(limits: StorageLimits) {
            val safe =
                StorageLimits.sanitized(
                    maxDatabaseBytes = limits.maxDatabaseBytes,
                    memoryRetentionDays = limits.memoryRetentionDays,
                    scheduledHistoryLimit = limits.scheduledHistoryLimit,
                )
            dataStore.edit { preferences ->
                preferences[Keys.MAX_DATABASE_BYTES] = safe.maxDatabaseBytes
                preferences[Keys.MEMORY_RETENTION_DAYS] = safe.memoryRetentionDays
                preferences[Keys.SCHEDULED_HISTORY_LIMIT] = safe.scheduledHistoryLimit
            }
        }

        override suspend fun updateSafetyLimits(limits: SafetyLimits) {
            dataStore.edit { preferences ->
                preferences[Keys.MAX_STEPS] = limits.maxStepsPerTask.coerceIn(1, MAX_ALLOWED_STEPS)
                preferences[Keys.MAX_SESSION_MINUTES] =
                    limits.maxSessionMinutes.coerceIn(1, MAX_ALLOWED_SESSION_MINUTES)
            }
        }

        @Suppress("LongMethod")
        private fun Preferences.toUserSettings(): UserSettings {
            val limits =
                SafetyLimits(
                    maxStepsPerTask =
                        (this[Keys.MAX_STEPS] ?: SafetyLimits.DEFAULT_MAX_STEPS)
                            .coerceIn(1, MAX_ALLOWED_STEPS),
                    maxSessionMinutes =
                        (this[Keys.MAX_SESSION_MINUTES] ?: SafetyLimits.DEFAULT_MAX_SESSION_MINUTES)
                            .coerceIn(1, MAX_ALLOWED_SESSION_MINUTES),
                )
            return UserSettings(
                assistantProfile = toAssistantProfile(),
                voiceProvider =
                    ProviderSelection(
                        providerId = this[Keys.VOICE_PROVIDER_ID].orEmpty(),
                        modelId = this[Keys.VOICE_MODEL_ID].orEmpty(),
                    ),
                actionProvider =
                    ProviderSelection(
                        providerId = this[Keys.ACTION_PROVIDER_ID].orEmpty(),
                        modelId = this[Keys.ACTION_MODEL_ID].orEmpty(),
                    ),
                avatarChoice =
                    enumOrDefault(
                        value = this[Keys.AVATAR_CHOICE],
                        default = AvatarChoice.ORB,
                    ),
                routingMode =
                    enumOrDefault(
                        value = this[Keys.ROUTING_MODE],
                        default = RoutingMode.DUAL_BRAIN,
                    ),
                onboardingStep =
                    enumOrDefault(
                        value = this[Keys.ONBOARDING_STEP],
                        default = OnboardingStep.WELCOME,
                    ),
                onboardingCompleted = this[Keys.ONBOARDING_COMPLETED] ?: false,
                themeMode =
                    enumOrDefault(
                        value = this[Keys.THEME_MODE],
                        default = ThemeMode.SYSTEM,
                    ),
                appTheme =
                    enumOrDefault(
                        value = this[Keys.APP_THEME],
                        default = AppTheme.DYNAMIC,
                    ),
                safetyLimits = limits,
                automaticMemory = this[Keys.AUTOMATIC_MEMORY] ?: true,
                storageLimits =
                    StorageLimits.sanitized(
                        maxDatabaseBytes =
                            this[Keys.MAX_DATABASE_BYTES] ?: StorageLimits.DEFAULT_MAX_DATABASE_BYTES,
                        memoryRetentionDays =
                            this[Keys.MEMORY_RETENTION_DAYS] ?: StorageLimits.DEFAULT_MEMORY_RETENTION_DAYS,
                        scheduledHistoryLimit =
                            this[Keys.SCHEDULED_HISTORY_LIMIT] ?: StorageLimits.DEFAULT_SCHEDULED_HISTORY_LIMIT,
                    ),
            )
        }

        private fun Preferences.toAssistantProfile(): AssistantProfile =
            AssistantProfile(
                assistantName =
                    this[Keys.ASSISTANT_NAME]?.takeIf { name -> name.isNotBlank() }
                        ?: AssistantProfile.DEFAULT_ASSISTANT_NAME,
                role =
                    enumOrDefault(
                        value = this[Keys.ASSISTANT_ROLE],
                        default = AssistantRole.PERSONAL_ASSISTANT,
                    ),
                tone =
                    enumOrDefault(
                        value = this[Keys.ASSISTANT_TONE],
                        default = AssistantTone.FRIENDLY,
                    ),
                customInstructions = this[Keys.CUSTOM_INSTRUCTIONS].orEmpty(),
                userPreferredName = this[Keys.USER_PREFERRED_NAME].orEmpty(),
                userCity = this[Keys.USER_CITY].orEmpty(),
                userLanguages = this[Keys.USER_LANGUAGES].orEmpty(),
                userAbout = this[Keys.USER_ABOUT].orEmpty(),
            )

        private inline fun <reified T : Enum<T>> enumOrDefault(
            value: String?,
            default: T,
        ): T = enumValues<T>().firstOrNull { it.name == value } ?: default

        private object Keys {
            val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
            val ASSISTANT_ROLE = stringPreferencesKey("assistant_role")
            val ASSISTANT_TONE = stringPreferencesKey("assistant_tone")
            val CUSTOM_INSTRUCTIONS = stringPreferencesKey("custom_instructions")
            val USER_PREFERRED_NAME = stringPreferencesKey("user_preferred_name")
            val USER_CITY = stringPreferencesKey("user_city")
            val USER_LANGUAGES = stringPreferencesKey("user_languages")
            val USER_ABOUT = stringPreferencesKey("user_about")
            val VOICE_PROVIDER_ID = stringPreferencesKey("voice_provider_id")
            val VOICE_MODEL_ID = stringPreferencesKey("voice_model_id")
            val ACTION_PROVIDER_ID = stringPreferencesKey("action_provider_id")
            val ACTION_MODEL_ID = stringPreferencesKey("action_model_id")
            val AVATAR_CHOICE = stringPreferencesKey("avatar_choice")
            val ROUTING_MODE = stringPreferencesKey("routing_mode")
            val ONBOARDING_STEP = stringPreferencesKey("onboarding_step")
            val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
            val THEME_MODE = stringPreferencesKey("theme_mode")
            val APP_THEME = stringPreferencesKey("app_theme")
            val MAX_STEPS = intPreferencesKey("max_steps")
            val MAX_SESSION_MINUTES = intPreferencesKey("max_session_minutes")
            val AUTOMATIC_MEMORY = booleanPreferencesKey("automatic_memory")
            val MAX_DATABASE_BYTES = longPreferencesKey("max_database_bytes")
            val MEMORY_RETENTION_DAYS = intPreferencesKey("memory_retention_days")
            val SCHEDULED_HISTORY_LIMIT = intPreferencesKey("scheduled_history_limit")
        }

        private companion object {
            const val MAX_ALLOWED_STEPS = 100
            const val MAX_ALLOWED_SESSION_MINUTES = 120
        }
    }
