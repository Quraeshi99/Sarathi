package com.quraeshi.sarathi.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun settingsShellListsEverySectionAndOpensIdentity() {
        var selected: SettingsSection? = null
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                SettingsScreen(onSectionSelected = { selected = it })
            }
        }

        composeRule
            .onNodeWithText(context.getString(R.string.settings_section_providers))
            .assertIsDisplayed()
        composeRule
            .onNodeWithText(context.getString(R.string.settings_section_about))
            .assertIsDisplayed()

        composeRule
            .onNodeWithText(context.getString(R.string.settings_section_identity))
            .performClick()

        assertEquals(SettingsSection.ASSISTANT_IDENTITY, selected)
    }
}
