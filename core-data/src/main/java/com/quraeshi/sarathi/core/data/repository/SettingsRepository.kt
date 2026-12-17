package com.quraeshi.sarathi.core.data.repository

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Persistent user settings backed by local storage. */
interface SettingsRepository {
    /** Observable snapshot of every setting. */
    val settings: Flow<UserSettings>

    /** Convenience stream used to decide between onboarding and the main shell. */
    val onboardingCompleted: Flow<Boolean>
        get() = settings.map { it.onboardingCompleted }

    suspend fun updateAssistantProfile(profile: AssistantProfile)

    suspend fun updateVoiceProvider(selection: ProviderSelection)

    suspend fun updateActionProvider(selection: ProviderSelection)

    suspend fun updateAvatarChoice(choice: AvatarChoice)

    suspend fun updateRoutingMode(mode: RoutingMode)

    suspend fun setOnboardingStep(step: OnboardingStep)

    suspend fun setOnboardingCompleted(completed: Boolean)

    suspend fun updateSafetyLimits(limits: SafetyLimits)

    suspend fun updateThemeMode(mode: ThemeMode)

    suspend fun updateAppTheme(theme: AppTheme)

    /** Turns automatic memory extraction on or off; explicit "remember ..." always works. */
    suspend fun updateAutomaticMemory(enabled: Boolean)

    /** Saves storage ceilings and retention rules, clamped to safe ranges. */
    suspend fun updateStorageLimits(limits: StorageLimits)
}
