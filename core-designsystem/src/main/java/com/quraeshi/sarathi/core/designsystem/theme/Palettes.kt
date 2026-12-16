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
private const val SURFACE_VARIANT_TONE_LIGHT = 0.92f
private const val SURFACE_VARIANT_TONE_DARK = 0.22f
private const val ON_SURFACE_VARIANT_TONE_LIGHT = 0.34f
private const val ON_SURFACE_VARIANT_TONE_DARK = 0.85f
private const val OUTLINE_TONE_LIGHT = 0.55f
private const val OUTLINE_TONE_DARK = 0.62f

/** Keeps generated surfaces close to neutral instead of a fully saturated seed colour. */
private const val SURFACE_SATURATION = 0.05f
private const val SURFACE_SATURATION_DARK = 0.18f
private const val ON_SURFACE_SATURATION = 0.15f
private const val ON_SURFACE_SATURATION_DARK = 0.08f
private const val CONTAINER_SATURATION = 0.55f
private const val CONTAINER_SATURATION_DARK = 0.60f
private const val SECONDARY_CONTAINER_SATURATION = 0.50f
private const val SECONDARY_CONTAINER_SATURATION_DARK = 0.55f
private const val ON_CONTAINER_SATURATION = 0.60f
private const val SURFACE_VARIANT_SATURATION = 0.10f
private const val SURFACE_VARIANT_SATURATION_DARK = 0.14f
private const val ON_SURFACE_VARIANT_SATURATION = 0.14f
private const val ON_SURFACE_VARIANT_SATURATION_DARK = 0.10f
private const val OUTLINE_SATURATION = 0.14f
private const val PRIMARY_SATURATION_DARK = 0.85f
private const val SECONDARY_SATURATION_DARK = 0.85f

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
 * Builds a full Material 3 scheme from a seed pair by moving the seed hue onto the tonal steps
 * Material uses for each role. Text colours are chosen by measured contrast, so a generated theme
 * stays readable instead of depending on a hand-checked table.
 */
internal fun generatedScheme(
    seed: ThemeSeed,
    dark: Boolean,
): ColorScheme {
    val primary = seed.primary
    val secondary = seed.secondary
    return if (dark) {
        val primaryTone = primary.tinted(PRIMARY_TONE_DARK, PRIMARY_SATURATION_DARK)
        val secondaryTone = secondary.tinted(PRIMARY_TONE_DARK, SECONDARY_SATURATION_DARK)
        val surface = primary.tinted(SURFACE_TONE_DARK, SURFACE_SATURATION_DARK)
        darkColorScheme(
            primary = primaryTone,
            onPrimary = readableOn(primaryTone),
            primaryContainer = primary.tinted(CONTAINER_TONE_DARK, CONTAINER_SATURATION_DARK),
            onPrimaryContainer = primary.tinted(ON_CONTAINER_TONE_DARK, ON_CONTAINER_SATURATION),
            secondary = secondaryTone,
            onSecondary = readableOn(secondaryTone),
            secondaryContainer =
                secondary.tinted(CONTAINER_TONE_DARK, SECONDARY_CONTAINER_SATURATION_DARK),
            onSecondaryContainer = secondary.tinted(ON_CONTAINER_TONE_DARK, ON_CONTAINER_SATURATION),
            background = surface,
            onBackground = primary.tinted(ON_SURFACE_TONE_DARK, ON_SURFACE_SATURATION_DARK),
            surface = surface,
            onSurface = primary.tinted(ON_SURFACE_TONE_DARK, ON_SURFACE_SATURATION_DARK),
            surfaceVariant = primary.tinted(SURFACE_VARIANT_TONE_DARK, SURFACE_VARIANT_SATURATION_DARK),
            onSurfaceVariant =
                primary.tinted(ON_SURFACE_VARIANT_TONE_DARK, ON_SURFACE_VARIANT_SATURATION_DARK),
            outline = primary.tinted(OUTLINE_TONE_DARK, OUTLINE_SATURATION),
            error = DarkError,
            onError = DarkOnError,
            errorContainer = DarkErrorContainer,
            onErrorContainer = DarkOnErrorContainer,
        )
    } else {
        val primaryTone = primary.tinted(PRIMARY_TONE_LIGHT)
        val secondaryTone = secondary.tinted(PRIMARY_TONE_LIGHT)
        val surface = primary.tinted(SURFACE_TONE_LIGHT, SURFACE_SATURATION)
        lightColorScheme(
            primary = primaryTone,
            onPrimary = readableOn(primaryTone),
            primaryContainer = primary.tinted(CONTAINER_TONE_LIGHT, CONTAINER_SATURATION),
            onPrimaryContainer = primary.tinted(ON_CONTAINER_TONE_LIGHT, ON_CONTAINER_SATURATION),
            secondary = secondaryTone,
            onSecondary = readableOn(secondaryTone),
            secondaryContainer =
                secondary.tinted(CONTAINER_TONE_LIGHT, SECONDARY_CONTAINER_SATURATION),
            onSecondaryContainer = secondary.tinted(ON_CONTAINER_TONE_LIGHT, ON_CONTAINER_SATURATION),
            background = surface,
            onBackground = primary.tinted(ON_SURFACE_TONE_LIGHT, ON_SURFACE_SATURATION),
            surface = surface,
            onSurface = primary.tinted(ON_SURFACE_TONE_LIGHT, ON_SURFACE_SATURATION),
            surfaceVariant = primary.tinted(SURFACE_VARIANT_TONE_LIGHT, SURFACE_VARIANT_SATURATION),
            onSurfaceVariant =
                primary.tinted(ON_SURFACE_VARIANT_TONE_LIGHT, ON_SURFACE_VARIANT_SATURATION),
            outline = primary.tinted(OUTLINE_TONE_LIGHT, OUTLINE_SATURATION),
            error = ErrorRed,
            onError = Color.White,
            errorContainer = LightErrorContainer,
            onErrorContainer = LightOnErrorContainer,
        )
    }
}

/** The text colour with the higher contrast against [background]. */
internal fun readableOn(background: Color): Color {
    val luminance = background.luminance()
    val againstBlack = (luminance + WCAG_OFFSET) / WCAG_OFFSET
    val againstWhite = WCAG_WHITE_LUMINANCE / (luminance + WCAG_OFFSET)
    return if (againstBlack >= againstWhite) Color.Black else Color.White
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
