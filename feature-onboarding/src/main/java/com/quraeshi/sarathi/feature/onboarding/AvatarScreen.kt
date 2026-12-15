package com.quraeshi.sarathi.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quraeshi.sarathi.core.designsystem.component.CharacterArt
import com.quraeshi.sarathi.core.designsystem.component.OrbArt
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.model.domain.AvatarChoice

/** Avatar picker with the lightweight orb as default. */
@Composable
fun AvatarScreen(
    selected: AvatarChoice,
    onAvatarSelected: (AvatarChoice) -> Unit,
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
            text = stringResource(R.string.onboarding_avatar_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.onboarding_avatar_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingMd)) {
            AvatarCard(
                title = stringResource(R.string.onboarding_avatar_orb),
                description = stringResource(R.string.onboarding_avatar_orb_description),
                selected = selected == AvatarChoice.ORB,
                onClick = { onAvatarSelected(AvatarChoice.ORB) },
                modifier = Modifier.weight(1f),
            ) {
                OrbArt(size = SarathiDimens.AvatarInline)
            }
            AvatarCard(
                title = stringResource(R.string.onboarding_avatar_character),
                description = stringResource(R.string.onboarding_avatar_character_description),
                selected = selected == AvatarChoice.CHARACTER,
                onClick = { onAvatarSelected(AvatarChoice.CHARACTER) },
                modifier = Modifier.weight(1f),
            ) {
                CharacterArt(size = SarathiDimens.AvatarInline)
            }
        }
    }
}

@Composable
private fun AvatarCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    art: @Composable () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        border =
            if (selected) {
                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            } else {
                null
            },
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
            ),
    ) {
        Column(
            modifier = Modifier.padding(SarathiDimens.SpacingMd),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
        ) {
            art()
            RadioButton(selected = selected, onClick = null)
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (selected) {
                Text(
                    text = stringResource(R.string.onboarding_avatar_selected),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
