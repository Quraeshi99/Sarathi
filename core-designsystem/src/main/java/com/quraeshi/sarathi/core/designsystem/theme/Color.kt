package com.quraeshi.sarathi.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val IndigoPrimary = Color(0xFF3D5AFE)
val AmberSecondary = Color(0xFFFFB300)
val ErrorRed = Color(0xFFD32F2F)
val SuccessGreen = Color(0xFF2E7D32)

/**
 * The brand light scheme.
 *
 * Every Material 3 role is set on purpose. Any role left out would fall back to the Material
 * baseline palette, so cards, sheets, navigation bars and text fields would keep their default
 * purple tint no matter which theme the user picked.
 */
internal val LightColors =
    lightColorScheme(
        primary = IndigoPrimary,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDDE1FF),
        onPrimaryContainer = Color(0xFF00105C),
        inversePrimary = Color(0xFFB8C3FF),
        secondary = AmberSecondary,
        onSecondary = Color(0xFF3E2E00),
        secondaryContainer = Color(0xFFFFDF9E),
        onSecondaryContainer = Color(0xFF2A1C00),
        tertiary = Color(0xFF00696E),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFF9CF1F6),
        onTertiaryContainer = Color(0xFF002022),
        background = Color(0xFFFBF8FF),
        onBackground = Color(0xFF1B1B21),
        surface = Color(0xFFFBF8FF),
        onSurface = Color(0xFF1B1B21),
        surfaceVariant = Color(0xFFE3E1EC),
        onSurfaceVariant = Color(0xFF46464F),
        surfaceTint = IndigoPrimary,
        inverseSurface = Color(0xFF303036),
        inverseOnSurface = Color(0xFFF2F0F7),
        error = ErrorRed,
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF777680),
        outlineVariant = Color(0xFFC7C5D0),
        scrim = Color.Black,
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFDBD9E0),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF5F2FA),
        surfaceContainer = Color(0xFFEFEDF4),
        surfaceContainerHigh = Color(0xFFEAE7EF),
        surfaceContainerHighest = Color(0xFFE4E1E9),
    )

/** The brand dark scheme, with the same complete set of roles as [LightColors]. */
internal val DarkColors =
    darkColorScheme(
        primary = Color(0xFFB8C3FF),
        onPrimary = Color(0xFF00218A),
        primaryContainer = Color(0xFF1F3EC8),
        onPrimaryContainer = Color(0xFFDDE1FF),
        inversePrimary = IndigoPrimary,
        secondary = Color(0xFFFFC94D),
        onSecondary = Color(0xFF3E2E00),
        secondaryContainer = Color(0xFF5A4300),
        onSecondaryContainer = Color(0xFFFFDF9E),
        tertiary = Color(0xFF80D4DA),
        onTertiary = Color(0xFF00363A),
        tertiaryContainer = Color(0xFF004F53),
        onTertiaryContainer = Color(0xFF9CF1F6),
        background = Color(0xFF131318),
        onBackground = Color(0xFFE4E1E9),
        surface = Color(0xFF131318),
        onSurface = Color(0xFFE4E1E9),
        surfaceVariant = Color(0xFF46464F),
        onSurfaceVariant = Color(0xFFC7C5D0),
        surfaceTint = Color(0xFFB8C3FF),
        inverseSurface = Color(0xFFE4E1E9),
        inverseOnSurface = Color(0xFF303036),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF91909A),
        outlineVariant = Color(0xFF46464F),
        scrim = Color.Black,
        surfaceBright = Color(0xFF3D3A44),
        surfaceDim = Color(0xFF131318),
        surfaceContainerLowest = Color(0xFF0E0E13),
        surfaceContainerLow = Color(0xFF1B1B21),
        surfaceContainer = Color(0xFF1F1F25),
        surfaceContainerHigh = Color(0xFF2A292F),
        surfaceContainerHighest = Color(0xFF35343A),
    )
