package com.quraeshi.sarathi.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DataFlowScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dataFlowSummaryShowsLocalAndProviderSections() {
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                DataFlowScreen(onBack = {})
            }
        }

        composeRule.onNodeWithText("What leaves your phone").assertIsDisplayed()
        composeRule.onNodeWithText("Sent only when you use a provider").assertIsDisplayed()
        composeRule.onNodeWithText("Never leaves this phone").assertIsDisplayed()
        composeRule.onNodeWithText("Credential vault").assertIsDisplayed()
        composeRule.onNodeWithText("No analytics, telemetry or crash-reporting SDK is included.").assertIsDisplayed()
    }
}
