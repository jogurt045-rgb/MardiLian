package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ai.KlariArtifact
import com.example.ai.KlariChatMessage
import com.example.ai.KlariCodeExtractor
import com.example.ai.KlariConfig
import com.example.ai.KlariOpenCodeService
import com.example.data.ProjectRepository
import com.example.model.ProjectTemplates
import com.example.ui.components.KlariAssistantSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HtmlGameEditorScreen
import com.example.ui.screens.ProjectStudioScreen
import com.example.ui.theme.PocketNextTheme
import com.example.viewmodel.PocketNextViewModel
import com.example.viewmodel.PublishUiState
import com.example.viewmodel.UiState
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    composeTestRule.onNodeWithTag("klari_cloud_fab").assertIsDisplayed()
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
    composeTestRule.onNodeWithTag("klari_cloud_fab").assertIsDisplayed()
  }

  @Test
  fun `htmlGameEditorScreen renders code editor and live preview toggle`() {
    val htmlProject = ProjectTemplates.createStarterHtmlProject("test_uid").copy(id = "html_1")
    composeTestRule.setContent {
      PocketNextTheme {
        HtmlGameEditorScreen(
          project = htmlProject,
          publishState = PublishUiState.Idle,
          onBack = {},
          onSaveProject = {},
          onPublishGame = { _, _, _ -> },
          onResetPublishState = {},
          onFeedback = {}
        )
      }
    }
    composeTestRule.onNodeWithTag("html_code_tab").assertIsDisplayed()
    composeTestRule.onNodeWithTag("klari_cloud_fab").assertIsDisplayed()
    composeTestRule.onNodeWithTag("html_preview_tab").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun `klariCodeExtractor parses both html and nexttrobat artifacts`() {
    val reply = """
      Вот обе версии игры:
      ```html
      <!doctype html><html><body><canvas id="c"></canvas></body></html>
      ```
      И .nexttrobat проект:
      ```json
      {"name":"Klari Runner","dimension":"2D","stageColorHex":4279898672,"sprites":[{"id":"s1","name":"Hero","shape":"ROCKET","colorHex":4281909240,"x":0,"y":0,"sizePercent":100,"rotationDeg":0,"visible":true,"blocks":[{"id":"b1","type":"WHEN_SCENE_STARTS","num1":0,"num2":0,"textValue":""}]}]}
      ```
    """.trimIndent()

    val artifacts = KlariCodeExtractor.extractArtifacts(reply, "u1")
    assertEquals(2, artifacts.size)
    assertTrue(artifacts[0] is KlariArtifact.HtmlGame)
    val nexttrobat = artifacts[1] as KlariArtifact.NexttrobatProject
    assertEquals("Klari Runner", nexttrobat.project.name)
    assertEquals(1, nexttrobat.project.sprites.size)
  }

  @Test
  fun `klariAssistantSheet opens settings and saves custom instruction and key`() {
    var savedInstruction = ""
    var savedKey = ""
    composeTestRule.setContent {
      PocketNextTheme {
        KlariAssistantSheet(
          messages = listOf(KlariChatMessage(id = "m1", isUser = false, text = "Привет от Клари!")),
          isThinking = false,
          config = KlariConfig(),
          availableModels = KlariOpenCodeService.DEFAULT_FREE_MODELS,
          isLoadingModels = false,
          activeProject = null,
          onDismiss = {},
          onSendPrompt = {},
          onClearChat = {},
          onSetOutputMode = {},
          onRefreshModels = {},
          onSaveSettings = { _, inst, key ->
            savedInstruction = inst
            savedKey = key
          },
          onApplyHtmlCode = {},
          onApplyNexttrobatProject = {},
          onFeedback = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("klari_assistant_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("klari_settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("klari_settings_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("klari_custom_instruction_input").performScrollTo().performTextInput("Пиши аркады")
    composeTestRule.onNodeWithTag("klari_api_key_input").performScrollTo().performTextInput("sk-test-123")
    composeTestRule.onNodeWithTag("klari_save_settings_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals("Пиши аркады", savedInstruction)
    assertEquals("sk-test-123", savedKey)
  }
}
