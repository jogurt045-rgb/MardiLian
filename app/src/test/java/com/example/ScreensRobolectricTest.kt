package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.ProjectRepository
import com.example.model.ProjectTemplates
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProjectStudioScreen
import com.example.ui.theme.PocketNextTheme
import com.example.viewmodel.PocketNextViewModel
import com.example.viewmodel.PublishUiState
import com.example.viewmodel.UiState
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScreensRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
  }

  @Test
  fun `homeScreen renders projects and tabs cleanly`() {
    val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    val vm = PocketNextViewModel(ProjectRepository(db), "test_uid")
    val p2d = ProjectTemplates.createStarter2DProject("test_uid").copy(id = "p1")
    val showcase = ProjectTemplates.createCommunityShowcaseGames("test_uid", "Tester")
      .mapIndexed { idx, g -> g.copy(id = "g_$idx") }

    composeTestRule.setContent {
      PocketNextTheme {
        HomeScreen(
          projectsState = UiState.Success(listOf(p2d)),
          communityGamesState = UiState.Success(showcase),
          likedGameIds = emptySet(),
          publishState = PublishUiState.Idle,
          statusMessage = null,
          currentUserId = "test_uid",
          viewModel = vm,
          onOpenProject = {},
          onSignedOut = {}
        )
      }
    }

    composeTestRule.onNodeWithText("Home").assertIsDisplayed()
    composeTestRule.onNodeWithTag("project_card_p1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("add_project_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_community").performClick()
    composeTestRule.onNodeWithTag("community_vertical_pager").assertIsDisplayed()
  }

  @Test
  fun `projectStudioScreen renders stage and sprite buttons`() {
    val starter = ProjectTemplates.createStarter2DProject("test_uid")
    composeTestRule.setContent {
      PocketNextTheme {
        ProjectStudioScreen(
          project = starter,
          publishState = PublishUiState.Idle,
          onBack = {},
          onPlay = {},
          onSaveProject = {},
          onPublishGame = { _, _, _ -> },
          onResetPublishState = {},
          onFeedback = {}
        )
      }
    }
    composeTestRule.onNodeWithTag("studio_stage_box").assertIsDisplayed()
    composeTestRule.onNodeWithTag("studio_stop_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("studio_play_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sprite_look_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sprite_code_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sprite_look_edit_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("add_sprite_button").assertIsDisplayed()
  }
}
