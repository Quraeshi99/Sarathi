package com.quraeshi.sarathi.feature.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.model.domain.AvatarChoice
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone

/** Stateful entry point for the onboarding wizard. */
@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permissions = rememberPermissionSnapshot()
    val context = LocalContext.current

    val microphoneLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val notificationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(state.completed) {
        if (state.completed) {
            onFinished()
        }
    }

    val callbacks =
        remember(viewModel, context, microphoneLauncher, notificationLauncher) {
            object : OnboardingCallbacks {
                override fun onAssistantNameChange(value: String) = viewModel.onAssistantNameChange(value)

                override fun onRoleSelected(role: AssistantRole) = viewModel.onRoleSelected(role)

                override fun onToneSelected(tone: AssistantTone) = viewModel.onToneSelected(tone)

                override fun onUserPreferredNameChange(value: String) = viewModel.onUserPreferredNameChange(value)

                override fun onCustomInstructionsChange(value: String) = viewModel.onCustomInstructionsChange(value)

                override fun onVoiceProviderSelected(preset: ProviderPreset) = viewModel.onVoiceProviderSelected(preset)

                override fun onActionProviderSelected(preset: ProviderPreset) =
                    viewModel.onActionProviderSelected(preset)

                override fun onVoiceProviderCleared() = viewModel.onVoiceProviderCleared()

                override fun onActionProviderCleared() = viewModel.onActionProviderCleared()

                override fun onAvatarSelected(choice: AvatarChoice) = viewModel.onAvatarSelected(choice)

                override fun onPermissionAction(kind: PermissionKind) {
                    when (kind) {
                        PermissionKind.MICROPHONE ->
                            microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO)

                        PermissionKind.NOTIFICATIONS ->
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                context.openNotificationSettings()
                            }

                        PermissionKind.ACCESSIBILITY -> context.openAccessibilitySettings()
                        PermissionKind.OVERLAY -> context.openOverlaySettings()
                        PermissionKind.SCREEN_CAPTURE -> Unit
                    }
                }

                override fun onNext() = viewModel.onNext()

                override fun onBack() = viewModel.onBack()

                override fun onFinish() = viewModel.onFinish()
            }
        }

    OnboardingScreen(
        state = state,
        permissions = permissions,
        callbacks = callbacks,
        modifier = modifier,
    )
}
