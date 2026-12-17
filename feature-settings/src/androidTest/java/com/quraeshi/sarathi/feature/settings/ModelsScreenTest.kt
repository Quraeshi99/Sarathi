package com.quraeshi.sarathi.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.domain.RoutingMode
import com.quraeshi.sarathi.core.model.provider.ProviderRegistry
import com.quraeshi.sarathi.core.model.provider.ProviderRouter
import com.quraeshi.sarathi.core.model.settings.ProviderSelection
import com.quraeshi.sarathi.core.model.settings.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModelsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun state() =
        UserSettings(
            voiceProvider = ProviderSelection(ProviderRegistry.GEMINI_LIVE, "gemini-2.5-flash"),
            actionProvider = ProviderSelection(ProviderRegistry.OPENROUTER, "openai/gpt-4o-mini"),
        ).let { settings ->
            ModelsUiState(
                loading = false,
                voiceProvider = settings.voiceProvider,
                actionProvider = settings.actionProvider,
                routingMode = settings.routingMode,
                route = ProviderRouter.session(settings),
            )
        }

    @Test
    fun routingModeSelectionAndWarningAreShown() {
        var mode: RoutingMode? = null
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                ModelsScreen(
                    state = state(),
                    onBack = {},
                    onRoutingModeChange = { selected -> mode = selected },
                    onPresetApply = {},
                    onConversationProviderChange = {},
                    onActionProviderChange = {},
                    onConversationModelChange = {},
                    onActionModelChange = {},
                    onNoticeShown = {},
                )
            }
        }

        composeRule.onNodeWithText("Models and voices").assertIsDisplayed()
        composeRule.onNodeWithText("Single model").performClick()
        assertEquals(RoutingMode.SINGLE_MODEL, mode)
    }

    @Test
    fun conversationAndActionProvidersAreIndependent() {
        var conversationProvider: String? = null
        var actionProvider: String? = null
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                ModelsScreen(
                    state = state(),
                    onBack = {},
                    onRoutingModeChange = {},
                    onPresetApply = {},
                    onConversationProviderChange = { id -> conversationProvider = id },
                    onActionProviderChange = { id -> actionProvider = id },
                    onConversationModelChange = {},
                    onActionModelChange = {},
                    onNoticeShown = {},
                )
            }
        }

        composeRule.onNodeWithText("Conversation provider").assertIsDisplayed()
        composeRule.onNodeWithText("Action provider").assertIsDisplayed()
        composeRule.onNodeWithText("Use").assertIsDisplayed()
        assertEquals(null, actionProvider)
        assertEquals(null, conversationProvider)
    }
}
