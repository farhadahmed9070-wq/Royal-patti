package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.ensureFirebaseInitialized
import com.example.data.repository.resolveDefaultWebClientId
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.RoyalPattiTheme
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
    fun `firebase and default_web_client_id are configured in debug build`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertTrue(ensureFirebaseInitialized(context))
        val clientId = resolveDefaultWebClientId(context)
        assertNotNull(clientId)
        assertTrue(clientId!!.endsWith(".apps.googleusercontent.com"))
    }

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
