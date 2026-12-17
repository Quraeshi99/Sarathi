package com.quraeshi.sarathi.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.quraeshi.sarathi.core.data.db.MemoryCategory
import com.quraeshi.sarathi.core.data.repository.MemoryItem
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MemoryScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val coffee =
        MemoryItem(
            id = 1,
            category = MemoryCategory.PREFERENCE,
            text = "I like filter coffee",
            pinned = false,
            createdAt = 0,
            expiresAt = null,
            sourceSessionId = null,
        )

    @Test
    fun memoryScreenListsItemsAndTogglesAutomaticMemory() {
        var toggled: Boolean? = null
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                MemoryScreen(
                    state = MemoryUiState(items = listOf(coffee), automaticMemory = true),
                    onBack = {},
                    onOpenProfile = {},
                    onQueryChange = {},
                    onTogglePin = {},
                    onDelete = {},
                    onDeleteAllRequested = {},
                    onDeleteAllDismissed = {},
                    onDeleteAllConfirmed = {},
                    onEditRequested = {},
                    onEditTextChange = {},
                    onEditDismissed = {},
                    onEditSave = {},
                    onAutomaticMemoryChange = { enabled -> toggled = enabled },
                )
            }
        }

        composeRule.onNodeWithText(coffee.text).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.memory_auto_title)).assertIsDisplayed()
        composeRule.onNode(isToggleable()).performClick()

        assertEquals(false, toggled)
    }

    @Test
    fun deleteButtonsReportTheChosenItemAndDeleteAllRequest() {
        var deletedId: Long? = null
        var deleteAllRequested = false
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                MemoryScreen(
                    state = MemoryUiState(items = listOf(coffee)),
                    onBack = {},
                    onOpenProfile = {},
                    onQueryChange = {},
                    onTogglePin = {},
                    onDelete = { item -> deletedId = item.id },
                    onDeleteAllRequested = { deleteAllRequested = true },
                    onDeleteAllDismissed = {},
                    onDeleteAllConfirmed = {},
                    onEditRequested = {},
                    onEditTextChange = {},
                    onEditDismissed = {},
                    onEditSave = {},
                    onAutomaticMemoryChange = {},
                )
            }
        }

        composeRule
            .onNodeWithContentDescription(context.getString(R.string.memory_delete))
            .performClick()
        assertEquals(1L, deletedId)

        composeRule
            .onNodeWithText(context.getString(R.string.memory_delete_all))
            .performClick()
        assertEquals(true, deleteAllRequested)
    }

    @Test
    fun rejectedEditShowsTheReasonAndKeepsTheDialogOpen() {
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                MemoryScreen(
                    state =
                        MemoryUiState(
                            items = listOf(coffee),
                            editing = coffee,
                            editText = "ok",
                            editRejected = true,
                            automaticMemory = false,
                        ),
                    onBack = {},
                    onOpenProfile = {},
                    onQueryChange = {},
                    onTogglePin = {},
                    onDelete = {},
                    onDeleteAllRequested = {},
                    onDeleteAllDismissed = {},
                    onDeleteAllConfirmed = {},
                    onEditRequested = {},
                    onEditTextChange = {},
                    onEditDismissed = {},
                    onEditSave = {},
                    onAutomaticMemoryChange = {},
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.memory_edit_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.memory_edit_rejected)).assertIsDisplayed()
        composeRule.onNode(isToggleable()).assertIsOff()
    }
}
