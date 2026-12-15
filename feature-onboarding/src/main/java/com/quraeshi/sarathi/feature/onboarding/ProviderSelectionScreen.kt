package com.quraeshi.sarathi.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens

/** Shared provider selection step used for voice and action providers. */
@Composable
fun ProviderSelectionScreen(
    titleRes: Int,
    subtitleRes: Int,
    presets: List<ProviderPreset>,
    selectedProviderId: String,
    onProviderSelected: (ProviderPreset) -> Unit,
    onConfigureLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SarathiDimens.SpacingLg, vertical = SarathiDimens.SpacingLg),
        verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
    ) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(subtitleRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        presets.forEach { preset ->
            ProviderCard(
                preset = preset,
                selected = preset.id == selectedProviderId,
                onClick = { onProviderSelected(preset) },
            )
        }

        Text(
            text = stringResource(R.string.onboarding_provider_keys_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = SarathiDimens.SpacingSm),
        )
        TextButton(
            onClick = onConfigureLater,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.onboarding_configure_later))
        }
    }
}

@Composable
private fun ProviderCard(
    preset: ProviderPreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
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
        Row(
            modifier = Modifier.padding(SarathiDimens.SpacingMd),
            horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = null)
            Column {
                Text(
                    text = stringResource(preset.nameRes),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(preset.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
