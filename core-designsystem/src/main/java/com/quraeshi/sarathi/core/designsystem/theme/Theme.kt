package com.quraeshi.sarathi.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.quraeshi.sarathi.core.model.settings.AppTheme
import com.quraeshi.sarathi.core.model.settings.ThemeMode

/**
 * Root theme driven by the user's appearance settings.
 *
 * The window follows the chosen mode and palette, so switching between light and dark or between
 * Material 3 palettes takes effect immediately without restarting the app.
 */
@Composable
fun SarathiAppTheme(
    themeMode: ThemeMode,
    appTheme: AppTheme,
    content: @Composable () -> Unit,
) {
    val dark = themeMode.resolveDark(isSystemInDarkTheme())
    SarathiMaterialTheme(colorScheme = resolveScheme(appTheme, dark), content = content)
}

/** Resolves the concrete light/dark choice for a mode, given the phone's own setting. */
fun ThemeMode.resolveDark(systemInDarkTheme: Boolean): Boolean =
    when (this) {
        ThemeMode.SYSTEM -> systemInDarkTheme
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

/**
 * Fixed theme used by previews and UI tests. Pass `dynamicColor = false` to preview the brand
 * palette instead of the wallpaper palette.
 */
@Composable
fun SarathiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val theme = if (dynamicColor) AppTheme.DYNAMIC else AppTheme.SARATHI
    SarathiMaterialTheme(colorScheme = resolveScheme(theme, darkTheme), content = content)
}

@Composable
private fun resolveScheme(
    appTheme: AppTheme,
    dark: Boolean,
): ColorScheme =
    when {
        appTheme.followsWallpaper && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        else -> paletteFor(appTheme, dark)
    }

@Composable
private fun SarathiMaterialTheme(
    colorScheme: ColorScheme,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SarathiTypography,
        shapes = SarathiShapes,
        content = content,
    )
}
