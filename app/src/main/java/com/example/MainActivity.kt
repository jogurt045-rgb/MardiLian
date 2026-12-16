package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.KlariOutputMode
import com.example.ai.KlariPreferencesStore
import com.example.ai.configureAppCheck
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.data.LocalGuestStore
import com.example.data.ProjectRepository
import com.example.model.ProjectData
import com.example.model.ProjectDimension
import com.example.ui.components.KlariAssistantSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HtmlGameEditorScreen
import com.example.ui.screens.PlayStageScreen
import com.example.ui.screens.Preview3DScreen
import com.example.ui.screens.ProjectStudioScreen
import com.example.ui.theme.DeepPlumBg
import com.example.ui.theme.PocketNextTheme
import com.example.viewmodel.PocketNextViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

sealed interface StudioRoute {
    data object Home : StudioRoute
    data class Edit2D(val projectId: String) : StudioRoute
    data class EditHtml(val projectId: String) : StudioRoute
    data class Play2D(val project: ProjectData) : StudioRoute
    data class Preview3D(val projectId: String) : StudioRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            PocketNextTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DeepPlumBg
                ) {
                    PocketNextApp()
                }
            }
        }
    }
}

@Composable
fun PocketNextApp() {
    val context = LocalContext.current
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    var isGuestMode by remember { mutableStateOf(LocalGuestStore.isGuestModeSaved(context)) }

    LaunchedEffect(user) {
        if (user != null && isGuestMode) {
            LocalGuestStore.setGuestModeSaved(context, false)
            isGuestMode = false
        }
    }

    when {
        user != null -> {
            key("auth_${user.uid}") {
                PocketNextStudioContent(
                    currentUserId = user.uid,
                    isGuestMode = false,
                    onExitGuestMode = {}
                )
            }
        }

        isGuestMode -> {
            key("guest_${LocalGuestStore.GUEST_UID}") {
                PocketNextStudioContent(
                    currentUserId = LocalGuestStore.GUEST_UID,
                    isGuestMode = true,
                    onExitGuestMode = {
                        LocalGuestStore.setGuestModeSaved(context, false)
                        isGuestMode = false
                    }
                )
            }
        }

        else -> {
            AuthScreen(
                onAuthSuccess = {
                    LocalGuestStore.setGuestModeSaved(context, false)
                    isGuestMode = false
                },
                onContinueAsGuest = {
                    LocalGuestStore.setGuestModeSaved(context, true)
                    isGuestMode = true
                }
            )
        }
    }
}

