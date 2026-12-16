package com.quraeshi.sarathi.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.quraeshi.sarathi.core.model.settings.AppTheme
import kotlin.math.abs

private val VioletPrimary = Color(0xFF7C4DFF)
private val VioletSecondary = Color(0xFFFF80AB)
private val OceanPrimary = Color(0xFF0288D1)
private val OceanSecondary = Color(0xFF26C6DA)
private val ForestPrimary = Color(0xFF2E7D32)
private val ForestSecondary = Color(0xFF9CCC65)
private val SunsetPrimary = Color(0xFFF4511E)
private val SunsetSecondary = Color(0xFFFFB74D)
private val RosePrimary = Color(0xFFD81B60)
private val RoseSecondary = Color(0xFFFF8A65)

/** Material tonal steps that place each role on the light or dark tonal ladder. */
private const val PRIMARY_TONE_LIGHT = 0.40f
private const val PRIMARY_TONE_DARK = 0.80f
private const val CONTAINER_TONE_LIGHT = 0.90f
private const val CONTAINER_TONE_DARK = 0.30f
private const val ON_CONTAINER_TONE_LIGHT = 0.16f
private const val ON_CONTAINER_TONE_DARK = 0.92f
private const val SURFACE_TONE_LIGHT = 0.985f
private const val SURFACE_TONE_DARK = 0.07f
private const val ON_SURFACE_TONE_LIGHT = 0.12f
private const val ON_SURFACE_TONE_DARK = 0.93f
private const val SURFACE_VARIANT_TONE_LIGHT = 0.90f
private const val SURFACE_VARIANT_TONE_DARK = 0.24f
private const val ON_SURFACE_VARIANT_TONE_LIGHT = 0.32f
private const val ON_SURFACE_VARIANT_TONE_DARK = 0.82f
private const val OUTLINE_TONE_LIGHT = 0.52f
private const val OUTLINE_TONE_DARK = 0.62f
private const val OUTLINE_VARIANT_TONE_LIGHT = 0.78f
private const val OUTLINE_VARIANT_TONE_DARK = 0.34f
private const val INVERSE_SURFACE_TONE_LIGHT = 0.20f
private const val INVERSE_SURFACE_TONE_DARK = 0.93f
private const val INVERSE_ON_SURFACE_TONE_LIGHT = 0.95f
private const val INVERSE_ON_SURFACE_TONE_DARK = 0.10f

/** Surface containers step from the brightest to the most elevated tone. */
private val LIGHT_CONTAINER_TONES = listOf(0.995f, 0.97f, 0.955f, 0.93f, 0.90f)
private val DARK_CONTAINER_TONES = listOf(0.04f, 0.10f, 0.14f, 0.19f, 0.24f)

/** Keeps generated surfaces close to neutral instead of a fully saturated seed colour. */
private const val SURFACE_SATURATION = 0.05f
private const val SURFACE_SATURATION_DARK = 0.18f
private const val ON_SURFACE_SATURATION = 0.15f
private const val ON_SURFACE_SATURATION_DARK = 0.08f
private const val CONTAINER_SATURATION = 0.55f
private const val CONTAINER_SATURATION_DARK = 0.60f
private const val SURFACE_VARIANT_SATURATION = 0.22f
private const val SURFACE_VARIANT_SATURATION_DARK = 0.24f
private const val ON_SURFACE_VARIANT_SATURATION = 0.16f
private const val ON_SURFACE_VARIANT_SATURATION_DARK = 0.12f
private const val OUTLINE_SATURATION = 0.14f
private const val OUTLINE_VARIANT_SATURATION = 0.12f
private const val OUTLINE_VARIANT_SATURATION_DARK = 0.16f
private const val PRIMARY_SATURATION_DARK = 0.85f
private const val SECONDARY_SATURATION_DARK = 0.85f
private const val SURFACE_CONTAINER_SATURATION = 0.06f
private const val SURFACE_CONTAINER_SATURATION_DARK = 0.18f
private const val INVERSE_SURFACE_SATURATION = 0.10f
private const val INVERSE_ON_SURFACE_SATURATION = 0.06f

/** Distance in degrees between the primary and the tertiary hue. */
private const val TERTIARY_HUE_OFFSET = 60f

private val DarkError = Color(0xFFFFB4AB)
private val DarkOnError = Color(0xFF690005)
private val DarkErrorContainer = Color(0xFF93000A)
private val DarkOnErrorContainer = Color(0xFFFFDAD6)
private val LightErrorContainer = Color(0xFFFFDAD6)
private val LightOnErrorContainer = Color(0xFF410002)

