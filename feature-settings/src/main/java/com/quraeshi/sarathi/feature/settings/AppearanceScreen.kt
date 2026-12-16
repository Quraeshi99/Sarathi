package com.quraeshi.sarathi.feature.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.designsystem.theme.paletteFor
import com.quraeshi.sarathi.core.model.settings.AppTheme
import com.quraeshi.sarathi.core.model.settings.ThemeMode

/** Light, dark, and every Material 3 palette the app ships. */
@Composable
fun AppearanceRoute(
    onBack: () -> Unit,
    viewModel: AppearanceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AppearanceScreen(
        state = state,
        onBack = onBack,
        onThemeModeSelected = viewModel::selectThemeMode,
        onAppThemeSelected = viewModel::selectAppTheme,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(
    state: AppearanceUiState,
    onBack: () -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAppThemeSelected: (AppTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wallpaperSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dark =
        when (state.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.appearance_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.appearance_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SarathiDimens.SpacingLg),
            verticalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm),
        ) {
            Text(
                text = stringResource(R.string.appearance_mode),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = SarathiDimens.SpacingMd),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(SarathiDimens.SpacingSm)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.themeMode == mode,
                        onClick = { onThemeModeSelected(mode) },
                        label = { Text(stringResource(mode.labelRes())) },
                        modifier = Modifier.heightIn(min = SarathiDimens.TouchTargetMin),
                    )
                }
            }

            Text(
                text = stringResource(R.string.appearance_palette),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = SarathiDimens.SpacingLg),
            )
            AppTheme.entries.forEach { theme ->
                PaletteRow(
                    theme = theme,
                    selected = state.appTheme == theme,
                    dark = dark,
                    enabled = wallpaperSupported || !theme.followsWallpaper,
                    onSelect = { onAppThemeSelected(theme) },
                )
            }
            Text(
                text =
                    if (wallpaperSupported) {
                        stringResource(R.string.appearance_hint)
                    } else {
                        stringResource(R.string.appearance_wallpaper_unavailable)
                    },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = SarathiDimens.SpacingMd, bottom = SarathiDimens.SpacingLg),
            )
        }
    }
}

@Composable
private fun PaletteRow(
    theme: AppTheme,
    selected: Boolean,
    dark: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = SarathiDimens.TouchTargetMin)
                .selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onSelect,
                ).padding(vertical = SarathiDimens.SpacingXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PaletteSwatch(color = paletteFor(theme, dark).primary)
        Text(
            text = stringResource(theme.labelRes()),
            style = MaterialTheme.typography.bodyLarge,
            color =
                if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            modifier = Modifier.padding(start = SarathiDimens.SpacingMd).weight(1f),
        )
        RadioButton(selected = selected, onClick = onSelect, enabled = enabled)
    }
}

@Composable
private fun PaletteSwatch(color: Color) {
    Box(
        modifier =
            Modifier
                .padding(start = SarathiDimens.SpacingSm)
                .size(SWATCH_SIZE)
                .background(color = color, shape = CircleShape),
    )
}

private fun ThemeMode.labelRes(): Int =
    when (this) {
        ThemeMode.SYSTEM -> R.string.appearance_mode_system
        ThemeMode.LIGHT -> R.string.appearance_mode_light
        ThemeMode.DARK -> R.string.appearance_mode_dark
    }

private fun AppTheme.labelRes(): Int =
    when (this) {
        AppTheme.DYNAMIC -> R.string.appearance_palette_wallpaper
        AppTheme.SARATHI -> R.string.appearance_palette_sarathi
        AppTheme.VIOLET -> R.string.appearance_palette_violet
        AppTheme.OCEAN -> R.string.appearance_palette_ocean
        AppTheme.FOREST -> R.string.appearance_palette_forest
        AppTheme.SUNSET -> R.string.appearance_palette_sunset
        AppTheme.ROSE -> R.string.appearance_palette_rose
    }

private val SWATCH_SIZE = 24.dp

@Preview(showBackground = true)
@Composable
internal fun AppearanceScreenPreview() {
    SarathiTheme(dynamicColor = false) {
        AppearanceScreen(
            state = AppearanceUiState(themeMode = ThemeMode.DARK, appTheme = AppTheme.OCEAN),
            onBack = {},
            onThemeModeSelected = {},
            onAppThemeSelected = {},
        )
    }
}
