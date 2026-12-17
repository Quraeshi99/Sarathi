package com.quraeshi.sarathi.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.schedule.ScheduledTask
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScheduledScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun upcomingSectionsEditAndHistoryTabAreClickable() {
        val task = ScheduledTask(id = 1, title = "Drink water", triggerAt = 1_760_000_000_000)
        var editedId: Long? = null
        var tab: ScheduledTab? = null
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                ScheduledScreen(
                    state =
                        ScheduledUiState(
                            loading = false,
                            sections = ScheduledSections(today = listOf(task)),
                        ),
                    onBack = {},
                    onTabChange = { tab = it },
                    onDeleteRequested = {},
                    onDeleteConfirmed = {},
                    onDeleteCancelled = {},
                    onEditRequested = { editedId = it.id },
                    onEditTitleChange = {},
                    onEditRecurrenceChange = {},
                    onEditConfirmed = {},
                    onEditCancelled = {},
                    onPause = {},
                    onResume = {},
                    onRetry = {},
                    onNoticeShown = {},
                )
            }
        }

        composeRule.onNodeWithText("Scheduled tasks").assertIsDisplayed()
        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("Drink water").assertIsDisplayed()
        composeRule.onNodeWithText("Edit").performClick()
        assertEquals(1L, editedId)
        composeRule.onNodeWithText("History").performClick()
        assertEquals(ScheduledTab.HISTORY, tab)
    }
}
