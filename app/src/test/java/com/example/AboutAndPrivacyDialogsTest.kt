package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.model.ThemeMode
import com.example.ui.screens.AboutClassWakeDialog
import com.example.ui.screens.CLASSWAKE_GITHUB_ISSUES_URL
import com.example.ui.screens.PrivacyPolicyDialog
import com.example.ui.theme.ClassWakeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
class AboutAndPrivacyDialogsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `about dialog shows dynamic version 0_1_0 licenses and feedback action on small screen dark mode`() {
        assertEquals("0.1.0", BuildConfig.VERSION_NAME)
        assertTrue(CLASSWAKE_GITHUB_ISSUES_URL.startsWith("https://github.com/htphuc-dev/classwake-android/issues"))

        var feedbackClicks = 0
        var dismissed = false

        composeTestRule.setContent {
            ClassWakeTheme(themeMode = ThemeMode.DARK) {
                AboutClassWakeDialog(
                    versionName = BuildConfig.VERSION_NAME,
                    onOpenFeedback = { feedbackClicks++ },
                    onDismiss = { dismissed = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("ClassWake").assertIsDisplayed()
        composeTestRule.onNodeWithText("0.1.0", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("1.2", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("about_dialog_scroll").assertIsDisplayed()

        // Scrollable feedback button works on a 320x568dp screen
        composeTestRule.onNodeWithTag("about_feedback_button").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, feedbackClicks)

        // Open-source & SDK licenses are present when scrolling
        composeTestRule.onNodeWithText("MIT", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("SIL Open Font License 1.1", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Be Vietnam Pro", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("JetBrains Mono", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Apache License 2.0", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("ML Kit", substring = true).performScrollTo().assertIsDisplayed()
        assertEquals(false, dismissed)
    }

    @Test
    fun `privacy dialog displays honest disclosures and feedback button in dark mode on small screen`() {
        var feedbackClicks = 0

        composeTestRule.setContent {
            ClassWakeTheme(themeMode = ThemeMode.DARK) {
                PrivacyPolicyDialog(
                    onOpenFeedback = { feedbackClicks++ },
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("privacy_dialog_scroll").assertIsDisplayed()
        composeTestRule.onNodeWithText("classwake_local.db, version 3", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("performance and API-usage", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("allowBackup=\"true\"", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("POST_NOTIFICATIONS", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("RECEIVE_BOOT_COMPLETED", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("INTERNET", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("privacy_feedback_button").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, feedbackClicks)
    }
}
