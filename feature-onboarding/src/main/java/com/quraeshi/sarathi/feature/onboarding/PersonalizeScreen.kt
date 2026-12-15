package com.quraeshi.sarathi.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import com.quraeshi.sarathi.core.model.profile.AssistantRole
import com.quraeshi.sarathi.core.model.profile.AssistantTone

/** Optional personalization step for the assistant and user identity. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalizeScreen(
    profile: AssistantProfile,
    callbacks: OnboardingCallbacks,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SarathiDimens.SpacingLg, vertical = SarathiDimens.SpacingLg),
        verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingMd),
    ) {
        Text(
            text = stringResource(R.string.onboarding_personalize_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.onboarding_personalize_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = profile.assistantName,
            onValueChange = callbacks::onAssistantNameChange,
            label = { Text(stringResource(R.string.onboarding_assistant_name)) },
            placeholder = { Text(stringResource(R.string.onboarding_assistant_name_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = stringResource(R.string.onboarding_role),
            style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
        ) {
            AssistantRole.entries.forEach { role ->
                FilterChip(
                    selected = profile.role == role,
                    onClick = { callbacks.onRoleSelected(role) },
                    label = { Text(role.label()) },
                    modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
                )
            }
        }

        Text(
            text = stringResource(R.string.onboarding_tone),
            style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
        ) {
            AssistantTone.entries.forEach { tone ->
                FilterChip(
                    selected = profile.tone == tone,
                    onClick = { callbacks.onToneSelected(tone) },
                    label = { Text(tone.label()) },
                    modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
                )
            }
        }

        OutlinedTextField(
            value = profile.userPreferredName,
            onValueChange = callbacks::onUserPreferredNameChange,
            label = { Text(stringResource(R.string.onboarding_user_name)) },
            placeholder = { Text(stringResource(R.string.onboarding_user_name_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = profile.customInstructions,
            onValueChange = callbacks::onCustomInstructionsChange,
            label = { Text(stringResource(R.string.onboarding_custom_instructions)) },
            placeholder = { Text(stringResource(R.string.onboarding_custom_instructions_hint)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
