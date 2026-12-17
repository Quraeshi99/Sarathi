package com.quraeshi.sarathi.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.core.model.profile.AssistantProfile
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class UserProfileScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun profileFieldsAreShownAndEditsAreReported() {
        var name: String? = null
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                UserProfileScreen(
                    state =
                        UserProfileUiState(
                            loading = false,
                            profile =
                                AssistantProfile(
                                    userPreferredName = "Alex",
                                    userCity = "Pune",
                                    userLanguages = "Hindi, English",
                                    userAbout = "Works night shifts.",
                                ),
                        ),
                    onBack = {},
                    onPreferredNameChange = { value -> name = value },
                    onCityChange = {},
                    onLanguagesChange = {},
                    onAboutChange = {},
                    onSave = {},
                    snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.user_profile_name)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.user_profile_city)).assertIsDisplayed()
        composeRule.onNodeWithText("Alex").performTextReplacement("Sam")

        assertEquals("Sam", name)
    }

    @Test
    fun saveAndFailureStatesAreVisible() {
        var saved = false
        composeRule.setContent {
            SarathiTheme(dynamicColor = false) {
                UserProfileScreen(
                    state = UserProfileUiState(loading = false, failed = true),
                    onBack = {},
                    onPreferredNameChange = {},
                    onCityChange = {},
                    onLanguagesChange = {},
                    onAboutChange = {},
                    onSave = { saved = true },
                    snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.user_profile_failed)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.user_profile_save)).performClick()

        assertEquals(true, saved)
    }
}
