package com.quraeshi.sarathi.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.quraeshi.sarathi.core.model.settings.AppTheme
import com.quraeshi.sarathi.core.model.settings.ThemeMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.max
import kotlin.math.min

class PalettesTest {
    private val generatedThemes =
        AppTheme.entries.filter { theme -> theme != AppTheme.SARATHI && theme != AppTheme.DYNAMIC }

    @Test
    fun `every generated theme is readable in light mode`() {
        generatedThemes.forEach { theme ->
            assertReadable(theme, dark = false)
        }
    }

    @Test
    fun `every generated theme is readable in dark mode`() {
        generatedThemes.forEach { theme ->
            assertReadable(theme, dark = true)
        }
    }

    @Test
    fun `each theme has its own primary colour`() {
        val primaries =
            AppTheme.entries
                .filter { theme -> theme != AppTheme.DYNAMIC }
                .map { theme -> paletteFor(theme, dark = false).primary }

        assertEquals(primaries.size, primaries.distinct().size)
    }

    @Test
    fun `the wallpaper theme falls back to the brand palette`() {
        assertEquals(
            paletteFor(AppTheme.SARATHI, dark = false).primary,
            paletteFor(AppTheme.DYNAMIC, dark = false).primary,
        )
    }

    @Test
    fun `the system mode follows the phone and a fixed mode overrides it`() {
        assertEquals(true, ThemeMode.SYSTEM.resolveDark(systemInDarkTheme = true))
        assertEquals(false, ThemeMode.SYSTEM.resolveDark(systemInDarkTheme = false))
        assertEquals(false, ThemeMode.LIGHT.resolveDark(systemInDarkTheme = true))
        assertEquals(true, ThemeMode.DARK.resolveDark(systemInDarkTheme = false))
    }

    @Test
    fun `a themed scheme fills every role it is given`() {
        val scheme = generatedScheme(seedFor(AppTheme.OCEAN), dark = false)

        assertTrue(scheme.primary != scheme.background)
        assertTrue(scheme.onPrimary != scheme.primary)
        assertTrue(scheme.surfaceVariant != scheme.surface)
    }

    private fun assertReadable(
        theme: AppTheme,
        dark: Boolean,
    ) {
        val scheme = paletteFor(theme, dark)
        listOf(
            "primary" to (scheme.primary to scheme.onPrimary),
            "primaryContainer" to (scheme.primaryContainer to scheme.onPrimaryContainer),
            "secondary" to (scheme.secondary to scheme.onSecondary),
            "secondaryContainer" to (scheme.secondaryContainer to scheme.onSecondaryContainer),
            "surface" to (scheme.surface to scheme.onSurface),
            "surfaceVariant" to (scheme.surfaceVariant to scheme.onSurfaceVariant),
        ).forEach { (role, pair) ->
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue(
                ratio >= MIN_READABLE_CONTRAST,
                "$theme ($role, dark=$dark) has a contrast ratio of $ratio, below $MIN_READABLE_CONTRAST",
            )
        }
    }

    private fun contrastRatio(
        first: Color,
        second: Color,
    ): Double {
        val lighter = max(first.luminance().toDouble(), second.luminance().toDouble())
        val darker = min(first.luminance().toDouble(), second.luminance().toDouble())
        return (lighter + 0.05) / (darker + 0.05)
    }

    private companion object {
        /** WCAG AA for normal text. */
        const val MIN_READABLE_CONTRAST = 4.5
    }
}
