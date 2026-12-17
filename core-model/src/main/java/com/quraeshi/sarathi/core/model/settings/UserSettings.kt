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
)
