package com.quraeshi.sarathi.feature.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.model.settings.OnboardingStep

/** Top progress indicator for the wizard. */
@Composable
internal fun OnboardingProgress(
    step: OnboardingStep,
    modifier: Modifier = Modifier,
) {
    val total = OnboardingStep.entries.size
    val progress = (step.ordinal + 1).toFloat() / total

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = SarathiDimens.SpacingLg, vertical = SarathiDimens.SpacingSm),
    ) {
        Text(
            text = stringResource(R.string.onboarding_step_indicator, step.ordinal + 1, total),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinearProgressIndicator(
            progress = { progress },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = SarathiDimens.SpacingSm)
                    .height(4.dp)
                    .clip(CircleShape),
        )
    }
}

/** Bottom navigation row with back and continue or finish actions. */
@Composable
internal fun OnboardingBottomBar(
    step: OnboardingStep,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, tonalElevation = 2.dp) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = SarathiDimens.SpacingLg, vertical = SarathiDimens.SpacingMd),
        ) {
            if (step != OnboardingStep.WELCOME) {
                OutlinedButton(
                    onClick = onBack,
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = SarathiDimens.TouchTargetMin),
                ) {
                    Text(stringResource(R.string.onboarding_back))
                }
                Spacer(Modifier.width(SarathiDimens.SpacingMd))
            }

            Button(
                onClick = if (step == OnboardingStep.READY) onFinish else onNext,
                modifier =
                    Modifier
                        .weight(if (step == OnboardingStep.WELCOME) 1f else 1f)
                        .heightIn(min = SarathiDimens.TouchTargetMin),
            ) {
                Text(
                    text =
                        stringResource(
                            when (step) {
                                OnboardingStep.WELCOME -> R.string.onboarding_get_started
                                OnboardingStep.READY -> R.string.onboarding_finish
                                else -> R.string.onboarding_continue
                            },
                        ),
                )
            }
        }
    }
}

/** Root wizard scaffold with progress, content, and navigation. */
@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    permissions: PermissionSnapshot,
    callbacks: OnboardingCallbacks,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            if (!state.loading) {
                OnboardingProgress(step = state.step)
            }
        },
        bottomBar = {
            if (!state.loading) {
                OnboardingBottomBar(
                    step = state.step,
                    onBack = callbacks::onBack,
                    onNext = callbacks::onNext,
                    onFinish = callbacks::onFinish,
                )
            }
        },
    ) { innerPadding ->
        val contentModifier =
            Modifier
                .fillMaxWidth()
                .padding(innerPadding)

        if (state.loading) {
            LoadingContent(modifier = contentModifier)
        } else {
            when (state.step) {
                OnboardingStep.WELCOME -> WelcomeScreen(modifier = contentModifier)
                OnboardingStep.PERSONALIZE ->
                    PersonalizeScreen(
                        profile = state.profile,
                        callbacks = callbacks,
                        modifier = contentModifier,
                    )

                OnboardingStep.VOICE_PROVIDER ->
                    ProviderSelectionScreen(
                        titleRes = R.string.onboarding_voice_provider_title,
                        subtitleRes = R.string.onboarding_voice_provider_subtitle,
                        presets = VoiceProviderPresets,
                        selectedProviderId = state.voiceProvider.providerId,
                        onProviderSelected = callbacks::onVoiceProviderSelected,
                        onConfigureLater = {
                            callbacks.onVoiceProviderCleared()
                            callbacks.onNext()
                        },
                        modifier = contentModifier,
                    )

                OnboardingStep.ACTION_PROVIDER ->
                    ProviderSelectionScreen(
                        titleRes = R.string.onboarding_action_provider_title,
                        subtitleRes = R.string.onboarding_action_provider_subtitle,
                        presets = ActionProviderPresets,
                        selectedProviderId = state.actionProvider.providerId,
                        onProviderSelected = callbacks::onActionProviderSelected,
                        onConfigureLater = {
                            callbacks.onActionProviderCleared()
                            callbacks.onNext()
                        },
                        modifier = contentModifier,
                    )

                OnboardingStep.PERMISSIONS ->
                    PermissionsScreen(
                        permissions = permissions,
                        onPermissionAction = callbacks::onPermissionAction,
                        modifier = contentModifier,
                    )

                OnboardingStep.AVATAR ->
                    AvatarScreen(
                        selected = state.avatarChoice,
                        onAvatarSelected = callbacks::onAvatarSelected,
                        modifier = contentModifier,
                    )

                OnboardingStep.READY -> ReadyScreen(modifier = contentModifier)
            }
        }
    }
}

@Composable
private fun LoadingContent(modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier,
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        androidx.compose.material3.CircularProgressIndicator()
    }
}
