package com.quraeshi.sarathi.feature.onboarding

import androidx.annotation.StringRes
import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone
import com.quraeshi.sarathi.core.model.settings.OnboardingStep
import com.quraeshi.sarathi.core.model.settings.ProviderSelection

/** State rendered by the first-run wizard. */
data class OnboardingUiState(
    val loading: Boolean = true,
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val profile: AssistantProfile = AssistantProfile.Default,
    val voiceProvider: ProviderSelection = ProviderSelection(),
    val actionProvider: ProviderSelection = ProviderSelection(),
    val avatarChoice: AvatarChoice = AvatarChoice.ORB,
    val completed: Boolean = false,
)

/** Permission rows shown on the permissions step. */
enum class PermissionKind {
    MICROPHONE,
    NOTIFICATIONS,
    ACCESSIBILITY,
    OVERLAY,
    SCREEN_CAPTURE,
}

/** Live permission status for one capability. */
data class PermissionItem(
    val kind: PermissionKind,
    val granted: Boolean,
    val canRequest: Boolean,
)

/** Snapshot of all permissions shown by the wizard. */
data class PermissionSnapshot(
    val items: List<PermissionItem> = emptyList(),
) {
    fun isGranted(kind: PermissionKind): Boolean = items.firstOrNull { it.kind == kind }?.granted == true
}

/** Provider preset offered during onboarding. Keys are configured later in Settings. */
data class ProviderPreset(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
)

/** Callbacks raised by the stateless onboarding UI. */
interface OnboardingCallbacks {
    fun onAssistantNameChange(value: String)

    fun onRoleSelected(role: AssistantRole)

    fun onToneSelected(tone: AssistantTone)

    fun onUserPreferredNameChange(value: String)

    fun onCustomInstructionsChange(value: String)

    fun onVoiceProviderSelected(preset: ProviderPreset)

    fun onActionProviderSelected(preset: ProviderPreset)

    fun onVoiceProviderCleared()

    fun onActionProviderCleared()

    fun onAvatarSelected(choice: AvatarChoice)

    fun onPermissionAction(kind: PermissionKind)

    fun onNext()

    fun onBack()

    fun onFinish()
}
