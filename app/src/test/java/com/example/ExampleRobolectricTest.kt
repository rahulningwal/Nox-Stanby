package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app metadata matches Nox Stanby`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Nox Stanby", context.getString(R.string.app_name))
        assertEquals("com.noxstanby.app", context.packageName)
    }

    @Test
    fun `home renders standby preview and switches between tabs`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("enable_standby_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("standby_live_preview").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_customize").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("customize_tab_widgets").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("enable_standby_button").assertIsDisplayed()
    }
}
