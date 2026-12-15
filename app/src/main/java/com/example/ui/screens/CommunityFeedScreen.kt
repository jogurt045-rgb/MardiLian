package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.GameRuntime
import com.example.model.CommunityGameData
import com.example.ui.components.drawSpriteShape
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumBg
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite
import com.example.viewmodel.UiState
import kotlin.math.hypot

@Composable
fun CommunityFeedScreen(
    gamesState: UiState<List<CommunityGameData>>,
    likedGameIds: Set<String>,
    currentUserId: String,
    isGuestMode: Boolean = false,
    onSignInClick: () -> Unit = {},
    onToggleLike: (String) -> Unit,
    onRecordPlay: (String) -> Unit,
    onRemixGame: (CommunityGameData) -> Unit,
    onDeleteGame: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepPlumBg, DeepPlumDark)))
    ) {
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
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("community_vertical_pager")
                    ) { page ->
                        val game = games[page]
                        val isActivePage = pagerState.currentPage == page
                        CommunityGamePage(
                            game = game,
                            isActive = isActivePage,
                            isLiked = game.id in likedGameIds,
                            isAuthor = !isGuestMode && game.authorId == currentUserId,
                            onToggleLike = { onToggleLike(game.id) },
                            onRecordPlay = { onRecordPlay(game.id) },
                            onRemix = { onRemixGame(game) },
                            onDelete = { onDeleteGame(game.id) }
                        )
                    }
                }
            }
        }

        if (isGuestMode) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceElevated.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onSignInClick)
                    .testTag("community_guest_signin_banner")
            ) {
                Text(
                    text = "Offline Showcase • Tap to Sign in with Google",
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentCyan,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun CommunityGamePage(
    game: CommunityGameData,
    isActive: Boolean,
    isLiked: Boolean,
    isAuthor: Boolean,
    onToggleLike: () -> Unit,
    onRecordPlay: () -> Unit,
    onRemix: () -> Unit,
    onDelete: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val runtime = remember(game.id) { GameRuntime(scope) }
    val stageState by runtime.state.collectAsStateWithLifecycle()
    val textMeasurer = rememberTextMeasurer()

    LaunchedEffect(isActive, game.id) {
        if (isActive) {
            runtime.start(game.toProjectData())
            onRecordPlay()
        } else {
            runtime.stop()
        }
    }

    DisposableEffect(game.id) {
        onDispose { runtime.stop() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(game.stageColorHex))
    ) {
        if (game.dimension == "3D") {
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
        } else {
            // Live playable 2D Canvas directly inside TikTok-style feed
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
                val halfW = size.width / 2f
                val halfH = size.height / 2f
                val unitScale = minOf(halfW, halfH) / 100f

                // Grid
                val gridColor = Color.White.copy(alpha = 0.05f)
                for (step in -80..80 step 40) {
                    val gx = halfW + step * unitScale
                    val gy = halfH - step * unitScale
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), 1.5f)
                    drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), 1.5f)
                }

                // Particles
                stageState.particles.forEach { p ->
                    val px = halfW + p.x * unitScale
                    val py = halfH - p.y * unitScale
                    drawCircle(
                        color = Color(p.colorHex).copy(alpha = p.life.coerceIn(0f, 1f)),
                        radius = (6f * unitScale / 3f).coerceAtLeast(4f) * p.life,
                        center = Offset(px, py)
                    )
                }

                // Sprites + Speech bubbles
                stageState.sprites.forEach { sprite ->
                    if (!sprite.visible) return@forEach
                    val sx = halfW + sprite.x * unitScale
                    val sy = halfH - sprite.y * unitScale
                    val radius = (18f * unitScale * (sprite.sizePercent / 100f)).coerceIn(24f, 160f)

                    rotate(sprite.rotationDeg, pivot = Offset(sx, sy)) {
                        drawSpriteShape(
                            shape = sprite.shape,
                            cx = sx,
                            cy = sy,
                            radius = radius,
                            color = Color(sprite.colorHex)
                        )
                    }

                    val speech = sprite.speechText
                    if (!speech.isNullOrBlank()) {
                        val measured = textMeasurer.measure(
                            text = speech,
                            style = TextStyle(color = Color(0xFF1E1B4B), fontSize = 14.sp, fontWeight = FontWeight.Bold)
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

        // Top HUD: Live Score + AI Safe Badge + Swipe hint
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceElevated.copy(alpha = 0.88f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = AccentMint, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "AI Safe • SCORE ${stageState.score}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextWhite
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceElevated.copy(alpha = 0.85f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.SwipeVertical, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Swipe", style = MaterialTheme.typography.labelSmall, color = TextLavender)
                }
            }
        }

        // Bottom overlay: TikTok-style Creator & Game Details (left) + Action Rail (right), cleared above bottom dock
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
                    shape = RoundedCornerShape(10.dp),
                    color = CardPurple.copy(alpha = 0.9f)
                ) {
                    Text(
                        text = "@${game.authorName} • ${game.dimension}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                    text = "${game.playsCount} plays • Tap screen to play",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentCyan
                )
            }

            // Right TikTok vertical action rail
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
                    onClick = { runtime.start(game.toProjectData()) }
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
