package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.signOut
import com.example.export.ProjectPackager
import com.example.model.CommunityGameData
import com.example.model.ProjectData
import com.example.model.ProjectDimension
import com.example.ui.components.BottomNavDock
import com.example.ui.components.ExportProjectSheet
import com.example.ui.components.MainNavTab
import com.example.ui.components.ProjectThumbnail
import com.example.ui.components.PublishGameSheet
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumBg
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.OutlinePurple
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite
import com.example.viewmodel.PocketNextViewModel
import com.example.viewmodel.PublishUiState
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun HomeScreen(
    projectsState: UiState<List<ProjectData>>,
    communityGamesState: UiState<List<CommunityGameData>>,
    likedGameIds: Set<String>,
    publishState: PublishUiState,
    statusMessage: String?,
    currentUserId: String,
    isGuestMode: Boolean = false,
    viewModel: PocketNextViewModel,
    onOpenProject: (ProjectData) -> Unit,
    onSignInFromGuest: () -> Unit = {},
    onExitGuestMode: () -> Unit = {},
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableStateOf(MainNavTab.HOME) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var exportTargetProject by remember { mutableStateOf<ProjectData?>(null) }
    var publishTargetProject by remember { mutableStateOf<ProjectData?>(null) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            snackbarHostState.showSnackbar(statusMessage)
            viewModel.clearStatusMessage()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val uid = if (isGuestMode) currentUserId else Firebase.auth.currentUser?.uid
            if (uid != null) {
                runCatching {
                    ProjectPackager.importNexttrobatFromUri(context, uri, uid)
                }.onSuccess { imported ->
                    viewModel.importProject(imported)
                }.onFailure { err ->
                    viewModel.postMessage("Import failed: ${err.localizedMessage}")
                }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 94.dp)
            )
        }
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(DeepPlumBg, DeepPlumDark)))
        ) {
            when (selectedTab) {
                MainNavTab.HOME -> HomeProjectsTab(
                    projectsState = projectsState,
                    onOpenProject = onOpenProject,
                    onPublishProject = { proj ->
                        viewModel.resetPublishState()
                        publishTargetProject = proj
                    },
                    onExportProject = { exportTargetProject = it },
                    onDeleteProject = { viewModel.deleteProject(it.id) }
                )

                MainNavTab.COMMUNITY -> CommunityFeedScreen(
                    gamesState = communityGamesState,
                    likedGameIds = likedGameIds,
                    currentUserId = currentUserId,
                    isGuestMode = isGuestMode,
                    onSignInClick = onSignInFromGuest,
                    onToggleLike = { viewModel.toggleLike(it) },
                    onRecordPlay = { viewModel.recordCommunityPlay(it) },
                    onRemixGame = { game ->
                        viewModel.remixCommunityGame(game) {
                            selectedTab = MainNavTab.HOME
                        }
                    },
                    onDeleteGame = { viewModel.deleteCommunityGame(it) }
                )

                MainNavTab.SETTINGS -> SettingsTabContent(
                    onImportNexttrobat = { importLauncher.launch(arrayOf("*/*")) }
                )

                MainNavTab.PROFILE -> ProfileTabContent(
                    projectsCount = (projectsState as? UiState.Success)?.data?.size ?: 0,
                    isGuestMode = isGuestMode,
                    onSignInWithGoogle = onSignInFromGuest,
                    onExitGuestMode = onExitGuestMode,
                    onSignOut = {
                        val cm = CredentialManager.create(context)
                        signOut(cm, scope, onSignedOut)
                    }
                )
            }

            // Floating bottom dock + scalloped '+' button matching user's reference image
            BottomNavDock(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                onAddProject = { showCreateSheet = true },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showCreateSheet) {
        CreateProjectSheet(
            onDismiss = { showCreateSheet = false },
            onCreate = { name, dim, thumb ->
                showCreateSheet = false
                viewModel.createProject(name, dim, thumb)
            }
        )
    }

    if (exportTargetProject != null) {
        ExportProjectSheet(
            project = exportTargetProject!!,
            onDismiss = { exportTargetProject = null },
            onFeedback = { msg -> viewModel.postMessage(msg) }
        )
    }

    if (publishTargetProject != null) {
        PublishGameSheet(
            project = publishTargetProject!!,
            publishState = publishState,
            isGuestMode = isGuestMode,
            onSignInWithGoogle = onSignInFromGuest,
            onDismiss = {
                publishTargetProject = null
                viewModel.resetPublishState()
            },
            onPublish = { title, desc ->
                viewModel.moderateAndPublishGame(publishTargetProject!!, title, desc)
            }
        )
    }
}

