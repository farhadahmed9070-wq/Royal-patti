package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 36], qualifiers = "w412dp-h915dp-xxhdpi")
class MainActivityStartupTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `mainActivity launches cleanly on Android 11 and newer`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ROYAL PATTI").assertExists().assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button")
            .assertExists()
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `mainActivity survives configuration recreation without crashing`() {
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ROYAL PATTI").assertExists().assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button")
            .assertExists()
            .performScrollTo()
            .assertIsDisplayed()
    }
}
