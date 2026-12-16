package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("MardiLian", appName)
  }

  @Test
  fun `mainActivity renders auth, enters guest mode, browses community and exits`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("guest_mode_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Home").assertIsDisplayed()
    composeTestRule.onNodeWithText("New project 1").assertIsDisplayed()
    composeTestRule.onNodeWithText("Neon Catcher HTML5").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_community").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("community_vertical_pager").assertIsDisplayed()
    composeTestRule.onNodeWithTag("community_subtab_posts").performClick()
    composeTestRule.onNodeWithTag("community_posts_tab").assertIsDisplayed()
    composeTestRule.onNodeWithTag("community_subtab_chat").performClick()
    composeTestRule.onNodeWithTag("community_chat_tab").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_profile").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tiktok_creator_profile").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tiktok_creator_profile").performScrollToIndex(1)
    composeTestRule.onNodeWithTag("exit_guest_button").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("guest_mode_button").performScrollTo().assertIsDisplayed()
  }
}