/**
 * The seed pair behind each generated Material 3 theme.
 *
 * The brand themes stay on the hand-tuned palette in [Color]; everything else is generated from a
 * seed pair so it still gets a complete set of Material 3 roles.
 */
internal fun seedFor(theme: AppTheme): ThemeSeed =
    when (theme) {
        AppTheme.VIOLET -> ThemeSeed(primary = VioletPrimary, secondary = VioletSecondary)
        AppTheme.OCEAN -> ThemeSeed(primary = OceanPrimary, secondary = OceanSecondary)
        AppTheme.FOREST -> ThemeSeed(primary = ForestPrimary, secondary = ForestSecondary)
        AppTheme.SUNSET -> ThemeSeed(primary = SunsetPrimary, secondary = SunsetSecondary)
        AppTheme.ROSE -> ThemeSeed(primary = RosePrimary, secondary = RoseSecondary)
        AppTheme.SARATHI, AppTheme.DYNAMIC ->
            ThemeSeed(primary = IndigoPrimary, secondary = AmberSecondary)
    }

/** Resolves the palette for a theme and a light/dark choice. */
fun paletteFor(
    appTheme: AppTheme,
    dark: Boolean,
): ColorScheme =
    when (appTheme) {
        AppTheme.SARATHI, AppTheme.DYNAMIC -> if (dark) DarkColors else LightColors
        else -> generatedScheme(seedFor(appTheme), dark)
    }

/**
 * Builds a full Material 3 scheme from a seed pair.
 *
 * Every role is filled, including surfaces, containers and outline variants, because components
 * such as cards, sheets and navigation bars read those roles directly. A missing role would fall
 * back to the Material baseline palette and leave part of the screen on the default colour.
 */
internal fun generatedScheme(
    seed: ThemeSeed,
    dark: Boolean,
): ColorScheme {
    val primary = seed.primary
    val secondary = seed.secondary
    val tertiary = primary.hueShifted(TERTIARY_HUE_OFFSET)
    return if (dark) {
        darkGeneratedScheme(primary, secondary, tertiary)
    } else {
        lightGeneratedScheme(primary, secondary, tertiary)
    }
}

private fun darkGeneratedScheme(
    primary: Color,
    secondary: Color,
    tertiary: Color,
): ColorScheme {
    val primaryTone = primary.tinted(PRIMARY_TONE_DARK, PRIMARY_SATURATION_DARK)
    val secondaryTone = secondary.tinted(PRIMARY_TONE_DARK, SECONDARY_SATURATION_DARK)
    val tertiaryTone = tertiary.tinted(PRIMARY_TONE_DARK, SECONDARY_SATURATION_DARK)
    val surfaceTone = primary.tinted(SURFACE_TONE_DARK, SURFACE_SATURATION_DARK)
    val onSurfaceTone = primary.tinted(ON_SURFACE_TONE_DARK, ON_SURFACE_SATURATION_DARK)
    val containers = DARK_CONTAINER_TONES
    val containerSaturation = SURFACE_CONTAINER_SATURATION_DARK
    return darkColorScheme(
        primary = primaryTone,
        onPrimary = readableOn(primaryTone),
        primaryContainer = primary.tinted(CONTAINER_TONE_DARK, CONTAINER_SATURATION_DARK),
        onPrimaryContainer = primary.tinted(ON_CONTAINER_TONE_DARK, CONTAINER_SATURATION_DARK),
        inversePrimary = primary.tinted(PRIMARY_TONE_LIGHT, PRIMARY_SATURATION_DARK),
        secondary = secondaryTone,
        onSecondary = readableOn(secondaryTone),
        secondaryContainer = secondary.tinted(CONTAINER_TONE_DARK, CONTAINER_SATURATION_DARK),
        onSecondaryContainer = secondary.tinted(ON_CONTAINER_TONE_DARK, CONTAINER_SATURATION_DARK),
        tertiary = tertiaryTone,
        onTertiary = readableOn(tertiaryTone),
        tertiaryContainer = tertiary.tinted(CONTAINER_TONE_DARK, CONTAINER_SATURATION_DARK),
        onTertiaryContainer = tertiary.tinted(ON_CONTAINER_TONE_DARK, CONTAINER_SATURATION_DARK),
        background = surfaceTone,
        onBackground = onSurfaceTone,
        surface = surfaceTone,
        onSurface = onSurfaceTone,
        surfaceVariant = primary.tinted(SURFACE_VARIANT_TONE_DARK, SURFACE_VARIANT_SATURATION_DARK),
        onSurfaceVariant = primary.tinted(ON_SURFACE_VARIANT_TONE_DARK, ON_SURFACE_VARIANT_SATURATION_DARK),
        surfaceTint = primaryTone,
        inverseSurface = primary.tinted(INVERSE_SURFACE_TONE_DARK, INVERSE_SURFACE_SATURATION),
        inverseOnSurface = primary.tinted(INVERSE_ON_SURFACE_TONE_DARK, INVERSE_ON_SURFACE_SATURATION),
        error = DarkError,
        onError = DarkOnError,
        errorContainer = DarkErrorContainer,
        onErrorContainer = DarkOnErrorContainer,
        outline = primary.tinted(OUTLINE_TONE_DARK, OUTLINE_SATURATION),
        outlineVariant = primary.tinted(OUTLINE_VARIANT_TONE_DARK, OUTLINE_VARIANT_SATURATION_DARK),
        scrim = Color.Black,
        surfaceBright = primary.tinted(containers[4], containerSaturation),
        surfaceDim = surfaceTone,
        surfaceContainerLowest = primary.tinted(containers[0], containerSaturation),
        surfaceContainerLow = primary.tinted(containers[1], containerSaturation),
        surfaceContainer = primary.tinted(containers[2], containerSaturation),
        surfaceContainerHigh = primary.tinted(containers[3], containerSaturation),
        surfaceContainerHighest = primary.tinted(containers[4], containerSaturation),
    )
}

