package com.quraeshi.sarathi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.ui.HomePlaceholder
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SarathiTheme {
                HomePlaceholder()
            }
        }
    }
}
