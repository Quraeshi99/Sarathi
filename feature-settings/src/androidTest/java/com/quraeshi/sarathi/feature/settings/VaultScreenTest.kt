package com.quraeshi.sarathi.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.vault.CredentialEntry
import com.quraeshi.sarathi.core.model.vault.CredentialTargetType
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VaultScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun lockedVaultShowsSecurityNoteAndLockoutState() {
        var unlockRequested = false
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                VaultScreen(
                    state = VaultUiState(loading = false, locked = true),
                    onBack = {},
                    onRequestUnlock = { unlockRequested = true },
                    onLock = {},
                    onSaveEntry = { _, _, _, _, _, _ -> },
                    onDeleteRequested = {},
                    onDeleteConfirmed = {},
                    onDeleteCancelled = {},
                    onClearAllRequested = {},
                    onClearAllConfirmed = {},
                    onClearAllCancelled = {},
                    onNoticeShown = {},
                )
            }
        }

        composeRule.onNodeWithText("Credential vault").assertIsDisplayed()
        composeRule.onNodeWithText("Vault locked").assertIsDisplayed()
        composeRule.onNodeWithText("Unlock vault").assertIsDisplayed()
        composeRule.onNodeWithText("Unlock vault").performClick()
        assertTrue(unlockRequested)
    }

    @Test
    fun unlockedVaultListsEntriesWithoutSecretsAndConfirmsClearAll() {
        var clearRequested = false
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                VaultScreen(
                    state =
                        VaultUiState(
                            loading = false,
                            locked = false,
                            entries =
                                listOf(
                                    CredentialEntry("bank", "Bank", CredentialTargetType.APP, "com.example.bank"),
                                    CredentialEntry("shop", "Shop", CredentialTargetType.WEBSITE, "example.com"),
                                ),
                        ),
                    onBack = {},
                    onRequestUnlock = {},
                    onLock = {},
                    onSaveEntry = { _, _, _, _, _, _ -> },
                    onDeleteRequested = {},
                    onDeleteConfirmed = {},
                    onDeleteCancelled = {},
                    onClearAllRequested = { clearRequested = true },
                    onClearAllConfirmed = {},
                    onClearAllCancelled = {},
                    onNoticeShown = {},
                )
            }
        }

        composeRule.onNodeWithText("Bank").assertIsDisplayed()
        composeRule.onNodeWithText("App: com.example.bank").assertIsDisplayed()
        composeRule.onNodeWithText("Website: example.com").assertIsDisplayed()
        composeRule.onNodeWithText("Clear all").performClick()
        assertTrue(clearRequested)
    }
}
