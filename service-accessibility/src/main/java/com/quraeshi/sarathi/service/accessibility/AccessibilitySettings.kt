package com.quraeshi.sarathi.service.accessibility

import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Helpers for the one permission Sarathi cannot request itself.
 *
 * Android only lets the user enable an accessibility service from system settings, so the app can
 * open the screen and explain what to look for, but never toggle it programmatically.
 */
object AccessibilitySettings {
    /** True when any accessibility service shipped by this package is enabled. */
    fun isEnabled(context: Context): Boolean {
        val enabled =
            Settings.Secure
                .getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                ).orEmpty()
        return enabled
            .split(':')
            .any { component -> component.startsWith(context.packageName) }
    }

    /** Opens the system accessibility settings screen so the user can enable the service. */
    fun open(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
