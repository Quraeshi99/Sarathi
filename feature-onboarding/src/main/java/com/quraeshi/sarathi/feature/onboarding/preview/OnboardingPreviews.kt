package com.quraeshi.sarathi.feature.onboarding.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone
import com.quraeshi.sarathi.core.model.settings.OnboardingStep
import com.quraeshi.sarathi.core.model.settings.ProviderSelection
import com.quraeshi.sarathi.feature.onboarding.OnboardingCallbacks
import com.quraeshi.sarathi.feature.onboarding.OnboardingScreen
import com.quraeshi.sarathi.feature.onboarding.OnboardingUiState
import com.quraeshi.sarathi.feature.onboarding.PermissionItem
import com.quraeshi.sarathi.feature.onboarding.PermissionKind
import com.quraeshi.sarathi.feature.onboarding.PermissionSnapshot
import com.quraeshi.sarathi.feature.onboarding.ProviderPreset

private object PreviewCallbacks : OnboardingCallbacks {
    override fun onAssistantNameChange(value: String) = Unit

    override fun onRoleSelected(role: AssistantRole) = Unit

    override fun onToneSelected(tone: AssistantTone) = Unit

    override fun onUserPreferredNameChange(value: String) = Unit

    override fun onCustomInstructionsChange(value: String) = Unit

    override fun onVoiceProviderSelected(preset: ProviderPreset) = Unit

    override fun onActionProviderSelected(preset: ProviderPreset) = Unit

    override fun onVoiceProviderCleared() = Unit

    override fun onActionProviderCleared() = Unit

    override fun onAvatarSelected(choice: AvatarChoice) = Unit

    override fun onPermissionAction(kind: PermissionKind) = Unit

    override fun onNext() = Unit

    override fun onBack() = Unit

    override fun onFinish() = Unit
}

private val PreviewPermissions =
    PermissionSnapshot(
        items =
            listOf(
                PermissionItem(PermissionKind.MICROPHONE, granted = true, canRequest = true),
                PermissionItem(PermissionKind.NOTIFICATIONS, granted = false, canRequest = true),
                PermissionItem(PermissionKind.ACCESSIBILITY, granted = false, canRequest = true),
                PermissionItem(PermissionKind.OVERLAY, granted = false, canRequest = true),
                PermissionItem(PermissionKind.SCREEN_CAPTURE, granted = false, canRequest = false),
            ),
    )

private val PreviewState =
    OnboardingUiState(
        loading = false,
        step = OnboardingStep.WELCOME,
        profile =
            AssistantProfile(
                assistantName = "Sarathi",
                role = AssistantRole.PERSONAL_ASSISTANT,
                tone = AssistantTone.FRIENDLY,
                userPreferredName = "Sameer",
            ),
        voiceProvider = ProviderSelection(providerId = "openai-realtime"),
        actionProvider = ProviderSelection(providerId = "gemini"),
        avatarChoice = AvatarChoice.ORB,
    )

private fun previewStateFor(step: OnboardingStep): OnboardingUiState = PreviewState.copy(step = step)

@Preview(showBackground = true, heightDp = 780)
@Composable
internal fun OnboardingWelcomePreview() {
    SarathiTheme(dynamicColor = false) {
        OnboardingScreen(
            state = previewStateFor(OnboardingStep.WELCOME),
            permissions = PreviewPermissions,
            callbacks = PreviewCallbacks,
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
internal fun OnboardingPersonalizePreview() {
    SarathiTheme(dynamicColor = false) {
        OnboardingScreen(
            state = previewStateFor(OnboardingStep.PERSONALIZE),
            permissions = PreviewPermissions,
            callbacks = PreviewCallbacks,
        )
    }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
internal fun OnboardingVoiceProviderPreview() {
    SarathiTheme(dynamicColor = false) {
        OnboardingScreen(
            state = previewStateFor(OnboardingStep.VOICE_PROVIDER),
            permissions = PreviewPermissions,
            callbacks = PreviewCallbacks,
        )
    }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
internal fun OnboardingActionProviderPreview() {
    SarathiTheme(dynamicColor = false) {
        OnboardingScreen(
            state = previewStateFor(OnboardingStep.ACTION_PROVIDER),
            permissions = PreviewPermissions,
            callbacks = PreviewCallbacks,
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
internal fun OnboardingPermissionsPreview() {
    SarathiTheme(dynamicColor = false) {
        OnboardingScreen(
            state = previewStateFor(OnboardingStep.PERMISSIONS),
            permissions = PreviewPermissions,
            callbacks = PreviewCallbacks,
        )
    }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
internal fun OnboardingAvatarPreview() {
    SarathiTheme(dynamicColor = false) {
        OnboardingScreen(
            state = previewStateFor(OnboardingStep.AVATAR),
            permissions = PreviewPermissions,
            callbacks = PreviewCallbacks,
        )
    }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
internal fun OnboardingReadyPreview() {
    SarathiTheme(dynamicColor = false) {
        OnboardingScreen(
            state = previewStateFor(OnboardingStep.READY),
            permissions = PreviewPermissions,
            callbacks = PreviewCallbacks,
        )
    }
}
