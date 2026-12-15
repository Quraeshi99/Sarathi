package com.quraeshi.sarathi.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val IndigoPrimary = Color(0xFF3D5AFE)
val AmberSecondary = Color(0xFFFFB300)
val ErrorRed = Color(0xFFD32F2F)
val SuccessGreen = Color(0xFF2E7D32)

internal val LightColors =
    lightColorScheme(
        primary = IndigoPrimary,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDDE1FF),
        onPrimaryContainer = Color(0xFF00105C),
        secondary = AmberSecondary,
        onSecondary = Color(0xFF3E2E00),
        secondaryContainer = Color(0xFFFFDF9E),
        onSecondaryContainer = Color(0xFF2A1C00),
        error = ErrorRed,
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFFBF8FF),
        onBackground = Color(0xFF1B1B21),
        surface = Color(0xFFFBF8FF),
        onSurface = Color(0xFF1B1B21),
        surfaceVariant = Color(0xFFE3E1EC),
        onSurfaceVariant = Color(0xFF46464F),
        outline = Color(0xFF777680),
    )

internal val DarkColors =
    darkColorScheme(
        primary = Color(0xFFB8C3FF),
        onPrimary = Color(0xFF00218A),
        primaryContainer = Color(0xFF1F3EC8),
        onPrimaryContainer = Color(0xFFDDE1FF),
        secondary = Color(0xFFFFC94D),
        onSecondary = Color(0xFF3E2E00),
        secondaryContainer = Color(0xFF5A4300),
        onSecondaryContainer = Color(0xFFFFDF9E),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF131318),
        onBackground = Color(0xFFE4E1E9),
        surface = Color(0xFF131318),
        onSurface = Color(0xFFE4E1E9),
        surfaceVariant = Color(0xFF46464F),
        onSurfaceVariant = Color(0xFFC7C5D0),
        outline = Color(0xFF91909A),
    )
