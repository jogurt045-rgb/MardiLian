package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.GameRuntime
import com.example.model.ChatMessageData
import com.example.model.CommunityGameData
import com.example.model.CommunityPostData
import com.example.model.CreatorProfileData
import com.example.model.PostCommentData
import com.example.model.ProjectDimension
import com.example.ui.components.CommunityLoungeChatTab
import com.example.ui.components.CommunityPostsTab
import com.example.ui.components.HtmlGamePlayer
import com.example.ui.components.PostCommentsSheet
import com.example.ui.components.ProjectThumbnail
import com.example.ui.components.StageControlsOverlay
import com.example.ui.components.TikTokCreatorProfileView
import com.example.ui.components.drawSpriteVisual
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumBg
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoogleSansFontFamily
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite
import com.example.util.rememberSpriteImageBitmap
import com.example.viewmodel.UiState
import kotlin.math.hypot
import kotlin.random.Random

private enum class CommunitySubTab(val label: String) {
    GAMES("Games"),
    POSTS("Posts"),
    CHAT("Chat")
}

private data class AuthorSheetTarget(
    val userId: String,
    val displayName: String,
    val avatarKey: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityFeedScreen(
    gamesState: UiState<List<CommunityGameData>>,
    postsState: UiState<List<CommunityPostData>>,
    chatState: UiState<List<ChatMessageData>>,
    creatorProfiles: List<CreatorProfileData>,
    likedGameIds: Set<String>,
    likedPostIds: Set<String>,
    followingIds: Set<String>,
    activePostComments: List<PostCommentData>,
    socialActionBusy: Boolean,
    currentUserId: String,
    isGuestMode: Boolean = false,
    onSignInClick: () -> Unit = {},
    onToggleLike: (gameId: String, authorId: String) -> Unit,
    onRecordPlay: (String) -> Unit,
    onRemixGame: (CommunityGameData) -> Unit,
    onDeleteGame: (String) -> Unit,
    onToggleFollow: (targetUserId: String) -> Unit,
    onTogglePostLike: (String) -> Unit,
    onDeletePost: (String) -> Unit,
    onCreatePost: (text: String, attachedGame: CommunityGameData?, onDone: () -> Unit) -> Unit,
    onOpenComments: (String?) -> Unit,
    onAddComment: (postId: String, text: String, onDone: () -> Unit) -> Unit,
    onSendChat: (text: String, replyTo: String, onDone: () -> Unit) -> Unit,
    onDeleteChat: (String) -> Unit
) {
    var activeSubTab by remember { mutableStateOf(CommunitySubTab.GAMES) }
    var inspectedAuthor by remember { mutableStateOf<AuthorSheetTarget?>(null) }
    var activeCommentPost by remember { mutableStateOf<CommunityPostData?>(null) }
    var standalonePlayGame by remember { mutableStateOf<CommunityGameData?>(null) }

    val allGames = (gamesState as? UiState.Success)?.data.orEmpty()
    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepPlumBg, DeepPlumDark)))
    ) {
        when (activeSubTab) {
            CommunitySubTab.GAMES -> {
                when (gamesState) {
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
                            Text(gamesState.message, color = ErrorCoral, style = MaterialTheme.typography.bodyLarge)
                        }
                    }

                    is UiState.Success -> {
                        val games = gamesState.data
                        if (games.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No community games yet. Tap the Globe icon on any project to publish!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextLavender
                                )
                            }
                        } else {
                            val pagerState = rememberPagerState(pageCount = { games.size })
                            var interactiveHtmlLocked by remember { mutableStateOf(false) }
                            val currentGame = games.getOrNull(pagerState.currentPage)
                            val disablePagerScroll =
                                interactiveHtmlLocked && currentGame?.dimensionEnum() == ProjectDimension.DIM_HTML

                            VerticalPager(
                                state = pagerState,
                                userScrollEnabled = !disablePagerScroll,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("community_vertical_pager")
                            ) { page ->
                                val game = games[page]
                                val isActivePage = pagerState.currentPage == page
                                val authorProf = creatorProfiles.firstOrNull { it.userId == game.authorId }
                                CommunityGamePage(
                                    game = game,
                                    isActive = isActivePage,
                                    isLiked = game.id in likedGameIds,
                                    isFollowingAuthor = game.authorId in followingIds,
                                    isAuthor = !isGuestMode && game.authorId == currentUserId,
                                    authorAvatarKey = authorProf?.avatarKey ?: game.thumbnailKey,
                                    htmlInteractiveLocked = interactiveHtmlLocked,
                                    onToggleHtmlLock = { interactiveHtmlLocked = !interactiveHtmlLocked },
                                    onToggleLike = { onToggleLike(game.id, game.authorId) },
                                    onRecordPlay = { onRecordPlay(game.id) },
                                    onRemix = { onRemixGame(game) },
                                    onDelete = { onDeleteGame(game.id) },
                                    onOpenAuthor = {
                                        inspectedAuthor = AuthorSheetTarget(
                                            userId = game.authorId,
                                            displayName = authorProf?.displayName ?: game.authorName,
                                            avatarKey = authorProf?.avatarKey ?: game.thumbnailKey
                                        )
                                    },
                                    onFollowAuthor = {
                                        if (isGuestMode) onSignInClick() else onToggleFollow(game.authorId)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            CommunitySubTab.POSTS -> {
                CommunityPostsTab(
                    postsState = postsState,
                    games = allGames,
                    likedPostIds = likedPostIds,
                    currentUserId = currentUserId,
                    isGuestMode = isGuestMode,
                    isBusy = socialActionBusy,
                    onSignInClick = onSignInClick,
                    onOpenAuthor = { uid, name, avatar ->
                        inspectedAuthor = AuthorSheetTarget(uid, name, avatar)
                    },
                    onTogglePostLike = onTogglePostLike,
                    onOpenComments = { post ->
                        activeCommentPost = post
                        onOpenComments(post.id)
                    },
                    onPlayAttachedGame = { game -> standalonePlayGame = game },
                    onDeletePost = onDeletePost,
                    onCreatePost = onCreatePost
                )
            }

            CommunitySubTab.CHAT -> {
                CommunityLoungeChatTab(
                    chatState = chatState,
                    currentUserId = currentUserId,
                    isGuestMode = isGuestMode,
                    isBusy = socialActionBusy,
                    onSignInClick = onSignInClick,
                    onOpenAuthor = { uid, name, avatar ->
                        inspectedAuthor = AuthorSheetTarget(uid, name, avatar)
                    },
                    onSendMessage = onSendChat,
                    onDeleteMessage = onDeleteChat
                )
            }
        }

        // Top Floating Community Switcher: Games | Posts | Chat
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SurfaceElevated.copy(alpha = 0.90f),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CommunitySubTab.entries.forEach { tab ->
                        val selected = activeSubTab == tab
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) CardPurple else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { activeSubTab = tab }
                                .testTag("community_subtab_${tab.name.lowercase()}")
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else TextLavender,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (isGuestMode) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceElevated.copy(alpha = 0.90f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onSignInClick)
                        .testTag("community_guest_signin_banner")
                ) {
                    Text(
                        text = "Offline Showcase • Tap to Sign in with Google",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }

    if (inspectedAuthor != null) {
        val target = inspectedAuthor!!
        val existingProfile = creatorProfiles.firstOrNull { it.userId == target.userId }
            ?: CreatorProfileData(
                id = target.userId,
                userId = target.userId,
                displayName = target.displayName,
                handle = CreatorProfileData.sanitizeHandle(target.displayName, target.userId),
                bio = "MardiLian Creator",
                avatarKey = target.avatarKey
            )
        val authorGames = allGames.filter { it.authorId == target.userId }
        val authorPosts = allPosts.filter { it.authorId == target.userId }

        ModalBottomSheet(
            onDismissRequest = { inspectedAuthor = null },
            containerColor = DeepPlumBg,
            contentColor = TextWhite
        ) {
            Box(modifier = Modifier.fillMaxHeight(0.84f)) {
                TikTokCreatorProfileView(
                    profile = existingProfile,
                    creatorGames = authorGames,
                    creatorPosts = authorPosts,
                    localProjectsCount = null,
                    isOwnProfile = !isGuestMode && target.userId == currentUserId,
                    isGuestMode = isGuestMode,
                    isFollowing = target.userId in followingIds,
                    onToggleFollow = {
                        if (isGuestMode) onSignInClick() else onToggleFollow(target.userId)
                    },
                    onEditProfile = { inspectedAuthor = null },
                    onPlayGame = { game ->
                        inspectedAuthor = null
                        standalonePlayGame = game
                    },
                    bottomPadding = 32.dp
                )
            }
        }
    }

    if (activeCommentPost != null) {
        val post = activeCommentPost!!
        PostCommentsSheet(
            post = post,
            comments = activePostComments,
            isGuestMode = isGuestMode,
            isBusy = socialActionBusy,
            onSignInClick = onSignInClick,
            onAddComment = { text, onDone -> onAddComment(post.id, text, onDone) },
            onDismiss = {
                activeCommentPost = null
                onOpenComments(null)
            }
        )
    }

    if (standalonePlayGame != null) {
        val game = standalonePlayGame!!
        Dialog(
            onDismissRequest = { standalonePlayGame = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(game.stageColorHex))
            ) {
                CommunityGameStageContent(
                    game = game,
                    isActive = true,
                    htmlInteractive = true,
                    reloadToken = 0,
                    onRecordPlay = { onRecordPlay(game.id) }
                )
                IconButton(
                    onClick = { standalonePlayGame = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated.copy(alpha = 0.9f))
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close game", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun CommunityGamePage(
    game: CommunityGameData,
    isActive: Boolean,
    isLiked: Boolean,
    isFollowingAuthor: Boolean,
    isAuthor: Boolean,
    authorAvatarKey: String,
    htmlInteractiveLocked: Boolean,
    onToggleHtmlLock: () -> Unit,
    onToggleLike: () -> Unit,
    onRecordPlay: () -> Unit,
    onRemix: () -> Unit,
    onDelete: () -> Unit,
    onOpenAuthor: () -> Unit,
    onFollowAuthor: () -> Unit
) {
    var reloadToken by remember(game.id) { mutableIntStateOf(0) }
    val isHtml = game.dimensionEnum() == ProjectDimension.DIM_HTML

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(game.stageColorHex))
    ) {
        CommunityGameStageContent(
            game = game,
            isActive = isActive,
            htmlInteractive = !isHtml || htmlInteractiveLocked,
            reloadToken = reloadToken,
            onRecordPlay = onRecordPlay
        )

        // Secondary HUD pill below top switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 62.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceElevated.copy(alpha = 0.84f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = AccentMint, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "AI Safe • ${game.dimension}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextWhite
                    )
                }
            }

            if (isHtml) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (htmlInteractiveLocked) AccentMint else SurfaceElevated.copy(alpha = 0.88f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleHtmlLock)
                        .testTag("toggle_html_play_lock")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (htmlInteractiveLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (htmlInteractiveLocked) DeepPlumDark else AccentCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (htmlInteractiveLocked) "Playing HTML (Tap to Swipe)" else "Tap to Play HTML",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (htmlInteractiveLocked) DeepPlumDark else TextWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceElevated.copy(alpha = 0.82f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.SwipeVertical, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Swipe", style = MaterialTheme.typography.labelSmall, color = TextLavender)
                    }
                }
            }
        }

        // Bottom overlay: TikTok-style Creator & Game Details (left) + Action Rail (right)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 14.dp, bottom = 112.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardPurple.copy(alpha = 0.92f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenAuthor)
                ) {
                    Text(
                        text = "@${game.authorName} • ${game.dimension}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = game.name,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (game.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = game.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextLavender,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${game.playsCount} plays • ${if (isHtml) "HTML5 Interactive" else "Tap screen to play"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentCyan
                )
            }

            // Right TikTok vertical action rail
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Creator Avatar + Follow '+' badge
                Box(modifier = Modifier.size(54.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.TopCenter)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, Color.White, CircleShape)
                            .clickable(onClick = onOpenAuthor)
                            .padding(2.dp)
                    ) {
                        ProjectThumbnail(
                            thumbnailKey = authorAvatarKey,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                    if (!isAuthor && !isFollowingAuthor) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.BottomCenter)
                                .clip(CircleShape)
                                .background(Color(0xFFF43F5E))
                                .clickable(onClick = onFollowAuthor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Follow creator", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                FeedActionButton(
                    icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = "${game.likesCount}",
                    tint = if (isLiked) Color(0xFFF43F5E) else Color.White,
                    tag = "like_game_${game.id}",
                    onClick = onToggleLike
                )
                FeedActionButton(
                    icon = Icons.Rounded.Refresh,
                    label = "Restart",
                    tint = Color.White,
                    tag = "restart_feed_game",
                    onClick = { reloadToken++ }
                )
                FeedActionButton(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Remix",
                    tint = AccentCyan,
                    tag = "remix_game_${game.id}",
                    onClick = onRemix
                )
                if (isAuthor) {
                    FeedActionButton(
                        icon = Icons.Rounded.Delete,
                        label = "Delete",
                        tint = ErrorCoral,
                        tag = "delete_feed_game_${game.id}",
                        onClick = onDelete
                    )
                }
            }
        }
    }
}

