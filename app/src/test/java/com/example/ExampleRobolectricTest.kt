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
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Desi Climb", appName)
    }

    @Test
    fun `app launches and switches between tracks without crashing`() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.mainClock.advanceTimeBy(300)

        composeTestRule.onNodeWithTag("start_game_button").assertIsDisplayed().performClick()
        composeTestRule.mainClock.advanceTimeBy(300)

        // Verify all 3 tracks are selectable on TitleScreen
        composeTestRule.onNodeWithTag("title_map_gaon_sadak").assertIsDisplayed().performClick()
        composeTestRule.mainClock.advanceTimeBy(100)
        composeTestRule.onNodeWithTag("title_map_pahadi_ghaat").assertIsDisplayed().performClick()
        composeTestRule.mainClock.advanceTimeBy(100)
        composeTestRule.onNodeWithTag("title_map_himalayan_ridge").assertIsDisplayed().performClick()
        composeTestRule.mainClock.advanceTimeBy(100)

        // Tap PLAY -> Loading screen appears cleanly
        composeTestRule.onNodeWithTag("play_button").assertIsDisplayed().performClick()
        composeTestRule.mainClock.advanceTimeBy(200)
        composeTestRule.onNodeWithTag("loading_screen").assertIsDisplayed()
    }
}
