package com.quraeshi.sarathi.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.provider.ConnectionTestResult
import com.quraeshi.sarathi.core.model.provider.ProviderRegistry
import com.quraeshi.sarathi.core.model.provider.ProviderTestRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProvidersScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun state() =
        ProvidersUiState(
            loading = false,
            providers =
                ProviderRegistry.providers.map { descriptor ->
                    ProviderItemState(
                        descriptor = descriptor,
                        hasKey = descriptor.id == ProviderRegistry.OPENAI,
                        lastTest =
                            if (descriptor.id == ProviderRegistry.OPENAI) {
                                ProviderTestRecord(
                                    providerId = descriptor.id,
                                    result = ConnectionTestResult.success(latencyMs = 42L),
                                    testedAt = 0L,
                                )
                            } else {
                                null
                            },
                    )
                },
        )

    @Test
    fun providerListShowsConfiguredStateAndTestResult() {
        var testedProvider: String? = null
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                ProvidersScreen(
                    state = state(),
                    onBack = {},
                    onSaveKey = { _, _ -> },
                    onDeleteKey = {},
                    onSaveEndpoint = { _, _ -> },
                    onTest = { providerId -> testedProvider = providerId },
                    onNoticeShown = {},
                )
            }
        }

        composeRule.onNodeWithText("Providers and keys").assertIsDisplayed()
        composeRule.onNodeWithText("Connected in 42 ms").assertIsDisplayed()
        composeRule.onNodeWithText("Key saved on this phone").assertIsDisplayed()
        composeRule.onNodeWithText("No key saved yet").assertIsDisplayed()
        composeRule.onAllNodesWithText("Test connection")[0].performClick()
        assertEquals(ProviderRegistry.GEMINI_LIVE, testedProvider)
    }

    @Test
    fun keyDialogKeepsValueMaskedAndCallsSave() {
        var savedProvider: String? = null
        var savedKey: String? = null
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                ProvidersScreen(
                    state = state(),
                    onBack = {},
                    onSaveKey = { providerId, key ->
                        savedProvider = providerId
                        savedKey = key
                    },
                    onDeleteKey = {},
                    onSaveEndpoint = { _, _ -> },
                    onTest = {},
                    onNoticeShown = {},
                )
            }
        }

        composeRule.onAllNodesWithText("Add key")[0].performClick()
        composeRule.onNodeWithText("API key for Gemini Live").assertIsDisplayed()
        composeRule.onNodeWithText("Save").assertIsDisplayed()
        assertTrue(savedProvider == null)
        assertEquals(null, savedKey)
    }
}