@Composable
private fun HomeProjectsTab(
    projectsState: UiState<List<ProjectData>>,
    onOpenProject: (ProjectData) -> Unit,
    onPublishProject: (ProjectData) -> Unit,
    onExportProject: (ProjectData) -> Unit,
    onDeleteProject: (ProjectData) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 640.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .statusBarsPadding()
        ) {
            // Centered "Home" title matching reference screenshot
            Text(
                text = "Home",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF7B5FA8),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 14.dp)
            )

            when (projectsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(projectsState.message, color = ErrorCoral, style = MaterialTheme.typography.bodyLarge)
                    }
                }

                is UiState.Success -> {
                    val projects = projectsState.data
                    if (projects.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("No projects yet", style = MaterialTheme.typography.titleLarge, color = TextWhite)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Tap + below to create a 2D game or 3D preview.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextLavender
                                )
                            }
                        }
                    } else if (isWide) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 120.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(projects, key = { it.id }) { project ->
                                ReferenceProjectCard(
                                    project = project,
                                    onPublish = { onPublishProject(project) },
                                    onEdit = { onOpenProject(project) },
                                    onExport = { onExportProject(project) },
                                    onDelete = { onDeleteProject(project) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(projects, key = { it.id }) { project ->
                                ReferenceProjectCard(
                                    project = project,
                                    onPublish = { onPublishProject(project) },
                                    onEdit = { onOpenProject(project) },
                                    onExport = { onExportProject(project) },
                                    onDelete = { onDeleteProject(project) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceProjectCard(
    project: ProjectData,
    onPublish: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = CardPurple,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .clickable(onClick = onEdit)
            .testTag("project_card_${project.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 16.dp)
        ) {
            // Top row inside card: project name + subtle dimension badge + overflow menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DeepPlumDark.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = project.dimension,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextLavender,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("project_menu_${project.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = TextLavender
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = SurfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("Export (.Nexttrobat / APK)", color = TextWhite) },
                            leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null, tint = AccentCyan) },
                            onClick = {
                                menuExpanded = false
                                onExport()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete project", color = ErrorCoral) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = ErrorCoral) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Main row matching reference image: White/framed project icon left, Globe & Pencil circle buttons right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(4.dp)
                ) {
                    ProjectThumbnail(
                        thumbnailKey = project.thumbnailKey,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    // Globe button: Publish to Community (with AI moderation)
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF9A7CE8))
                            .clickable(onClick = onPublish)
                            .testTag("publish_button_${project.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = "Publish to community",
                            tint = DeepPlumDark,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    // Pencil button: Open Project Editor
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF9A7CE8))
                            .clickable(onClick = onEdit)
                            .testTag("edit_button_${project.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit project",
                            tint = DeepPlumDark,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTabContent(
    onImportNexttrobat: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
            color = Color(0xFF7B5FA8),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = SurfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Project Files (.Nexttrobat)", style = MaterialTheme.typography.titleLarge, color = TextWhite)
                Text(
                    text = "Import any .Nexttrobat project archive into your cloud studio or export projects via each card menu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextLavender
                )
                Button(
                    onClick = onImportNexttrobat,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("import_nexttrobat_button")
                ) {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Import .Nexttrobat File", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = SurfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = AccentMint, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("AI Safety Moderation Active", style = MaterialTheme.typography.titleMedium, color = TextWhite)
                    Text(
                        text = "Every game submitted to the Community Feed is checked for 18+, profanity, and harassment before going live.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextLavender
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileTabContent(
    projectsCount: Int,
    isGuestMode: Boolean,
    onSignInWithGoogle: () -> Unit,
    onExitGuestMode: () -> Unit,
    onSignOut: () -> Unit
) {
    val user = if (isGuestMode) null else Firebase.auth.currentUser
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Profile",
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
            color = Color(0xFF7B5FA8),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SurfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(CardPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = if (isGuestMode) {
                                "Guest Creator"
                            } else {
                                user?.displayName?.ifBlank { null } ?: "Pocket Next Creator"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextWhite
                        )
                        Text(
                            text = if (isGuestMode) {
                                "Offline local mode"
                            } else {
                                user?.email ?: "Signed in with Google"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextLavender
                        )
                    }
                }

                Text(
                    text = if (isGuestMode) "Local Projects: $projectsCount" else "Cloud Projects: $projectsCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentCyan
                )

                if (isGuestMode) {
                    Button(
                        onClick = onSignInWithGoogle,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("profile_google_sign_in_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text("Sign in with Google", style = MaterialTheme.typography.titleMedium)
                    }

                    OutlinedButton(
                        onClick = onExitGuestMode,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("exit_guest_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = TextLavender)
                        Spacer(Modifier.width(10.dp))
                        Text("Exit Guest Mode", color = TextWhite, style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = ErrorCoral)
                        Spacer(Modifier.width(10.dp))
                        Text("Sign Out", color = ErrorCoral, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateProjectSheet(
    onDismiss: () -> Unit,
    onCreate: (String, ProjectDimension, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedDim by remember { mutableStateOf(ProjectDimension.DIM_2D) }
    var selectedThumb by remember { mutableStateOf("seal") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedThumb = uri.toString()
        }
    }

    val presetThumbs = listOf(
        "seal" to "Seal",
        "rocket" to "Rocket",
        "star" to "Star",
        "gem" to "Gem",
        "guinea_pig" to "Mascot",
        "cube" to "3D Cube"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        contentColor = TextWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Create New Project", style = MaterialTheme.typography.headlineMedium, color = TextWhite)

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 60) name = it },
                label = { Text("Project name") },
                placeholder = { Text("My Awesome Game") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite,
                    focusedLabelColor = AccentCyan,
                    unfocusedLabelColor = TextLavender
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_project_name_input")
            )

            Text("Project Engine", style = MaterialTheme.typography.titleMedium, color = TextWhite)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DimensionChoiceChip(
                    title = "2D",
                    subtitle = "Full Studio (v1)",
                    selected = selectedDim == ProjectDimension.DIM_2D,
                    onClick = { selectedDim = ProjectDimension.DIM_2D },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("select_2d_button")
                )
                DimensionChoiceChip(
                    title = "3D",
                    subtitle = "v2 Preview",
                    selected = selectedDim == ProjectDimension.DIM_3D,
                    onClick = {
                        selectedDim = ProjectDimension.DIM_3D
                        if (selectedThumb == "seal") selectedThumb = "cube"
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("select_3d_button")
                )
            }

            if (selectedDim == ProjectDimension.DIM_3D) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceContainerHigh, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = AccentCyan)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "In v1, full visual coding is available for 2D. 3D projects open an interactive 3D viewport preview.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextLavender
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Thumbnail", style = MaterialTheme.typography.titleMedium, color = TextWhite)
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery", color = TextWhite)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                presetThumbs.forEach { (key, _) ->
                    val isSelected = selectedThumb == key
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) AccentCyan else OutlinePurple,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedThumb = key }
                    ) {
                        ProjectThumbnail(thumbnailKey = key, modifier = Modifier.fillMaxSize())
                    }
                }
            }

            Button(
                onClick = {
                    val finalName = name.trim().ifBlank {
                        if (selectedDim == ProjectDimension.DIM_2D) "New 2D Game" else "New 3D Scene"
                    }
                    onCreate(finalName, selectedDim, selectedThumb)
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_create_project")
            ) {
                Text("Create ${selectedDim.label} Project", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun DimensionChoiceChip(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) CardPurple else SurfaceContainerHigh,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) AccentCyan else OutlinePurple.copy(alpha = 0.4f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = TextWhite)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = if (selected) TextWhite else TextLavender)
        }
    }
}
