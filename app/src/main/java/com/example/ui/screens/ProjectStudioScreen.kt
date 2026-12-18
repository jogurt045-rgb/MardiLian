package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.GameRuntime
import com.example.model.BlockType
import com.example.model.ProjectData
import com.example.model.ProjectTemplates
import com.example.model.SpriteData
import com.example.model.SpriteShape
import com.example.ui.components.ExportProjectSheet
import com.example.ui.components.KlariCloudFab
import com.example.ui.components.PublishGameSheet
import com.example.ui.components.StageControlsOverlay
import com.example.ui.components.drawSpriteShape
import com.example.ui.components.drawSpriteVisual
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumBg
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoogleSansFontFamily
import com.example.ui.theme.OutlinePurple
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite
import com.example.util.SpriteArtBridge
import com.example.util.rememberSpriteImageBitmap
import com.example.viewmodel.PublishUiState
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun ProjectStudioScreen(
    project: ProjectData,
    publishState: PublishUiState,
    isGuestMode: Boolean = false,
    onSignInWithGoogle: () -> Unit = {},
    onBack: () -> Unit,
    onPlay: (ProjectData) -> Unit,
    onSaveProject: (ProjectData) -> Unit,
    onPublishGame: (ProjectData, String, String) -> Unit,
    onResetPublishState: () -> Unit,
    onFeedback: (String) -> Unit,
    onOpenKlari: () -> Unit = {}
) {
    BackHandler { onBack() }

    var workingProject by remember(project.id, project.updatedAt, project.sprites) { mutableStateOf(project) }
    var selectedSpriteId by remember(project.id) {
        mutableStateOf(project.sprites.firstOrNull()?.id ?: "")
    }
    val selectedSprite = workingProject.sprites.firstOrNull { it.id == selectedSpriteId }
        ?: workingProject.sprites.firstOrNull()

    val scope = rememberCoroutineScope()
    val runtime = remember(project.id) { GameRuntime(scope) }
    val stageState by runtime.state.collectAsStateWithLifecycle()
    val textMeasurer = rememberTextMeasurer()

    LaunchedEffect(workingProject) {
        if (!stageState.isRunning) {
            runtime.loadProject(workingProject)
        }
    }

    DisposableEffect(Unit) {
        onDispose { runtime.stop() }
    }

    var showMardiPaint by remember { mutableStateOf(false) }
    var showSpriteCodeEditor by remember { mutableStateOf(false) }
    var showSpriteLookSheet by remember { mutableStateOf(false) }
    var showAddSpriteSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showPublishSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    fun commitProject(updated: ProjectData) {
        workingProject = updated
        onSaveProject(updated)
    }

    fun updateSelectedSprite(transform: (SpriteData) -> SpriteData) {
        val target = selectedSprite ?: return
        val newSprites = workingProject.sprites.map {
            if (it.id == target.id) transform(it) else it
        }
        commitProject(workingProject.copy(sprites = newSprites))
    }

    var draggingSpriteId by remember { mutableStateOf<String?>(null) }
    val spriteBitmaps = workingProject.sprites.associate { spr ->
        spr.id to rememberSpriteImageBitmap(spr.imageUri)
    }

    if (showMardiPaint && selectedSprite != null) {
        MardiPaintScreen(
            sprite = selectedSprite,
            onClose = { showMardiPaint = false },
            onSaveCostumeUri = { savedUri ->
                showMardiPaint = false
                updateSelectedSprite { it.copy(imageUri = savedUri) }
                onFeedback("Костюм сохранён в MardiPaint!")
            }
        )
    } else if (showSpriteCodeEditor && selectedSprite != null) {
        MardibatCodeEditorScreen(
            sprite = selectedSprite,
            onBack = { showSpriteCodeEditor = false },
            onAddBlock = { newBlock ->
                updateSelectedSprite { it.copy(blocks = it.blocks + newBlock) }
            },
            onUpdateBlock = { idx, updatedBlock ->
                updateSelectedSprite { spr ->
                    val mutable = spr.blocks.toMutableList()
                    if (idx in mutable.indices) {
                        mutable[idx] = updatedBlock
                    }
                    spr.copy(blocks = mutable)
                }
            },
            onMoveBlock = { idx, delta ->
                val targetIdx = idx + delta
                if (targetIdx in selectedSprite.blocks.indices) {
                    val mutable = selectedSprite.blocks.toMutableList()
                    val moved = mutable.removeAt(idx)
                    mutable.add(targetIdx, moved)
                    updateSelectedSprite { it.copy(blocks = mutable) }
                }
            },
            onDeleteBlock = { idx ->
                val mutable = selectedSprite.blocks.toMutableList()
                if (idx in mutable.indices) {
                    mutable.removeAt(idx)
                    updateSelectedSprite { it.copy(blocks = mutable) }
                }
            },
            onOpenSpriteLookEditor = { showSpriteLookSheet = true },
            onUpdateSpriteProperties = { updated ->
                updateSelectedSprite { updated }
            }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(DeepPlumBg, DeepPlumDark)))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Compact Top Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = {
                            runtime.stop()
                            onBack()
                        },
                        modifier = Modifier.testTag("studio_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = TextWhite
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showRenameDialog = true }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = workingProject.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename project",
                            tint = TextLavender,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            runtime.stop()
                            onPlay(workingProject)
                        },
                        modifier = Modifier.testTag("studio_fullscreen_play_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Fullscreen Stage",
                            tint = TextWhite
                        )
                    }
                    IconButton(
                        onClick = {
                            onResetPublishState()
                            showPublishSheet = true
                        },
                        modifier = Modifier.testTag("studio_publish_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = "Publish to community",
                            tint = AccentCyan
                        )
                    }
                    IconButton(
                        onClick = { showExportSheet = true },
                        modifier = Modifier.testTag("studio_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Archive,
                            contentDescription = "Export .mardibat project",
                            tint = TextWhite
                        )
                    }
                }
            }

            // Upper Stage Preview Container (~50% height)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.50f)
                    .clip(RoundedCornerShape(36.dp))
                    .background(Color(if (stageState.isRunning) stageState.stageColorHex else workingProject.stageColorHex))
                    .border(1.5.dp, OutlinePurple.copy(alpha = 0.45f), RoundedCornerShape(36.dp))
                    .testTag("studio_stage_box")
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(stageState.isRunning, workingProject.sprites) {
                            if (stageState.isRunning) {
                                detectTapGestures { tapOffset ->
                                    val halfW = size.width / 2f
                                    val halfH = size.height / 2f
                                    val scale = minOf(halfW, halfH) / 100f
                                    val hitSprite = stageState.sprites.asReversed().firstOrNull { spr ->
                                        if (!spr.visible) return@firstOrNull false
                                        val sx = halfW + spr.x * scale
                                        val sy = halfH - spr.y * scale
                                        val hitRadius = (26f * (spr.sizePercent / 100f)).coerceAtLeast(22f) *
                                            (scale / 2.6f).coerceAtLeast(1.1f)
                                        hypot(tapOffset.x - sx, tapOffset.y - sy) <= hitRadius * 1.45f
                                    }
                                    if (hitSprite != null) {
                                        runtime.onSpriteTapped(hitSprite.id)
                                    }
                                    runtime.onScreenTapped()
                                }
                            } else {
                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        val halfW = size.width / 2f
                                        val halfH = size.height / 2f
                                        val scale = minOf(halfW, halfH) / 100f
                                        val hit = workingProject.sprites.asReversed().firstOrNull { spr ->
                                            val sx = halfW + spr.x.toFloat() * scale
                                            val sy = halfH - spr.y.toFloat() * scale
                                            hypot(startOffset.x - sx, startOffset.y - sy) <= 58f
                                        }
                                        draggingSpriteId = hit?.id
                                        if (hit != null) {
                                            selectedSpriteId = hit.id
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val targetId = draggingSpriteId ?: return@detectDragGestures
                                        val spr = workingProject.sprites.firstOrNull { it.id == targetId }
                                            ?: return@detectDragGestures
                                        val halfW = size.width / 2f
                                        val halfH = size.height / 2f
                                        val scale = minOf(halfW, halfH) / 100f
                                        val nx = (spr.x.toFloat() + dragAmount.x / scale).coerceIn(-90f, 90f)
                                        val ny = (spr.y.toFloat() - dragAmount.y / scale).coerceIn(-90f, 90f)
                                        val updated = workingProject.sprites.map {
                                            if (it.id == targetId) it.copy(x = nx.toDouble(), y = ny.toDouble()) else it
                                        }
                                        workingProject = workingProject.copy(sprites = updated)
                                    },
                                    onDragEnd = {
                                        if (draggingSpriteId != null) {
                                            draggingSpriteId = null
                                            onSaveProject(workingProject)
                                        }
                                    }
                                )
                            }
                        }
                ) {
                    val shakeDx = if (stageState.shakeIntensity > 0.2f) {
                        (Random.nextFloat() * 2f - 1f) * stageState.shakeIntensity * 2f
                    } else 0f
                    val shakeDy = if (stageState.shakeIntensity > 0.2f) {
                        (Random.nextFloat() * 2f - 1f) * stageState.shakeIntensity * 2f
                    } else 0f

                    translate(left = shakeDx, top = shakeDy) {
                        val halfW = size.width / 2f
                        val halfH = size.height / 2f
                        val unitScale = minOf(halfW, halfH) / 100f

                        val gridColor = Color.White.copy(alpha = 0.06f)
                        drawLine(gridColor, Offset(halfW, 0f), Offset(halfW, size.height), 1.5f)
                        drawLine(gridColor, Offset(0f, halfH), Offset(size.width, halfH), 1.5f)

                        if (stageState.isRunning) {
                            stageState.particles.forEach { p ->
                                val px = halfW + p.x * unitScale
                                val py = halfH - p.y * unitScale
                                drawCircle(
                                    color = Color(p.colorHex).copy(alpha = p.life.coerceIn(0f, 1f)),
                                    radius = (5f * unitScale / 2.6f).coerceAtLeast(3.5f) * p.life,
                                    center = Offset(px, py)
                                )
                            }
                            stageState.sprites.forEach { sprite ->
                                if (!sprite.visible) return@forEach
                                val sx = halfW + sprite.x * unitScale
                                val sy = halfH - sprite.y * unitScale
                                val radius = (18f * unitScale * (sprite.sizePercent / 100f)).coerceIn(18f, 120f)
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
                                    drawStageSpeechBubble(textMeasurer, speech, sx, sy - radius - 10f)
                                }
                            }
                        } else {
                            workingProject.sprites.forEach { spr ->
                                if (!spr.visible) return@forEach
                                val sx = halfW + spr.x.toFloat() * unitScale
                                val sy = halfH - spr.y.toFloat() * unitScale
                                val radius = (18f * unitScale * (spr.sizePercent / 100f)).coerceIn(18f, 120f)
                                if (spr.id == selectedSprite?.id) {
                                    drawCircle(
                                        color = AccentCyan.copy(alpha = 0.55f),
                                        radius = radius + 10f,
                                        center = Offset(sx, sy),
                                        style = Stroke(width = 3f)
                                    )
                                }
                                rotate(spr.rotationDeg.toFloat(), pivot = Offset(sx, sy)) {
                                    drawSpriteVisual(
                                        shape = spr.spriteShape(),
                                        cx = sx,
                                        cy = sy,
                                        radius = radius,
                                        color = Color(spr.colorHex),
                                        customBitmap = spriteBitmaps[spr.id]
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Joysticks & Arcade Buttons Overlay inside Stage Preview
                StageControlsOverlay(
                    stageState = stageState,
                    onJoystickInput = runtime::onJoystickInput,
                    onButtonPressed = runtime::onVirtualButtonPressed,
                    compactMode = true
                )

                // Score / Status pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DeepPlumDark.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = if (stageState.isRunning) "LIVE • SCORE ${stageState.score}" else "STAGE • DRAG SPRITE",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (stageState.isRunning) AccentCyan else TextLavender,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                // Stop & Start (Flag) circular outlined buttons
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF3F3F5).copy(alpha = 0.94f))
                            .border(3.dp, Color(0xFF1A1625), CircleShape)
                            .clickable {
                                runtime.stop()
                                runtime.loadProject(workingProject)
                            }
                            .testTag("studio_stop_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop",
                            tint = if (stageState.isRunning) Color(0xFF1A1625) else Color(0xFF474258),
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF3F3F5).copy(alpha = 0.94f))
                            .border(3.dp, Color(0xFF1A1625), CircleShape)
                            .clickable { runtime.start(workingProject) }
                            .testTag("studio_play_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "Start",
                            tint = Color(0xFF1A1625),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Lower Sprite Control Area matching 2nd reference photo
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.50f)
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (workingProject.sprites.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        workingProject.sprites.forEach { sprite ->
                            val isSelected = sprite.id == selectedSprite?.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) CardPurple else SurfaceElevated,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) AccentCyan else OutlinePurple.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedSpriteId = sprite.id }
                            ) {
                                Text(
                                    text = sprite.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextWhite,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // [Sprite Look white rounded-square]  [Sprite Name + (<>) & (Brush)]  [+ New Sprite]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color(0xFFF9F9FB))
                            .clickable {
                                if (selectedSprite != null) showSpriteLookSheet = true
                            }
                            .testTag("sprite_look_card"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedSprite != null) {
                            val bmp = spriteBitmaps[selectedSprite.id]
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                rotate(selectedSprite.rotationDeg.toFloat(), pivot = Offset(size.width / 2f, size.height / 2f)) {
                                    drawSpriteVisual(
                                        shape = selectedSprite.spriteShape(),
                                        cx = size.width / 2f,
                                        cy = size.height / 2f,
                                        radius = size.minDimension * 0.30f,
                                        color = Color(selectedSprite.colorHex),
                                        customBitmap = bmp
                                    )
                                }
                            }
                        } else {
                            Text("Sprite", color = DeepPlumDark, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = selectedSprite?.name ?: "Sprite",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(CardPurple)
                                    .clickable {
                                        if (selectedSprite != null) showSpriteCodeEditor = true
                                    }
                                    .testTag("sprite_code_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = "Sprite code (.mardibat)",
                                    tint = DeepPlumDark,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(CardPurple)
                                    .clickable {
                                        if (selectedSprite != null) showSpriteLookSheet = true
                                    }
                                    .testTag("sprite_look_edit_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Brush,
                                    contentDescription = "Sprite look edit",
                                    tint = DeepPlumDark,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(CardPurple)
                            .clickable { showAddSpriteSheet = true }
                            .testTag("add_sprite_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "New sprite",
                            tint = DeepPlumDark,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                // Bottom code cue + Klari cloud FAB
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceElevated.copy(alpha = 0.85f),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (selectedSprite != null) showSpriteCodeEditor = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${selectedSprite?.blocks?.size ?: 0} блоков (.mardibat) • Нажми < >",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextLavender,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = null,
                                tint = AccentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    KlariCloudFab(
                        onClick = {
                            onSaveProject(workingProject)
                            onOpenKlari()
                        },
                        compact = true
                    )
                }
            }
        }
    }

    // Sprite Look & Art Bridge Sheet (reachable both from Studio & from FastBar Brush!)
    if (showSpriteLookSheet && selectedSprite != null) {
        EditSpriteLookSheet(
            sprite = selectedSprite,
            stageColorHex = workingProject.stageColorHex,
            canDeleteSprite = workingProject.sprites.size > 1,
            onDismiss = { showSpriteLookSheet = false },
            onFeedback = onFeedback,
            onOpenMardiPaint = { draftSprite ->
                showSpriteLookSheet = false
                val newSprites = workingProject.sprites.map {
                    if (it.id == draftSprite.id) draftSprite else it
                }
                commitProject(workingProject.copy(sprites = newSprites))
                showMardiPaint = true
            },
            onSave = { updatedSprite, updatedStageColor ->
                showSpriteLookSheet = false
                val newSprites = workingProject.sprites.map {
                    if (it.id == updatedSprite.id) updatedSprite else it
                }
                commitProject(
                    workingProject.copy(
                        sprites = newSprites,
                        stageColorHex = updatedStageColor
                    )
                )
            },
            onDeleteSprite = {
                showSpriteLookSheet = false
                if (workingProject.sprites.size > 1) {
                    val remaining = workingProject.sprites.filterNot { it.id == selectedSprite.id }
                    selectedSpriteId = remaining.firstOrNull()?.id ?: ""
                    commitProject(workingProject.copy(sprites = remaining))
                } else {
                    onFeedback("Keep at least 1 sprite in the scene")
                }
            }
        )
    }

    if (showAddSpriteSheet) {
        AddSpriteSheet(
            onDismiss = { showAddSpriteSheet = false },
            onAdd = { name, shape, colorHex ->
                showAddSpriteSheet = false
                val newSpr = SpriteData(
                    id = "spr_${UUID.randomUUID().toString().take(8)}",
                    name = name,
                    shape = shape.name,
                    colorHex = colorHex,
                    x = 0.0,
                    y = 0.0,
                    sizePercent = 100L,
                    rotationDeg = 0.0,
                    visible = true,
                    blocks = listOf(ProjectTemplates.newBlock(BlockType.WHEN_SPRITE_TAPPED))
                )
                selectedSpriteId = newSpr.id
                commitProject(workingProject.copy(sprites = workingProject.sprites + newSpr))
            }
        )
    }

    if (showRenameDialog) {
        RenameProjectSheet(
            currentName = workingProject.name,
            onDismiss = { showRenameDialog = false },
            onSave = { newName ->
                showRenameDialog = false
                commitProject(workingProject.copy(name = newName))
            }
        )
    }

    if (showExportSheet) {
        ExportProjectSheet(
            project = workingProject,
            onDismiss = { showExportSheet = false },
            onFeedback = onFeedback
        )
    }

    if (showPublishSheet) {
        PublishGameSheet(
            project = workingProject,
            publishState = publishState,
            isGuestMode = isGuestMode,
            onSignInWithGoogle = onSignInWithGoogle,
            onDismiss = {
                showPublishSheet = false
                onResetPublishState()
            },
            onPublish = { title, desc ->
                onPublishGame(workingProject, title, desc)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSpriteLookSheet(
    sprite: SpriteData,
    stageColorHex: Long,
    canDeleteSprite: Boolean,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    onOpenMardiPaint: (SpriteData) -> Unit,
    onSave: (SpriteData, Long) -> Unit,
    onDeleteSprite: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(sprite.id) { mutableStateOf(sprite.name) }
    var shape by remember(sprite.id) { mutableStateOf(sprite.spriteShape()) }
    var colorHex by remember(sprite.id) { mutableStateOf(sprite.colorHex) }
    var sizePercent by remember(sprite.id) { mutableFloatStateOf(sprite.sizePercent.toFloat()) }
    var rotationDeg by remember(sprite.id) { mutableFloatStateOf(sprite.rotationDeg.toFloat()) }
    var imageUri by remember(sprite.id) { mutableStateOf(sprite.imageUri) }
    var stageBg by remember(stageColorHex) { mutableStateOf(stageColorHex) }
    var bitmapRefreshToken by remember { mutableIntStateOf(0) }
    var missingAppPrompt by remember { mutableStateOf<Pair<String, String>?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                bitmapRefreshToken++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            SpriteArtBridge.importSpriteImageFromUri(context, pickedUri)
                .onSuccess { localFileUri ->
                    imageUri = localFileUri
                    bitmapRefreshToken++
                    onFeedback("Образ спрайта импортирован из галереи!")
                }
                .onFailure { err ->
                    onFeedback(err.localizedMessage ?: "Ошибка импорта изображения")
                }
        }
    }

    val previewBitmap = rememberSpriteImageBitmap(imageUri, bitmapRefreshToken)
    val spritePalette = listOf(0xFF38BDF8L, 0xFFFACC15L, 0xFFEC4899L, 0xFF34D399L, 0xFFA855F7L, 0xFFFB923CL)
    val stagePalette = listOf(0xFF1A1230L, 0xFF0F172AL, 0xFF064E3BL, 0xFF3B0764L, 0xFFEFEFEFL)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceElevated,
        contentColor = TextWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Образ спрайта и сцена", style = MaterialTheme.typography.headlineSmall, color = TextWhite)
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF9F9FB)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawSpriteVisual(
                            shape = shape,
                            cx = size.width / 2f,
                            cy = size.height / 2f,
                            radius = size.minDimension * 0.34f,
                            color = Color(colorHex),
                            customBitmap = previewBitmap
                        )
                    }
                }
            }

            // Built-in MardiPaint Vector & Pixel Editor + External Bridges
            Text("Рисование и импорт образа", style = MaterialTheme.typography.labelLarge, color = AccentCyan)
            Button(
                onClick = {
                    val draft = sprite.copy(
                        name = name.trim().ifBlank { sprite.name },
                        shape = shape.name,
                        colorHex = colorHex,
                        sizePercent = sizePercent.roundToInt().toLong(),
                        rotationDeg = rotationDeg.roundToInt().toDouble(),
                        imageUri = imageUri
                    )
                    onOpenMardiPaint(draft)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("open_mardipaint_button")
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("MardiPaint (Вектор + Пиксель)", fontWeight = FontWeight.ExtraBold)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceContainerHigh),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pick_sprite_gallery_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Галерея", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = {
                        val draftSprite = sprite.copy(name = name, shape = shape.name, colorHex = colorHex, imageUri = imageUri)
                        when (val res = SpriteArtBridge.launchExternalPaintApp(
                            context,
                            SpriteArtBridge.POCKET_PAINT_PACKAGE,
                            "Pocket Paint",
                            draftSprite
                        )) {
                            is SpriteArtBridge.PaintLaunchResult.Launched -> {
                                imageUri = res.editableFileUri
                                bitmapRefreshToken++
                                onFeedback("Открыт Pocket Paint. Сохраните рисунок и вернитесь сюда.")
                            }
                            is SpriteArtBridge.PaintLaunchResult.NotInstalled -> {
                                missingAppPrompt = res.appName to res.packageName
                            }
                            is SpriteArtBridge.PaintLaunchResult.Failed -> onFeedback(res.message)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceContainerHigh),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_pocket_paint_button")
                ) {
                    Icon(Icons.Rounded.Brush, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Pocket Paint", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val draftSprite = sprite.copy(name = name, shape = shape.name, colorHex = colorHex, imageUri = imageUri)
                        when (val res = SpriteArtBridge.launchExternalPaintApp(
                            context,
                            SpriteArtBridge.PIXEL_STUDIO_PACKAGE,
                            "Pixel Studio",
                            draftSprite
                        )) {
                            is SpriteArtBridge.PaintLaunchResult.Launched -> {
                                imageUri = res.editableFileUri
                                bitmapRefreshToken++
                                onFeedback("Открыт Pixel Studio. Сохраните пиксель-арт и вернитесь в MardiLian.")
                            }
                            is SpriteArtBridge.PaintLaunchResult.NotInstalled -> {
                                missingAppPrompt = res.appName to res.packageName
                            }
                            is SpriteArtBridge.PaintLaunchResult.Failed -> onFeedback(res.message)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceContainerHigh),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_pixel_studio_button")
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color(0xFFEC4899), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pixel Studio", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (imageUri.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            imageUri = ""
                            bitmapRefreshToken++
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Убрать фото", color = ErrorCoral)
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                label = { Text("Sprite name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Shape", style = MaterialTheme.typography.labelLarge, color = TextLavender)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpriteShape.entries.forEach { s ->
                    val selected = s == shape && imageUri.isBlank()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) CardPurple else SurfaceContainerHigh,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                shape = s
                                imageUri = ""
                            }
                    ) {
                        Text(
                            text = s.displayName,
                            color = TextWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Text("Sprite Color", style = MaterialTheme.typography.labelLarge, color = TextLavender)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                spritePalette.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (colorHex == hex) 3.dp else 1.dp,
                                color = if (colorHex == hex) Color.White else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { colorHex = hex }
                    )
                }
            }

            Column {
                Text("Size: ${sizePercent.roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = TextLavender)
                Slider(
                    value = sizePercent,
                    onValueChange = { sizePercent = it },
                    valueRange = 40f..220f,
                    colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = CardPurple)
                )
            }

            Column {
                Text("Rotation: ${rotationDeg.roundToInt()}°", style = MaterialTheme.typography.labelLarge, color = TextLavender)
                Slider(
                    value = rotationDeg,
                    onValueChange = { rotationDeg = it },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = CardPurple)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Stage Background", style = MaterialTheme.typography.labelLarge, color = TextLavender)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    stagePalette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (stageBg == hex) 2.5.dp else 1.dp,
                                    color = if (stageBg == hex) AccentCyan else Color.White.copy(alpha = 0.45f),
                                    shape = CircleShape
                                )
                                .clickable { stageBg = hex }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canDeleteSprite) {
                    OutlinedButton(
                        onClick = onDeleteSprite,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete sprite", tint = ErrorCoral)
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            sprite.copy(
                                name = name.trim().ifBlank { sprite.name },
                                shape = shape.name,
                                colorHex = colorHex,
                                sizePercent = sizePercent.roundToInt().toLong(),
                                rotationDeg = rotationDeg.roundToInt().toDouble(),
                                imageUri = imageUri
                            ),
                            stageBg
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_sprite_look_button")
                ) {
                    Text("Сохранить образ", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    val missing = missingAppPrompt
    if (missing != null) {
        AlertDialog(
            onDismissRequest = { missingAppPrompt = null },
            containerColor = SurfaceElevated,
            titleContentColor = TextWhite,
            textContentColor = TextLavender,
            title = { Text("${missing.first} не установлен") },
            text = {
                Text("Чтобы рисовать образы спрайтов прямо в ${missing.first}, установите приложение из Google Play или загрузите PNG через «Галерея».")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pkg = missing.second
                        missingAppPrompt = null
                        SpriteArtBridge.openPlayStoreListing(context, pkg)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CardPurple)
                ) {
                    Text("Открыть Google Play")
                }
            },
            dismissButton = {
                TextButton(onClick = { missingAppPrompt = null }) {
                    Text("Закрыть", color = TextLavender)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSpriteSheet(
    onDismiss: () -> Unit,
    onAdd: (String, SpriteShape, Long) -> Unit
) {
    var name by remember { mutableStateOf("Hero") }
    var shape by remember { mutableStateOf(SpriteShape.ROCKET) }
    var colorHex by remember { mutableStateOf(0xFF38BDF8L) }
    val palette = listOf(0xFF38BDF8L, 0xFFFACC15L, 0xFFEC4899L, 0xFF34D399L, 0xFFA855F7L, 0xFFFB923CL)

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("New Sprite", style = MaterialTheme.typography.headlineMedium, color = TextWhite)

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                label = { Text("Sprite name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpriteShape.entries.forEach { s ->
                    val selected = s == shape
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) CardPurple else SurfaceContainerHigh,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { shape = s }
                    ) {
                        Text(
                            text = s.displayName,
                            color = TextWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                palette.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (colorHex == hex) 3.dp else 1.dp,
                                color = if (colorHex == hex) Color.White else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { colorHex = hex }
                    )
                }
            }

            Button(
                onClick = { onAdd(name.trim().ifBlank { "Sprite" }, shape, colorHex) },
                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Add to Stage", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RenameProjectSheet(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Rename Project", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 60) name = it },
                label = { Text("Project name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSave(name.trim().ifBlank { currentName }) },
                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Name")
            }
        }
    }
}

private fun DrawScope.drawStageSpeechBubble(
    textMeasurer: TextMeasurer,
    text: String,
    anchorX: Float,
    anchorBottomY: Float
) {
    val measured = textMeasurer.measure(
        text = text,
        style = TextStyle(color = Color(0xFF1E1B4B), fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = GoogleSansFontFamily)
    )
    val padH = 14f
    val padV = 8f
    val boxW = measured.size.width + padH * 2
    val boxH = measured.size.height + padV * 2
    val left = (anchorX - boxW / 2f).coerceIn(10f, (size.width - boxW - 10f).coerceAtLeast(10f))
    val top = (anchorBottomY - boxH).coerceAtLeast(10f)

    drawRoundRect(
        color = Color.White,
        topLeft = Offset(left, top),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(18f, 18f)
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(left + padH, top + padV)
    )
}