private fun lightGeneratedScheme(
    primary: Color,
    secondary: Color,
    tertiary: Color,
): ColorScheme {
    val primaryTone = primary.tinted(PRIMARY_TONE_LIGHT)
    val secondaryTone = secondary.tinted(PRIMARY_TONE_LIGHT)
    val tertiaryTone = tertiary.tinted(PRIMARY_TONE_LIGHT)
    val surfaceTone = primary.tinted(SURFACE_TONE_LIGHT, SURFACE_SATURATION)
    val onSurfaceTone = primary.tinted(ON_SURFACE_TONE_LIGHT, ON_SURFACE_SATURATION)
    val containers = LIGHT_CONTAINER_TONES
    val containerSaturation = SURFACE_CONTAINER_SATURATION
    return lightColorScheme(
        primary = primaryTone,
        onPrimary = readableOn(primaryTone),
        primaryContainer = primary.tinted(CONTAINER_TONE_LIGHT, CONTAINER_SATURATION),
        onPrimaryContainer = primary.tinted(ON_CONTAINER_TONE_LIGHT, CONTAINER_SATURATION),
        inversePrimary = primary.tinted(PRIMARY_TONE_DARK, PRIMARY_SATURATION_DARK),
        secondary = secondaryTone,
        onSecondary = readableOn(secondaryTone),
        secondaryContainer = secondary.tinted(CONTAINER_TONE_LIGHT, CONTAINER_SATURATION),
        onSecondaryContainer = secondary.tinted(ON_CONTAINER_TONE_LIGHT, CONTAINER_SATURATION),
        tertiary = tertiaryTone,
        onTertiary = readableOn(tertiaryTone),
        tertiaryContainer = tertiary.tinted(CONTAINER_TONE_LIGHT, CONTAINER_SATURATION),
        onTertiaryContainer = tertiary.tinted(ON_CONTAINER_TONE_LIGHT, CONTAINER_SATURATION),
        background = surfaceTone,
        onBackground = onSurfaceTone,
        surface = surfaceTone,
        onSurface = onSurfaceTone,
        surfaceVariant = primary.tinted(SURFACE_VARIANT_TONE_LIGHT, SURFACE_VARIANT_SATURATION),
        onSurfaceVariant = primary.tinted(ON_SURFACE_VARIANT_TONE_LIGHT, ON_SURFACE_VARIANT_SATURATION),
        surfaceTint = primaryTone,
        inverseSurface = primary.tinted(INVERSE_SURFACE_TONE_LIGHT, INVERSE_SURFACE_SATURATION),
        inverseOnSurface = primary.tinted(INVERSE_ON_SURFACE_TONE_LIGHT, INVERSE_ON_SURFACE_SATURATION),
        error = ErrorRed,
        onError = Color.White,
        errorContainer = LightErrorContainer,
        onErrorContainer = LightOnErrorContainer,
        outline = primary.tinted(OUTLINE_TONE_LIGHT, OUTLINE_SATURATION),
        outlineVariant = primary.tinted(OUTLINE_VARIANT_TONE_LIGHT, OUTLINE_VARIANT_SATURATION),
        scrim = Color.Black,
        surfaceBright = primary.tinted(containers[0], containerSaturation),
        surfaceDim = primary.tinted(containers[4], containerSaturation),
        surfaceContainerLowest = primary.tinted(containers[0], containerSaturation),
        surfaceContainerLow = primary.tinted(containers[1], containerSaturation),
        surfaceContainer = primary.tinted(containers[2], containerSaturation),
        surfaceContainerHigh = primary.tinted(containers[3], containerSaturation),
        surfaceContainerHighest = primary.tinted(containers[4], containerSaturation),
    )
}