@Composable
private fun CommunityGameStageContent(
    game: CommunityGameData,
    isActive: Boolean,
    htmlInteractive: Boolean,
    reloadToken: Int,
    onRecordPlay: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val runtime = remember(game.id) { GameRuntime(scope) }
    val stageState by runtime.state.collectAsStateWithLifecycle()
    val textMeasurer = rememberTextMeasurer()

    LaunchedEffect(isActive, game.id, reloadToken) {
        if (isActive) {
            if (game.dimensionEnum() == ProjectDimension.DIM_2D) {
                runtime.start(game.toProjectData())
            }
            if (reloadToken == 0) {
                onRecordPlay()
            }
        } else {
            runtime.stop()
        }
    }

    DisposableEffect(game.id) {
        onDispose { runtime.stop() }
    }

    when (game.dimensionEnum()) {
        ProjectDimension.DIM_HTML -> {
            HtmlGamePlayer(
                htmlCode = game.htmlCode,
                reloadToken = reloadToken,
                interactive = htmlInteractive && isActive,
                modifier = Modifier.fillMaxSize()
            )
        }

        ProjectDimension.DIM_3D -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(96.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("3D Showcase Preview", color = TextWhite, style = MaterialTheme.typography.titleLarge)
                }
            }
        }

        ProjectDimension.DIM_2D -> {
            val spriteBitmaps = game.sprites.associate { spr ->
                spr.id to rememberSpriteImageBitmap(spr.imageUri)
            }
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(game.id, stageState.sprites.size) {
                            detectTapGestures { tapOffset ->
                                val halfW = size.width / 2f
                                val halfH = size.height / 2f
                                val scale = minOf(halfW, halfH) / 100f

                                val hitSprite = stageState.sprites.asReversed().firstOrNull { spr ->
                                    if (!spr.visible) return@firstOrNull false
                                    val sx = halfW + spr.x * scale
                                    val sy = halfH - spr.y * scale
                                    val hitRadius = (28f * (spr.sizePercent / 100f)).coerceAtLeast(24f) *
                                        (scale / 3f).coerceAtLeast(1.2f)
                                    hypot(tapOffset.x - sx, tapOffset.y - sy) <= hitRadius * 1.45f
                                }
                                if (hitSprite != null) {
                                    runtime.onSpriteTapped(hitSprite.id)
                                }
                                runtime.onScreenTapped()
                            }
                        }
                ) {
                    val shakeDx = if (stageState.shakeIntensity > 0.2f) {
                        (Random.nextFloat() * 2f - 1f) * stageState.shakeIntensity * 2.2f
                    } else 0f
                    val shakeDy = if (stageState.shakeIntensity > 0.2f) {
                        (Random.nextFloat() * 2f - 1f) * stageState.shakeIntensity * 2.2f
                    } else 0f

                    translate(left = shakeDx, top = shakeDy) {
                        val halfW = size.width / 2f
                        val halfH = size.height / 2f
                        val unitScale = minOf(halfW, halfH) / 100f

                        val gridColor = Color.White.copy(alpha = 0.05f)
                        for (step in -80..80 step 40) {
                            val gx = halfW + step * unitScale
                            val gy = halfH - step * unitScale
                            drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), 1.5f)
                            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), 1.5f)
                        }

                        stageState.particles.forEach { p ->
                            val px = halfW + p.x * unitScale
                            val py = halfH - p.y * unitScale
                            drawCircle(
                                color = Color(p.colorHex).copy(alpha = p.life.coerceIn(0f, 1f)),
                                radius = (6f * unitScale / 3f).coerceAtLeast(4f) * p.life,
                                center = Offset(px, py)
                            )
                        }

                        stageState.sprites.forEach { sprite ->
                            if (!sprite.visible) return@forEach
                            val sx = halfW + sprite.x * unitScale
                            val sy = halfH - sprite.y * unitScale
                            val radius = (18f * unitScale * (sprite.sizePercent / 100f)).coerceIn(24f, 160f)

                            rotate(sprite.rotationDeg, pivot = Offset(sx, sy)) {
                                drawSpriteVisual(
                                    shape = sprite.shape,
                                    cx = sx,
                                    cy = sy,
                                    radius = radius,
                                    color = Color(sprite.colorHex),
                                    customBitmap = spriteBitmaps[sprite.id]
                                )
                            }

                            val speech = sprite.speechText
                            if (!speech.isNullOrBlank()) {
                                val measured = textMeasurer.measure(
                                    text = speech,
                                    style = TextStyle(color = Color(0xFF1E1B4B), fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = GoogleSansFontFamily)
                                )
                                val padH = 18f
                                val padV = 10f
                                val boxW = measured.size.width + padH * 2
                                val boxH = measured.size.height + padV * 2
                                val left = (sx - boxW / 2f).coerceIn(12f, (size.width - boxW - 12f).coerceAtLeast(12f))
                                val top = (sy - radius - 14f - boxH).coerceAtLeast(12f)
                                drawRoundRect(Color.White, Offset(left, top), Size(boxW, boxH), CornerRadius(20f, 20f))
                                drawText(measured, topLeft = Offset(left + padH, top + padV))
                            }
                        }
                    }
                }
                StageControlsOverlay(
                    stageState = stageState,
                    onJoystickInput = runtime::onJoystickInput,
                    onButtonPressed = runtime::onVirtualButtonPressed,
                    compactMode = true
                )
            }
        }
    }
}

@Composable
private fun FeedActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(SurfaceElevated.copy(alpha = 0.85f))
                .clickable(onClick = onClick)
                .testTag(tag),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}
