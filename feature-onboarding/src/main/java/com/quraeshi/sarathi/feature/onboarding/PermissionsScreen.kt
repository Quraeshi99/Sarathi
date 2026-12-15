package com.quraeshi.sarathi.feature.onboarding

import androidx.annotation.StringRes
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens

/** Live permission checklist with a deep link or system dialog per capability. */
@Composable
fun PermissionsScreen(
    permissions: PermissionSnapshot,
    onPermissionAction: (PermissionKind) -> Unit,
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
            text = stringResource(R.string.onboarding_permissions_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.onboarding_permissions_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        permissions.items.forEach { item ->
            PermissionRow(item = item, onAction = onPermissionAction)
        }
    }
}

@Composable
private fun PermissionRow(
    item: PermissionItem,
    onAction: (PermissionKind) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(SarathiDimens.SpacingMd)) {
            Text(
                text = stringResource(item.kind.titleRes()),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(item.kind.descriptionRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        stringResource(
                            when {
                                item.kind == PermissionKind.SCREEN_CAPTURE ->
                                    R.string.onboarding_permission_session_start
                                item.granted -> R.string.onboarding_permission_granted
                                else -> R.string.onboarding_permission_not_granted
                            },
                        ),
                    style = MaterialTheme.typography.labelLarge,
                    color =
                        if (item.granted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                )
                if (!item.granted && item.canRequest) {
                    TextButton(onClick = { onAction(item.kind) }) {
                        Text(
                            stringResource(
                                when (item.kind) {
                                    PermissionKind.MICROPHONE, PermissionKind.NOTIFICATIONS ->
                                        R.string.onboarding_permission_allow
                                    else -> R.string.onboarding_permission_open_settings
                                },
                            ),
                        )
                    }
                }
            }
        }
    }
}

@StringRes
private fun PermissionKind.titleRes(): Int =
    when (this) {
        PermissionKind.MICROPHONE -> R.string.onboarding_permission_microphone
        PermissionKind.NOTIFICATIONS -> R.string.onboarding_permission_notifications
        PermissionKind.ACCESSIBILITY -> R.string.onboarding_permission_accessibility
        PermissionKind.OVERLAY -> R.string.onboarding_permission_overlay
        PermissionKind.SCREEN_CAPTURE -> R.string.onboarding_permission_screen_capture
    }

@StringRes
private fun PermissionKind.descriptionRes(): Int =
    when (this) {
        PermissionKind.MICROPHONE -> R.string.onboarding_permission_microphone_description
        PermissionKind.NOTIFICATIONS -> R.string.onboarding_permission_notifications_description
        PermissionKind.ACCESSIBILITY -> R.string.onboarding_permission_accessibility_description
        PermissionKind.OVERLAY -> R.string.onboarding_permission_overlay_description
        PermissionKind.SCREEN_CAPTURE -> R.string.onboarding_permission_screen_capture_description
    }