/** The text colour with the higher contrast against [background]. */
internal fun readableOn(background: Color): Color {
    val luminance = background.luminance()
    val againstBlack = (luminance + WCAG_OFFSET) / WCAG_OFFSET
    val againstWhite = WCAG_WHITE_LUMINANCE / (luminance + WCAG_OFFSET)
    return if (againstBlack >= againstWhite) Color.Black else Color.White
}

/** Keeps the colour but turns the hue by [degrees], which keeps the tertiary role related. */
internal fun Color.hueShifted(degrees: Float): Color {
    val (hue, saturation) = toHueSaturation()
    val shifted = (hue + degrees) % FULL_CIRCLE_DEGREES
    return fromHsl(hue = shifted, saturation = saturation, lightness = 0.5f)
}

/**
 * Keeps the seed hue and saturation but moves it to [lightness], optionally desaturating it.
 *
 * Hand-rolled HSL keeps the palette maths testable on the JVM, where the Android framework colour
 * helpers are unavailable.
 */
internal fun Color.tinted(
    lightness: Float,
    saturationScale: Float = 1f,
): Color {
    val (hue, saturation) = toHueSaturation()
    return fromHsl(hue, (saturation * saturationScale).coerceIn(0f, 1f), lightness)
}

@Suppress("MagicNumber")
private fun Color.toHueSaturation(): Pair<Float, Float> {
    val red = red
    val green = green
    val blue = blue
    val maximum = maxOf(red, green, blue)
    val minimum = minOf(red, green, blue)
    val delta = maximum - minimum
    val lightness = (maximum + minimum) / 2f
    val hue =
        when {
            delta == 0f -> 0f
            maximum == red -> DEGREES_PER_SEXTANT * (((green - blue) / delta) % 6f)
            maximum == green -> DEGREES_PER_SEXTANT * (((blue - red) / delta) + 2f)
            else -> DEGREES_PER_SEXTANT * (((red - green) / delta) + 4f)
        }.let { value -> if (value < 0f) value + FULL_CIRCLE_DEGREES else value }
    val saturation =
        if (delta == 0f) 0f else delta / (1f - abs(2f * lightness - 1f))
    return hue to saturation.coerceIn(0f, 1f)
}

@Suppress("MagicNumber")
private fun fromHsl(
    hue: Float,
    saturation: Float,
    lightness: Float,
): Color {
    val chroma = (1f - abs(2f * lightness - 1f)) * saturation
    val second = chroma * (1f - abs(((hue / DEGREES_PER_SEXTANT) % 2f) - 1f))
    val offset = lightness - chroma / 2f
    val (red, green, blue) =
        when {
            hue < DEGREES_PER_SEXTANT -> Triple(chroma, second, 0f)
            hue < DEGREES_PER_SEXTANT * 2f -> Triple(second, chroma, 0f)
            hue < DEGREES_PER_SEXTANT * 3f -> Triple(0f, chroma, second)
            hue < DEGREES_PER_SEXTANT * 4f -> Triple(0f, second, chroma)
            hue < DEGREES_PER_SEXTANT * 5f -> Triple(second, 0f, chroma)
            else -> Triple(chroma, 0f, second)
        }
    return Color(red + offset, green + offset, blue + offset)
}

/** WCAG relative-luminance offset and the luminance of pure white. */
private const val WCAG_OFFSET = 0.05f
private const val WCAG_WHITE_LUMINANCE = 1.05f
private const val DEGREES_PER_SEXTANT = 60f
private const val FULL_CIRCLE_DEGREES = 360f
