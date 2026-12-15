package com.quraeshi.sarathi.feature.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/** Reads the current permission state from Android. */
fun readPermissionSnapshot(context: Context): PermissionSnapshot {
    val microphone =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    val notifications =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    return PermissionSnapshot(
        items =
            listOf(
                PermissionItem(PermissionKind.MICROPHONE, microphone, canRequest = true),
                PermissionItem(PermissionKind.NOTIFICATIONS, notifications, canRequest = true),
                PermissionItem(
                    PermissionKind.ACCESSIBILITY,
                    isAccessibilityServiceEnabled(context),
                    canRequest = true,
                ),
                PermissionItem(PermissionKind.OVERLAY, Settings.canDrawOverlays(context), canRequest = true),
                // MediaProjection consent is requested per session and cannot be pre-granted.
                PermissionItem(PermissionKind.SCREEN_CAPTURE, granted = false, canRequest = false),
            ),
    )
}

/** Refreshes the snapshot whenever the screen resumes, for example after returning from settings. */
@Composable
fun rememberPermissionSnapshot(): PermissionSnapshot {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshToken by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    refreshToken++
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return remember(context, refreshToken) { readPermissionSnapshot(context) }
}

/** True when any accessibility service from this package is enabled. */
fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val enabledServices =
        Settings.Secure
            .getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ).orEmpty()
    return enabledServices
        .split(':')
        .any { component -> component.startsWith(context.packageName) }
}

/** Opens the system accessibility settings screen. */
fun Context.openAccessibilitySettings() {
    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
}

/** Opens the overlay permission screen for this package. */
fun Context.openOverlaySettings() {
    startActivity(
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName"),
        ),
    )
}

/** Opens this app's notification settings. */
fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
    )
}

/** Opens this app's system settings page. */
fun Context.openAppSettings() {
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName"),
        ),
    )
}
