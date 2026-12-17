package com.quraeshi.sarathi.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.quraeshi.sarathi.core.data.repository.StorageUsage
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.settings.StorageLimits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PrivacyScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun usageLimitsAndExportConfirmationAreShownAndClickable() {
        var limitsChange: StorageLimits? = null
        var pruneClicked = false
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                PrivacyScreen(
                    state =
                        PrivacyUiState(
                            loading = false,
                            usage =
                                StorageUsage(
                                    databaseBytes = 2L * 1024L * 1024L,
                                    memoryCount = 4,
                                    scheduledRunCount = 2,
                                ),
                        ),
                    onBack = {},
                    onExportRequested = {},
                    onExportDismissed = {},
                    onExportConfirmed = {},
                    onExportWritten = {},
                    onExportCancelled = {},
                    onLimitsChange = { limitsChange = it },
                    onPruneNow = { pruneClicked = true },
                    onNoticeDismissed = {},
                )
            }
        }

        composeRule.onNodeWithText("Privacy and data").assertIsDisplayed()
        composeRule.onNodeWithText("Database: 2.0 MB").assertIsDisplayed()
        composeRule.onNodeWithText("Remembered facts: 4").assertIsDisplayed()
        composeRule.onNodeWithText("Export my data").assertIsDisplayed()
        composeRule.onNodeWithText("30 days").performClick()
        assertEquals(30, limitsChange?.memoryRetentionDays)
        composeRule.onNodeWithText("Clean up now").performClick()
        assertTrue(pruneClicked)
    }

    @Test
    fun exportConfirmationDialogCallsConfirmCallback() {
        var confirmed = false
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                PrivacyScreen(
                    state = PrivacyUiState(loading = false, confirmExport = true),
                    onBack = {},
                    onExportRequested = {},
                    onExportDismissed = {},
                    onExportConfirmed = { confirmed = true },
                    onExportWritten = {},
                    onExportCancelled = {},
                    onLimitsChange = {},
                    onPruneNow = {},
                    onNoticeDismissed = {},
                )
            }
        }

        composeRule.onNodeWithText("Export locally?").assertIsDisplayed()
        composeRule.onNodeWithText("Choose file and export").performClick()
        assertTrue(confirmed)
    }
}
