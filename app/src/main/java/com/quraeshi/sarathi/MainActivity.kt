package com.quraeshi.sarathi

import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quraeshi.sarathi.core.designsystem.theme.SarathiAppTheme
import com.quraeshi.sarathi.core.designsystem.theme.resolveDark
import com.quraeshi.sarathi.ui.AppThemeViewModel
import com.quraeshi.sarathi.ui.SarathiApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AppThemeViewModel = hiltViewModel()
            val appearance by viewModel.appearance.collectAsStateWithLifecycle()
            val dark = appearance.themeMode.resolveDark(isSystemInDarkTheme())
            SideEffect {
                // The bars follow the chosen theme, not just the system setting.
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            SarathiAppTheme(themeMode = appearance.themeMode, appTheme = appearance.appTheme) {
                // The window background follows the chosen surface, so a system flash or a
                // rotation never shows the wrong colour behind the app.
                val surface = MaterialTheme.colorScheme.surface
                SideEffect {
                    window.setBackgroundDrawable(ColorDrawable(surface.toArgb()))
                }
                SarathiApp()
            }
        }
    }
}
