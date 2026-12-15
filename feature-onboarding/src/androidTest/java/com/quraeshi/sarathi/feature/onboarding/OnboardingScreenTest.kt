package com.quraeshi.sarathi.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone
import com.quraeshi.sarathi.core.model.settings.OnboardingStep
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class OnboardingScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val recorder = RecordingCallbacks()

    @Test
    fun welcomeScreenShowsTitleAndStartsOnboarding() {
        setScreen(OnboardingStep.WELCOME)

        composeRule.onNodeWithText(context.getString(R.string.onboarding_welcome_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.onboarding_get_started)).performClick()

        assertEquals(1, recorder.nextCount)
    }

    @Test
    fun permissionsStepRequestsMicrophone() {
        setScreen(
            OnboardingStep.PERMISSIONS,
            permissions =
                PermissionSnapshot(
                    items =
                        listOf(
                            PermissionItem(PermissionKind.MICROPHONE, granted = false, canRequest = true),
                        ),
                ),
        )

        composeRule
            .onNodeWithText(context.getString(R.string.onboarding_permission_microphone))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.onboarding_permission_allow)).performClick()

        assertEquals(PermissionKind.MICROPHONE, recorder.lastPermissionAction)
    }

    @Test
    fun avatarStepSelectsCharacter() {
        setScreen(OnboardingStep.AVATAR)

        composeRule.onNodeWithText(context.getString(R.string.onboarding_avatar_character)).performClick()

        assertEquals(AvatarChoice.CHARACTER, recorder.lastAvatarChoice)
    }

    private fun setScreen(
        step: OnboardingStep,
        permissions: PermissionSnapshot = PermissionSnapshot(),
    ) {
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                OnboardingScreen(
                    state = OnboardingUiState(loading = false, step = step),
                    permissions = permissions,
                    callbacks = recorder,
                )
            }
        }
    }

    private class RecordingCallbacks : OnboardingCallbacks {
        var nextCount = 0
        var lastPermissionAction: PermissionKind? = null
        var lastAvatarChoice: AvatarChoice? = null

        override fun onAssistantNameChange(value: String) = Unit

        override fun onRoleSelected(role: AssistantRole) = Unit

        override fun onToneSelected(tone: AssistantTone) = Unit

        override fun onUserPreferredNameChange(value: String) = Unit

        override fun onCustomInstructionsChange(value: String) = Unit

        override fun onVoiceProviderSelected(preset: ProviderPreset) = Unit

        override fun onActionProviderSelected(preset: ProviderPreset) = Unit

        override fun onVoiceProviderCleared() = Unit

        override fun onActionProviderCleared() = Unit

        override fun onAvatarSelected(choice: AvatarChoice) {
            lastAvatarChoice = choice
        }

        override fun onPermissionAction(kind: PermissionKind) {
            lastPermissionAction = kind
        }

        override fun onNext() {
            nextCount++
        }

        override fun onBack() = Unit

        override fun onFinish() = Unit
    }
}
