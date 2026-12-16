package com.quraeshi.sarathi.core.model.settings

/** How the app chooses between the light and the dark colour scheme. */
enum class ThemeMode {
    /** Follow the phone's day/night setting. */
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * The Material 3 colour themes Sarathi ships.
 *
 * Material 3 derives a full scheme from one seed colour, so a theme here is a seed pair rather
 * than a fixed list of colour roles. [DYNAMIC] follows the wallpaper palette on Android 12 and
 * newer and falls back to [SARATHI] before that.
 */
enum class AppTheme {
    /** Material You palette taken from the wallpaper. */
    DYNAMIC,

    /** The Sarathi brand indigo and amber palette. */
    SARATHI,
    VIOLET,
    OCEAN,
    FOREST,
    SUNSET,
    ROSE,
    ;

    /** True when the palette comes from the wallpaper instead of a seed colour. */
    val followsWallpaper: Boolean
        get() = this == DYNAMIC
}
