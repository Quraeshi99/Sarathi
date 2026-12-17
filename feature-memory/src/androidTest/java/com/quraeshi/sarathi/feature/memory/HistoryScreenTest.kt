package com.quraeshi.sarathi.feature.memory

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.quraeshi.sarathi.core.data.repository.ThreadFilter
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val item =
        ConversationItem(
            id = 1,
            title = "Coffee plan",
            preview = "Buy beans",
            startedAt = 1_760_000_000_000,
            messageCount = 2,
            isSideThread = true,
        )

    @Test
    fun searchFilterAndRenameAreReported() {
        var query: String? = null
        var filter: ThreadFilter? = null
        var renamedId: Long? = null
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                HistoryScreen(
                    state =
                        HistoryUiState(
                            loading = false,
                            conversations = listOf(item),
                            sections = listOf(HistorySection(HistoryBucket.TODAY, listOf(item))),
                        ),
                    onOpen = {},
                    onQueryChange = { value -> query = value },
                    onFilterChange = { value -> filter = value },
                    onDeleteRequested = {},
                    onDeleteConfirmed = {},
                    onDeleteCancelled = {},
                    onRenameRequested = { renamedId = it.id },
                    onRenameTextChange = {},
                    onRenameConfirmed = {},
                    onRenameCancelled = {},
                )
            }
        }

        composeRule.onNodeWithText("Coffee plan").assertIsDisplayed()
        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("Side chats").performClick()
        composeRule.onNodeWithText("Search chats").performTextInput("coffee")

        assertEquals(ThreadFilter.SIDE, filter)
        assertEquals("coffee", query)

        composeRule.onNodeWithContentDescription("Rename conversation").performClick()
        assertEquals(1L, renamedId)
    }
}