@Composable
private fun PocketNextStudioContent(
    currentUserId: String,
    isGuestMode: Boolean,
    onExitGuestMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: PocketNextViewModel = viewModel(
        key = "${if (isGuestMode) "guest" else "cloud"}_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                if (isGuestMode) {
                    PocketNextViewModel(
                        repository = null,
                        currentUserId = currentUserId,
                        isGuestMode = true,
                        guestStore = LocalGuestStore(app),
                        klariPrefs = KlariPreferencesStore(app)
                    )
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    PocketNextViewModel(
                        repository = ProjectRepository(db),
                        currentUserId = currentUserId,
                        isGuestMode = false,
                        klariPrefs = KlariPreferencesStore(app)
                    )
                }
            }
        }
    )

    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val communityGamesState by viewModel.communityGamesState.collectAsStateWithLifecycle()
    val likedGameIds by viewModel.likedGameIds.collectAsStateWithLifecycle()
    val publishState by viewModel.publishState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val klariConfig by viewModel.klariConfig.collectAsStateWithLifecycle()
    val klariMessages by viewModel.klariMessages.collectAsStateWithLifecycle()
    val klariModels by viewModel.klariModels.collectAsStateWithLifecycle()
    val klariModelsLoading by viewModel.klariModelsLoading.collectAsStateWithLifecycle()
    val klariThinking by viewModel.klariThinking.collectAsStateWithLifecycle()
    var route by remember { mutableStateOf<StudioRoute>(StudioRoute.Home) }
    var showKlariSheet by remember { mutableStateOf(false) }

    val triggerGoogleUpgrade: () -> Unit = {
        val cm = CredentialManager.create(context)
        onGoogleSignInClicked(
            context = context,
            credentialManager = cm,
            onAuthSuccess = {
                LocalGuestStore.setGuestModeSaved(context, false)
                route = StudioRoute.Home
            },
            onAuthError = { msg -> viewModel.postMessage(msg) },
            scope = scope
        )
    }

    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val activeKlariProject = when (val r = route) {
        is StudioRoute.Edit2D -> projects.firstOrNull { it.id == r.projectId }
        is StudioRoute.EditHtml -> projects.firstOrNull { it.id == r.projectId }
        is StudioRoute.Preview3D -> projects.firstOrNull { it.id == r.projectId }
        else -> null
    }

    when (val currentRoute = route) {
        is StudioRoute.Home -> {
            HomeScreen(
                projectsState = projectsState,
                communityGamesState = communityGamesState,
                likedGameIds = likedGameIds,
                publishState = publishState,
                statusMessage = statusMessage,
                currentUserId = currentUserId,
                isGuestMode = isGuestMode,
                viewModel = viewModel,
                onOpenProject = { project ->
                    route = when (project.dimensionEnum()) {
                        ProjectDimension.DIM_3D -> StudioRoute.Preview3D(project.id)
                        ProjectDimension.DIM_HTML -> StudioRoute.EditHtml(project.id)
                        ProjectDimension.DIM_2D -> StudioRoute.Edit2D(project.id)
                    }
                },
                onOpenKlari = { showKlariSheet = true },
                onSignInFromGuest = triggerGoogleUpgrade,
                onExitGuestMode = {
                    route = StudioRoute.Home
                    onExitGuestMode()
                },
                onSignedOut = { route = StudioRoute.Home }
            )
        }

        is StudioRoute.Edit2D -> {
            val activeProject = projects.firstOrNull { it.id == currentRoute.projectId }
            if (activeProject == null) {
                route = StudioRoute.Home
            } else {
                ProjectStudioScreen(
                    project = activeProject,
                    publishState = publishState,
                    isGuestMode = isGuestMode,
                    onSignInWithGoogle = triggerGoogleUpgrade,
                    onBack = { route = StudioRoute.Home },
                    onPlay = { working -> route = StudioRoute.Play2D(working) },
                    onSaveProject = { updated ->
                        viewModel.saveProjectChanges(
                            project = updated,
                            newName = updated.name,
                            newSprites = updated.sprites,
                            newStageColorHex = updated.stageColorHex
                        )
                    },
                    onPublishGame = { proj, title, desc ->
                        viewModel.moderateAndPublishGame(proj, title, desc)
                    },
                    onResetPublishState = { viewModel.resetPublishState() },
                    onFeedback = { msg -> viewModel.postMessage(msg) },
                    onOpenKlari = {
                        viewModel.setKlariOutputMode(KlariOutputMode.NEXTTROBAT)
                        showKlariSheet = true
                    }
                )
            }
        }

        is StudioRoute.EditHtml -> {
            val activeProject = projects.firstOrNull { it.id == currentRoute.projectId }
            if (activeProject == null) {
                route = StudioRoute.Home
            } else {
                HtmlGameEditorScreen(
                    project = activeProject,
                    publishState = publishState,
                    isGuestMode = isGuestMode,
                    onSignInWithGoogle = triggerGoogleUpgrade,
                    onBack = { route = StudioRoute.Home },
                    onSaveProject = { updated ->
                        viewModel.saveProjectChanges(
                            project = updated,
                            newName = updated.name,
                            newHtmlCode = updated.htmlCode
                        )
                    },
                    onPublishGame = { proj, title, desc ->
                        viewModel.moderateAndPublishGame(proj, title, desc)
                    },
                    onResetPublishState = { viewModel.resetPublishState() },
                    onFeedback = { msg -> viewModel.postMessage(msg) },
                    onOpenKlari = {
                        viewModel.setKlariOutputMode(KlariOutputMode.HTML)
                        showKlariSheet = true
                    }
                )
            }
        }

        is StudioRoute.Play2D -> {
            PlayStageScreen(
                project = currentRoute.project,
                onStopAndBack = {
                    val id = currentRoute.project.id
                    route = if (id.isNotBlank()) StudioRoute.Edit2D(id) else StudioRoute.Home
                }
            )
        }

        is StudioRoute.Preview3D -> {
            val activeProject = projects.firstOrNull { it.id == currentRoute.projectId }
            if (activeProject == null) {
                route = StudioRoute.Home
            } else {
                Preview3DScreen(
                    project = activeProject,
                    onBack = { route = StudioRoute.Home },
                    onCloneAs2D = {
                        viewModel.clone3DAs2D(activeProject) { newId ->
                            route = StudioRoute.Edit2D(newId)
                        }
                    },
                    onFeedback = { msg -> viewModel.postMessage(msg) }
                )
            }
        }
    }

    if (showKlariSheet) {
        KlariAssistantSheet(
            messages = klariMessages,
            isThinking = klariThinking,
            config = klariConfig,
            availableModels = klariModels,
            isLoadingModels = klariModelsLoading,
            activeProject = activeKlariProject,
            onDismiss = { showKlariSheet = false },
            onSendPrompt = { prompt -> viewModel.askKlari(prompt, activeKlariProject) },
            onClearChat = { viewModel.clearKlariChat() },
            onSetOutputMode = { mode -> viewModel.setKlariOutputMode(mode) },
            onRefreshModels = { viewModel.refreshKlariFreeModels() },
            onSaveSettings = { model, instruction, key ->
                viewModel.updateKlariSettings(model, instruction, key)
            },
            onApplyHtmlCode = { htmlCode ->
                val target = activeKlariProject
                if (target != null && target.dimensionEnum() == ProjectDimension.DIM_HTML) {
                    viewModel.saveProjectChanges(
                        project = target,
                        newHtmlCode = htmlCode
                    )
                    viewModel.postMessage("HTML код от Клари вставлен в «${target.name}»")
                    showKlariSheet = false
                } else {
                    showKlariSheet = false
                    viewModel.createProjectFromKlariHtml(htmlCode) { newId ->
                        route = StudioRoute.EditHtml(newId)
                    }
                }
            },
            onApplyNexttrobatProject = { parsed ->
                val target = activeKlariProject
                if (target != null && target.dimensionEnum() == ProjectDimension.DIM_2D) {
                    viewModel.saveProjectChanges(
                        project = target,
                        newSprites = parsed.sprites,
                        newStageColorHex = parsed.stageColorHex
                    )
                    viewModel.postMessage("Спрайты и блоки от Клари применены в «${target.name}»")
                    showKlariSheet = false
                } else {
                    showKlariSheet = false
                    viewModel.createProjectFromKlariNexttrobat(parsed) { newId ->
                        route = StudioRoute.Edit2D(newId)
                    }
                }
            },
            onFeedback = { msg -> viewModel.postMessage(msg) }
        )
    }
}
