package com.quraeshi.sarathi.feature.chat

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun enteringACommandAndSendingInvokesTheCallback() {
        var sent = false
        var typed = ""

        composeRule.setContent {
            HomeContent(
                state = HomeUiState(accessibilityEnabled = true),
                onInputChange = { typed = it },
                onSend = { sent = true },
                onStop = {},
                onMicClick = {},
                onSuggestionSelected = {},
                onNewChat = {},
                onOpenSettings = {},
                onOpenAccessibilitySettings = {},
                onConfirm = {},
                onDecline = {},
            )
        }

        composeRule.onNodeWithTag(COMMAND_FIELD_TAG).performTextInput("open settings")
        composeRule.onNodeWithText("Send").performClick()

        assertEquals("open settings", typed)
        assertTrue(sent)
    }

    @Test
    fun theAccessibilityBannerAppearsWhenTheServiceIsOff() {
        composeRule.setContent {
            HomeContent(
                state = HomeUiState(accessibilityEnabled = false),
                onInputChange = {},
                onSend = {},
                onStop = {},
                onMicClick = {},
                onSuggestionSelected = {},
                onNewChat = {},
                onOpenSettings = {},
                onOpenAccessibilitySettings = {},
                onConfirm = {},
                onDecline = {},
            )
        }

        composeRule.onNodeWithText("Turn on screen control").assertIsDisplayed()
    }

    @Test
    fun theGuideExplainsEveryStepAndOpensAccessibilitySettings() {
        var opened = false

        composeRule.setContent {
            HomeContent(
                state = HomeUiState(accessibilityEnabled = false),
                onInputChange = {},
                onSend = {},
                onStop = {},
                onMicClick = {},
                onSuggestionSelected = {},
                onNewChat = {},
                onOpenSettings = {},
                onOpenAccessibilitySettings = { opened = true },
                onConfirm = {},
                onDecline = {},
            )
        }

        composeRule.onNodeWithText("1. Tap the button below. Accessibility settings open.").assertIsDisplayed()
        composeRule.onNodeWithText("Open accessibility settings").performClick()

        assertTrue(opened)
    }

    @Test
    fun theConfirmationDialogReportsBothAnswers() {
        var approved = false
        var declined = false

        composeRule.setContent {
            HomeContent(
                state =
                    HomeUiState(
                        messages = listOf(ChatMessage(1, "tap Send", fromUser = true)),
                        accessibilityEnabled = true,
                        pendingConfirmation = PendingConfirmation(0, "This looks like a \"send\" action."),
                    ),
                onInputChange = {},
                onSend = {},
                onStop = {},
                onMicClick = {},
                onSuggestionSelected = {},
                onNewChat = {},
                onOpenSettings = {},
                onOpenAccessibilitySettings = {},
                onConfirm = { approved = true },
                onDecline = { declined = true },
            )
        }

        composeRule.onNodeWithText("This looks like a \"send\" action.").assertIsDisplayed()
        composeRule.onNodeWithText("Approve").performClick()
        assertTrue(approved)

        composeRule.onNodeWithText("Cancel").performClick()
        assertTrue(declined)
    }

    @Test
    fun stepLogRendersEveryStatus() {
        composeRule.setContent {
            HomeContent(
                state =
                    HomeUiState(
                        messages = listOf(ChatMessage(1, "open settings", fromUser = true)),
                        steps =
                            listOf(
                                StepEntry("Opened Settings", StepStatus.DONE),
                                StepEntry("Searched for \"battery\"", StepStatus.PENDING),
                                StepEntry("Tapped Send", StepStatus.FAILED),
                            ),
                        accessibilityEnabled = true,
                    ),
                onInputChange = {},
                onSend = {},
                onStop = {},
                onMicClick = {},
                onSuggestionSelected = {},
                onNewChat = {},
                onOpenSettings = {},
                onOpenAccessibilitySettings = {},
                onConfirm = {},
                onDecline = {},
            )
        }

        composeRule.onNodeWithText("Opened Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Searched for \"battery\"").assertIsDisplayed()
        composeRule.onNodeWithText("Tapped Send").assertIsDisplayed()
    }
}
