package com.quraeshi.sarathi.core.model.settings

import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.profile.AssistantProfile

/** Ordered steps of the first-run wizard. */
enum class OnboardingStep {
    WELCOME,
    PERSONALIZE,
    VOICE_PROVIDER,
    ACTION_PROVIDER,
    PERMISSIONS,
    AVATAR,
    READY,
}

/** Provider and model chosen for one capability. Empty until the user configures it. */
data class ProviderSelection(
    val providerId: String = "",
    val modelId: String = "",
) {
    val isConfigured: Boolean
        get() = providerId.isNotBlank()
}

/** Hard limits applied to every agent session. */
data class SafetyLimits(
    val maxStepsPerTask: Int = DEFAULT_MAX_STEPS,
    val maxSessionMinutes: Int = DEFAULT_MAX_SESSION_MINUTES,
) {
    companion object {
        const val DEFAULT_MAX_STEPS = 20
        const val DEFAULT_MAX_SESSION_MINUTES = 10
    }
}

/** User-configurable limits for local storage. */
data class StorageLimits(
    /** Hard ceiling for the local database file; oldest non-pinned data is pruned above it. */
    val maxDatabaseBytes: Long = DEFAULT_MAX_DATABASE_BYTES,
    /** Days to keep non-pinned memories; zero keeps them until the user deletes them. */
    val memoryRetentionDays: Int = DEFAULT_MEMORY_RETENTION_DAYS,
    /** Maximum scheduled run history rows kept across all tasks. */
    val scheduledHistoryLimit: Int = DEFAULT_SCHEDULED_HISTORY_LIMIT,
) {
    companion object {
        const val MEGABYTE = 1024L * 1024L
        const val DEFAULT_MAX_DATABASE_BYTES = 25L * MEGABYTE
        const val MIN_MAX_DATABASE_BYTES = 1L * MEGABYTE
        const val MAX_MAX_DATABASE_BYTES = 500L * MEGABYTE
        const val DEFAULT_MEMORY_RETENTION_DAYS = 0
        const val MAX_MEMORY_RETENTION_DAYS = 3650
        const val DEFAULT_SCHEDULED_HISTORY_LIMIT = 50
        const val MIN_SCHEDULED_HISTORY_LIMIT = 5
        const val MAX_SCHEDULED_HISTORY_LIMIT = 1_000

        /** Clamps any incoming values to safe ranges and zeroes the database floor at minimum. */
        fun sanitized(
            maxDatabaseBytes: Long,
            memoryRetentionDays: Int,
            scheduledHistoryLimit: Int,
        ): StorageLimits =
            StorageLimits(
                maxDatabaseBytes = maxDatabaseBytes.coerceIn(MIN_MAX_DATABASE_BYTES, MAX_MAX_DATABASE_BYTES),
                memoryRetentionDays = memoryRetentionDays.coerceIn(0, MAX_MEMORY_RETENTION_DAYS),
                scheduledHistoryLimit =
                    scheduledHistoryLimit.coerceIn(MIN_SCHEDULED_HISTORY_LIMIT, MAX_SCHEDULED_HISTORY_LIMIT),
            )
    }
}

/** All locally persisted user settings. */
data class UserSettings(
    val assistantProfile: AssistantProfile = AssistantProfile.Default,
    val voiceProvider: ProviderSelection = ProviderSelection(),
    val actionProvider: ProviderSelection = ProviderSelection(),
    val avatarChoice: AvatarChoice = AvatarChoice.ORB,
    val routingMode: RoutingMode = RoutingMode.DUAL_BRAIN,
    val onboardingStep: OnboardingStep = OnboardingStep.WELCOME,
    val onboardingCompleted: Boolean = false,
    val safetyLimits: SafetyLimits = SafetyLimits(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appTheme: AppTheme = AppTheme.DYNAMIC,
    val automaticMemory: Boolean = true,
    val storageLimits: StorageLimits = StorageLimits(),
)
