package com.quraeshi.sarathi.feature.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme

/** Settings > Permissions, wired to Android's permission state. */
@Composable
fun PermissionsRoute(
    onBack: () -> Unit,
    viewModel: PermissionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val microphoneLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refresh()
        }
    val notificationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refresh()
        }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    PermissionsScreen(
        state = state,
        onBack = onBack,
        onScreenControl = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
        onMicrophone = {
            if (state.microphone) {
                openAppDetails(context)
            } else {
                microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onNotifications = {
            if (state.notifications || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                openAppDetails(context)
            } else {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onOverlay = {
            if (state.overlay) openAppDetails(context) else openOverlaySettings(context)
        },
    )
}

/**
 * Every permission Sarathi uses, its live status, and one tap that leads to the exact place where it
 * is granted or revoked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    state: PermissionsUiState,
    onBack: () -> Unit,
    onScreenControl: () -> Unit,
    onMicrophone: () -> Unit,
    onNotifications: () -> Unit,
    onOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.permissions_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.permissions_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            contentPadding =
                PaddingValues(
                    horizontal = SarathiDimens.SpacingLg,
                    vertical = SarathiDimens.SpacingMd,
                ),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingMd),
        ) {
            item {
                PermissionRow(
                    title = stringResource(R.string.permissions_screen_control_title),
                    description = stringResource(R.string.permissions_screen_control_body),
                    granted = state.screenControl,
                    actionLabel = stringResource(R.string.permissions_open_settings),
                    onAction = onScreenControl,
                )
            }
            item {
                PermissionRow(
                    title = stringResource(R.string.permissions_microphone_title),
                    description = stringResource(R.string.permissions_microphone_body),
                    granted = state.microphone,
                    actionLabel = toggleLabel(state.microphone),
                    onAction = onMicrophone,
                )
            }
            item {
                PermissionRow(
                    title = stringResource(R.string.permissions_notifications_title),
                    description = stringResource(R.string.permissions_notifications_body),
                    granted = state.notifications,
                    actionLabel = toggleLabel(state.notifications),
                    onAction = onNotifications,
                )
            }
            item {
                PermissionRow(
                    title = stringResource(R.string.permissions_overlay_title),
                    description = stringResource(R.string.permissions_overlay_body),
                    granted = state.overlay,
                    actionLabel = toggleLabel(state.overlay),
                    onAction = onOverlay,
                )
            }
            item {
                Text(
                    text = stringResource(R.string.permissions_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Turning a permission on uses the system prompt; an active permission opens the settings page. */
@Composable
private fun toggleLabel(granted: Boolean): String =
    stringResource(if (granted) R.string.permissions_open_settings else R.string.permissions_turn_on)

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(SarathiDimens.SpacingMd),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text =
                        stringResource(
                            if (granted) R.string.permissions_status_on else R.string.permissions_status_off,
                        ),
                    style = MaterialTheme.typography.labelLarge,
                    color =
                        if (granted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (granted) {
                OutlinedButton(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
                ) {
                    Text(actionLabel)
                }
            } else {
                Button(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun openAppDetails(context: Context) {
    val intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
    context.startActivity(intent)
}

private fun openOverlaySettings(context: Context) {
    val intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.fromParts("package", context.packageName, null),
        )
    context.startActivity(intent)
}

@Preview(showBackground = true)
@Composable
internal fun PermissionsScreenPreview() {
    SarathiTheme(dynamicColor = false) {
        PermissionsScreen(
            state =
                PermissionsUiState(
                    screenControl = true,
                    microphone = false,
                    notifications = true,
                    overlay = false,
                ),
            onBack = {},
            onScreenControl = {},
            onMicrophone = {},
            onNotifications = {},
            onOverlay = {},
        )
    }
}
