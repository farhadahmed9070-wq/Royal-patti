package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.RoyalPattiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 36], qualifiers = "w412dp-h915dp-xxhdpi")
class AuthScreenStartupTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `authScreen renders diagnostic error cleanly when Firebase is unconfigured`() {
        composeRule.setContent {
            RoyalPattiTheme {
                AuthScreen(
                    firebaseConfigured = false,
                    onAuthSuccess = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("ROYAL PATTI").assertExists().assertIsDisplayed()
        composeRule.onNodeWithText(
            "Firebase is not configured in this APK build",
            substring = true
        ).assertExists().performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button")
            .assertExists()
            .performScrollTo()
            .assertIsDisplayed()
    }
}
