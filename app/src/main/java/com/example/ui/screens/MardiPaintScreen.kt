package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.SpriteData
import com.example.paint.MardiPaintEngine
import com.example.paint.MardiPaintMode
import com.example.paint.PixelTool
import com.example.paint.VectorShapeItem
import com.example.paint.VectorShapeKind
import com.example.paint.VectorTool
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
import com.example.util.SpriteArtBridge
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private data class PaintHistorySnapshot(
    val pixelGrid: IntArray,
    val pixelGridSize: Int,
    val vectorShapes: List<VectorShapeItem>
)

@Composable
fun MardiPaintScreen(
    sprite: SpriteData,
    onClose: () -> Unit,
    onSaveCostumeUri: (String) -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    var mode by remember { mutableStateOf(MardiPaintMode.PIXEL) }
    var pixelGridSize by remember { mutableIntStateOf(32) }
    var pixelGrid by remember(sprite.id) { mutableStateOf(MardiPaintEngine.createEmptyGrid(32)) }
    var pixelVersion by remember { mutableIntStateOf(0) }
    var vectorShapes by remember(sprite.id) { mutableStateOf<List<VectorShapeItem>>(emptyList()) }

    val undoStack = remember { mutableStateListOf<PaintHistorySnapshot>() }
    val redoStack = remember { mutableStateListOf<PaintHistorySnapshot>() }

    var activeColorArgb by remember(sprite.id) { mutableIntStateOf((sprite.colorHex and 0xFFFFFFFFL).toInt()) }
    var showCustomColorPanel by remember { mutableStateOf(false) }
    var customHue by remember { mutableFloatStateOf(210f) }
    var customLight by remember { mutableFloatStateOf(0.55f) }

    var pixelTool by remember { mutableStateOf(PixelTool.BRUSH) }
    var vectorTool by remember { mutableStateOf(VectorTool.PEN) }
    var brushSizePx by remember { mutableIntStateOf(1) }
    var mirrorX by remember { mutableStateOf(false) }
    var showPixelGrid by remember { mutableStateOf(true) }
    var vectorStrokeWidth by remember { mutableFloatStateOf(12f) }
    var vectorFillEnabled by remember { mutableStateOf(false) }

    // Live drag previews
    var previewPixelStart by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var previewPixelEnd by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var activeVectorPoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var previewVectorStart by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var previewVectorEnd by remember { mutableStateOf<Pair<Float, Float>?>(null) }

    // Preload existing sprite custom image into pixel grid once if available
    LaunchedEffect(sprite.id, sprite.imageUri) {
        if (sprite.imageUri.isNotBlank()) {
            val bmp = SpriteArtBridge.loadBitmapFromUriString(context, sprite.imageUri)
            if (bmp != null) {
                pixelGrid = MardiPaintEngine.bitmapToPixelGrid(bmp, pixelGridSize)
                bmp.recycle()
                pixelVersion++
            }
        }
    }

    fun pushUndoSnapshot() {
        undoStack.add(PaintHistorySnapshot(pixelGrid.copyOf(), pixelGridSize, vectorShapes))
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun performUndo() {
        val last = undoStack.removeLastOrNull() ?: return
        redoStack.add(PaintHistorySnapshot(pixelGrid.copyOf(), pixelGridSize, vectorShapes))
        pixelGrid = last.pixelGrid.copyOf()
        pixelGridSize = last.pixelGridSize
        vectorShapes = last.vectorShapes
        pixelVersion++
    }

    fun performRedo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.add(PaintHistorySnapshot(pixelGrid.copyOf(), pixelGridSize, vectorShapes))
        pixelGrid = next.pixelGrid.copyOf()
        pixelGridSize = next.pixelGridSize
        vectorShapes = next.vectorShapes
        pixelVersion++
    }

    val currentMode by rememberUpdatedState(mode)
    val currentPixelTool by rememberUpdatedState(pixelTool)
    val currentVectorTool by rememberUpdatedState(vectorTool)
    val currentColor by rememberUpdatedState(activeColorArgb)
    val currentBrushSize by rememberUpdatedState(brushSizePx)
    val currentMirrorX by rememberUpdatedState(mirrorX)
    val currentStrokeW by rememberUpdatedState(vectorStrokeWidth)
    val currentFill by rememberUpdatedState(vectorFillEnabled)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepPlumBg, DeepPlumDark)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("mardipaint_screen")
    ) {
        // Top Header Bar: Back | Mode Switcher (Пиксель / Вектор) | Undo / Redo / Save
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("mardipaint_close_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close MardiPaint", tint = TextWhite)
            }

            // Dual-Mode Switcher
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceElevated
            ) {
                Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    MardiPaintMode.entries.forEach { m ->
                        val selected = m == mode
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) CardPurple else Color.Transparent,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { mode = m }
                                .testTag(if (m == MardiPaintMode.PIXEL) "mardipaint_mode_pixel" else "mardipaint_mode_vector")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text(
                                    text = m.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else TextLavender
                                )
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { performUndo() },
                    enabled = undoStack.isNotEmpty(),
                    modifier = Modifier.testTag("mardipaint_undo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (undoStack.isNotEmpty()) TextWhite else TextLavender.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = { performRedo() },
                    enabled = redoStack.isNotEmpty(),
                    modifier = Modifier.testTag("mardipaint_redo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        tint = if (redoStack.isNotEmpty()) TextWhite else TextLavender.copy(alpha = 0.35f)
                    )
                }
                Button(
                    onClick = {
                        val bmp = MardiPaintEngine.renderCompositeBitmap(
                            outputSize = 512,
                            pixelGrid = pixelGrid,
                            pixelGridSize = pixelGridSize,
                            vectorShapes = vectorShapes
                        )
                        val savedUri = MardiPaintEngine.saveMardiPaintBitmap(context, sprite.id, bmp)
                        bmp.recycle()
                        onSaveCostumeUri(savedUri)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = DeepPlumDark),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("mardipaint_save_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Готово", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Main Square Drawing Canvas (Checkerboard + Pixel Art Layer + Vector Layer)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val canvasModifier = if (maxWidth <= maxHeight) {
                Modifier.fillMaxWidth().aspectRatio(1f)
            } else {
                Modifier.height(maxHeight).aspectRatio(1f)
            }

            Box(
                modifier = canvasModifier
                    .clip(RoundedCornerShape(22.dp))
                    .border(2.dp, OutlinePurple.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                    .testTag("mardipaint_canvas")
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(pixelGridSize) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width).coerceIn(0f, 0.9999f)
                                val ny = (offset.y / size.height).coerceIn(0f, 0.9999f)

                                if (currentMode == MardiPaintMode.PIXEL) {
                                    val gx = (nx * pixelGridSize).toInt().coerceIn(0, pixelGridSize - 1)
                                    val gy = (ny * pixelGridSize).toInt().coerceIn(0, pixelGridSize - 1)
                                    when (currentPixelTool) {
                                        PixelTool.FILL -> {
                                            pushUndoSnapshot()
                                            MardiPaintEngine.floodFillPixels(pixelGrid, pixelGridSize, gx, gy, currentColor)
                                            pixelVersion++
                                        }
                                        PixelTool.EYEDROPPER -> {
                                            val picked = pixelGrid[gy * pixelGridSize + gx]
                                            if (picked != 0) {
                                                activeColorArgb = picked
                                                pixelTool = PixelTool.BRUSH
                                            }
                                        }
                                        PixelTool.BRUSH, PixelTool.ERASER -> {
                                            pushUndoSnapshot()
                                            val col = if (currentPixelTool == PixelTool.ERASER) 0 else currentColor
                                            MardiPaintEngine.paintPixelBrush(
                                                pixelGrid, pixelGridSize, gx, gy, currentBrushSize, col, currentMirrorX
                                            )
                                            pixelVersion++
                                        }
                                        else -> Unit
                                    }
                                } else {
                                    if (currentVectorTool == VectorTool.ERASER) {
                                        val hitIdx = MardiPaintEngine.findHitVectorShapeIndex(vectorShapes, nx, ny)
                                        if (hitIdx >= 0) {
                                            pushUndoSnapshot()
                                            vectorShapes = vectorShapes.toMutableList().apply { removeAt(hitIdx) }
                                        }
                                    } else if (currentVectorTool == VectorTool.PEN) {
                                        pushUndoSnapshot()
                                        vectorShapes = vectorShapes + VectorShapeItem(
                                            id = UUID.randomUUID().toString().take(8),
                                            kind = VectorShapeKind.FREEHAND,
                                            points = listOf(nx to ny),
                                            colorArgb = currentColor,
                                            strokeWidth = currentStrokeW,
                                            filled = false
                                        )
                                    }
                                }
                            }
                        }
                        .pointerInput(pixelGridSize) {
                            var lastPxCell: Pair<Int, Int>? = null
                            var startPxCell: Pair<Int, Int>? = null
                            var startVecPt: Pair<Float, Float>? = null

                            detectDragGestures(
                                onDragStart = { start ->
                                    val nx = (start.x / size.width).coerceIn(0f, 0.9999f)
                                    val ny = (start.y / size.height).coerceIn(0f, 0.9999f)

                                    if (currentMode == MardiPaintMode.PIXEL) {
                                        val gx = (nx * pixelGridSize).toInt().coerceIn(0, pixelGridSize - 1)
                                        val gy = (ny * pixelGridSize).toInt().coerceIn(0, pixelGridSize - 1)
                                        startPxCell = gx to gy
                                        lastPxCell = gx to gy

                                        when (currentPixelTool) {
                                            PixelTool.BRUSH, PixelTool.ERASER -> {
                                                pushUndoSnapshot()
                                                val col = if (currentPixelTool == PixelTool.ERASER) 0 else currentColor
                                                MardiPaintEngine.paintPixelBrush(
                                                    pixelGrid, pixelGridSize, gx, gy, currentBrushSize, col, currentMirrorX
                                                )
                                                pixelVersion++
                                            }
                                            PixelTool.LINE, PixelTool.RECT -> {
                                                previewPixelStart = gx to gy
                                                previewPixelEnd = gx to gy
                                            }
                                            PixelTool.FILL -> {
                                                pushUndoSnapshot()
                                                MardiPaintEngine.floodFillPixels(pixelGrid, pixelGridSize, gx, gy, currentColor)
                                                pixelVersion++
                                            }
                                            PixelTool.EYEDROPPER -> {
                                                val picked = pixelGrid[gy * pixelGridSize + gx]
                                                if (picked != 0) activeColorArgb = picked
                                            }
                                        }
                                    } else {
                                        startVecPt = nx to ny
                                        when (currentVectorTool) {
                                            VectorTool.PEN -> {
                                                activeVectorPoints = listOf(nx to ny)
                                            }
                                            VectorTool.ERASER -> {
                                                val hit = MardiPaintEngine.findHitVectorShapeIndex(vectorShapes, nx, ny)
                                                if (hit >= 0) {
                                                    pushUndoSnapshot()
                                                    vectorShapes = vectorShapes.toMutableList().apply { removeAt(hit) }
                                                }
                                            }
                                            else -> {
                                                previewVectorStart = nx to ny
                                                previewVectorEnd = nx to ny
                                            }
                                        }
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val pos = change.position
                                    val nx = (pos.x / size.width).coerceIn(0f, 0.9999f)
                                    val ny = (pos.y / size.height).coerceIn(0f, 0.9999f)

                                    if (currentMode == MardiPaintMode.PIXEL) {
                                        val gx = (nx * pixelGridSize).toInt().coerceIn(0, pixelGridSize - 1)
                                        val gy = (ny * pixelGridSize).toInt().coerceIn(0, pixelGridSize - 1)
                                        when (currentPixelTool) {
                                            PixelTool.BRUSH, PixelTool.ERASER -> {
                                                val col = if (currentPixelTool == PixelTool.ERASER) 0 else currentColor
                                                val prev = lastPxCell ?: (gx to gy)
                                                MardiPaintEngine.drawPixelLine(
                                                    pixelGrid, pixelGridSize, prev.first, prev.second, gx, gy,
                                                    currentBrushSize, col, currentMirrorX
                                                )
                                                lastPxCell = gx to gy
                                                pixelVersion++
                                            }
                                            PixelTool.LINE, PixelTool.RECT -> {
                                                previewPixelEnd = gx to gy
                                            }
                                            PixelTool.EYEDROPPER -> {
                                                val picked = pixelGrid[gy * pixelGridSize + gx]
                                                if (picked != 0) activeColorArgb = picked
                                            }
                                            PixelTool.FILL -> Unit
                                        }
                                    } else {
                                        when (currentVectorTool) {
                                            VectorTool.PEN -> {
                                                activeVectorPoints = activeVectorPoints + (nx to ny)
                                            }
                                            VectorTool.ERASER -> {
                                                val hit = MardiPaintEngine.findHitVectorShapeIndex(vectorShapes, nx, ny)
                                                if (hit >= 0) {
                                                    pushUndoSnapshot()
                                                    vectorShapes = vectorShapes.toMutableList().apply { removeAt(hit) }
                                                }
                                            }
                                            else -> {
                                                previewVectorEnd = nx to ny
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    if (currentMode == MardiPaintMode.PIXEL) {
                                        val s = startPxCell
                                        val e = previewPixelEnd
                                        if (s != null && e != null) {
                                            if (currentPixelTool == PixelTool.LINE) {
                                                pushUndoSnapshot()
                                                MardiPaintEngine.drawPixelLine(
                                                    pixelGrid, pixelGridSize, s.first, s.second, e.first, e.second,
                                                    currentBrushSize, currentColor, currentMirrorX
                                                )
                                                pixelVersion++
                                            } else if (currentPixelTool == PixelTool.RECT) {
                                                pushUndoSnapshot()
                                                MardiPaintEngine.drawPixelRect(
                                                    pixelGrid, pixelGridSize, s.first, s.second, e.first, e.second,
                                                    currentBrushSize, currentColor, currentMirrorX
                                                )
                                                pixelVersion++
                                            }
                                        }
                                        previewPixelStart = null
                                        previewPixelEnd = null
                                        lastPxCell = null
                                        startPxCell = null
                                    } else {
                                        when (currentVectorTool) {
                                            VectorTool.PEN -> {
                                                if (activeVectorPoints.isNotEmpty()) {
                                                    pushUndoSnapshot()
                                                    vectorShapes = vectorShapes + VectorShapeItem(
                                                        id = UUID.randomUUID().toString().take(8),
                                                        kind = VectorShapeKind.FREEHAND,
                                                        points = activeVectorPoints,
                                                        colorArgb = currentColor,
                                                        strokeWidth = currentStrokeW,
                                                        filled = false
                                                    )
                                                }
                                                activeVectorPoints = emptyList()
                                            }
                                            VectorTool.ERASER -> Unit
                                            else -> {
                                                val s = startVecPt
                                                val e = previewVectorEnd
                                                if (s != null && e != null) {
                                                    val kind = when (currentVectorTool) {
                                                        VectorTool.LINE -> VectorShapeKind.LINE
                                                        VectorTool.RECT -> VectorShapeKind.RECT
                                                        VectorTool.CIRCLE -> VectorShapeKind.CIRCLE
                                                        VectorTool.STAR -> VectorShapeKind.STAR
                                                        VectorTool.TRIANGLE -> VectorShapeKind.TRIANGLE
                                                        else -> VectorShapeKind.LINE
                                                    }
                                                    pushUndoSnapshot()
                                                    vectorShapes = vectorShapes + VectorShapeItem(
                                                        id = UUID.randomUUID().toString().take(8),
                                                        kind = kind,
                                                        x1 = s.first,
                                                        y1 = s.second,
                                                        x2 = e.first,
                                                        y2 = e.second,
                                                        colorArgb = currentColor,
                                                        strokeWidth = currentStrokeW,
                                                        filled = currentFill
                                                    )
                                                }
                                                previewVectorStart = null
                                                previewVectorEnd = null
                                                startVecPt = null
                                            }
                                        }
                                    }
                                },
                                onDragCancel = {
                                    previewPixelStart = null
                                    previewPixelEnd = null
                                    activeVectorPoints = emptyList()
                                    previewVectorStart = null
                                    previewVectorEnd = null
                                }
                            )
                        }
                ) {
                    // Read pixelVersion so Canvas redraws on pixel mutations
                    @Suppress("UNUSED_VARIABLE")
                    val trigger = pixelVersion

                    // 1. Transparency Checkerboard
                    val checkerCount = 16
                    val checkerW = size.width / checkerCount
                    val checkerH = size.height / checkerCount
                    for (cy in 0 until checkerCount) {
                        for (cx in 0 until checkerCount) {
                            val isLight = (cx + cy) % 2 == 0
                            drawRect(
                                color = if (isLight) Color(0xFF31244D) else Color(0xFF261B3E),
                                topLeft = Offset(cx * checkerW, cy * checkerH),
                                size = Size(checkerW + 0.5f, checkerH + 0.5f)
                            )
                        }
                    }

                    // 2. Pixel Grid Art
                    val cellW = size.width / pixelGridSize
                    val cellH = size.height / pixelGridSize
                    for (py in 0 until pixelGridSize) {
                        for (px in 0 until pixelGridSize) {
                            val argb = pixelGrid[py * pixelGridSize + px]
                            if (argb != 0) {
                                drawRect(
                                    color = Color(argb),
                                    topLeft = Offset(px * cellW, py * cellH),
                                    size = Size(cellW + 0.6f, cellH + 0.6f)
                                )
                            }
                        }
                    }

                    // Pixel line/rect rubberband preview
                    val pStart = previewPixelStart
                    val pEnd = previewPixelEnd
                    if (mode == MardiPaintMode.PIXEL && pStart != null && pEnd != null) {
                        drawLine(
                            color = Color(activeColorArgb).copy(alpha = 0.7f),
                            start = Offset((pStart.first + 0.5f) * cellW, (pStart.second + 0.5f) * cellH),
                            end = Offset((pEnd.first + 0.5f) * cellW, (pEnd.second + 0.5f) * cellH),
                            strokeWidth = cellW * brushSizePx
                        )
                    }

                    // 3. Vector Shapes Layer
                    vectorShapes.forEach { shape ->
                        drawVectorItem(shape)
                    }

                    // Active Vector Freehand / Shape Preview
                    if (mode == MardiPaintMode.VECTOR && activeVectorPoints.isNotEmpty()) {
                        drawVectorItem(
                            VectorShapeItem(
                                id = "preview_free",
                                kind = VectorShapeKind.FREEHAND,
                                points = activeVectorPoints,
                                colorArgb = activeColorArgb,
                                strokeWidth = vectorStrokeWidth,
                                filled = false
                            )
                        )
                    }
                    val vStart = previewVectorStart
                    val vEnd = previewVectorEnd
                    if (mode == MardiPaintMode.VECTOR && vStart != null && vEnd != null) {
                        val kind = when (vectorTool) {
                            VectorTool.LINE -> VectorShapeKind.LINE
                            VectorTool.RECT -> VectorShapeKind.RECT
                            VectorTool.CIRCLE -> VectorShapeKind.CIRCLE
                            VectorTool.STAR -> VectorShapeKind.STAR
                            VectorTool.TRIANGLE -> VectorShapeKind.TRIANGLE
                            else -> VectorShapeKind.LINE
                        }
                        drawVectorItem(
                            VectorShapeItem(
                                id = "preview_shape",
                                kind = kind,
                                x1 = vStart.first,
                                y1 = vStart.second,
                                x2 = vEnd.first,
                                y2 = vEnd.second,
                                colorArgb = activeColorArgb,
                                strokeWidth = vectorStrokeWidth,
                                filled = vectorFillEnabled
                            )
                        )
                    }

                    // 4. Optional Pixel Grid & Symmetry Line
                    if (mode == MardiPaintMode.PIXEL && showPixelGrid && pixelGridSize <= 32) {
                        val gridColor = Color.White.copy(alpha = 0.09f)
                        for (i in 1 until pixelGridSize) {
                            drawLine(gridColor, Offset(i * cellW, 0f), Offset(i * cellW, size.height), 1f)
                            drawLine(gridColor, Offset(0f, i * cellH), Offset(size.width, i * cellH), 1f)
                        }
                    }
                    if (mode == MardiPaintMode.PIXEL && mirrorX) {
                        drawLine(
                            color = AccentCyan.copy(alpha = 0.75f),
                            start = Offset(size.width / 2f, 0f),
                            end = Offset(size.width / 2f, size.height),
                            strokeWidth = 2.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Color Palette Strip + Custom HSV Picker toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (showCustomColorPanel) CardPurple else SurfaceElevated,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .clickable { showCustomColorPanel = !showCustomColorPanel }
                    .testTag("mardipaint_custom_color_toggle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Palette, contentDescription = "Custom color", tint = Color(activeColorArgb))
                }
            }

            MardiPaintEngine.DEFAULT_PALETTE.forEach { argb ->
                val selected = argb == activeColorArgb
                Box(
                    modifier = Modifier
                        .size(if (selected) 36.dp else 30.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) AccentCyan else Color.White.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                        .clickable {
                            activeColorArgb = argb
                            if (mode == MardiPaintMode.PIXEL && pixelTool == PixelTool.ERASER) {
                                pixelTool = PixelTool.BRUSH
                            }
                        }
                )
            }
        }

        AnimatedVisibility(visible = showCustomColorPanel) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("Оттенок и яркость", style = MaterialTheme.typography.labelMedium, color = TextLavender)
                    Slider(
                        value = customHue,
                        onValueChange = {
                            customHue = it
                            activeColorArgb = Color.hsl(customHue, 0.85f, customLight).toArgb()
                        },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(thumbColor = Color(activeColorArgb), activeTrackColor = CardPurple)
                    )
                    Slider(
                        value = customLight,
                        onValueChange = {
                            customLight = it
                            activeColorArgb = Color.hsl(customHue, 0.85f, customLight).toArgb()
                        },
                        valueRange = 0.15f..0.90f,
                        colors = SliderDefaults.colors(thumbColor = Color(activeColorArgb), activeTrackColor = AccentCyan)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Contextual Mode Controls Strip
        if (mode == MardiPaintMode.PIXEL) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(16, 32, 64).forEach { res ->
                    PaintOptionChip(
                        label = "${res}×${res}",
                        selected = pixelGridSize == res,
                        onClick = {
                            if (pixelGridSize != res) {
                                pushUndoSnapshot()
                                pixelGrid = MardiPaintEngine.resizePixelGrid(pixelGrid, pixelGridSize, res)
                                pixelGridSize = res
                                pixelVersion++
                            }
                        }
                    )
                }
                listOf(1, 2, 3).forEach { sz ->
                    PaintOptionChip(
                        label = "${sz}px",
                        selected = brushSizePx == sz,
                        onClick = { brushSizePx = sz }
                    )
                }
                PaintOptionChip(
                    label = "Зеркало",
                    icon = Icons.Rounded.SwapHoriz,
                    selected = mirrorX,
                    onClick = { mirrorX = !mirrorX }
                )
                PaintOptionChip(
                    label = "Сетка",
                    icon = Icons.Rounded.GridOn,
                    selected = showPixelGrid,
                    onClick = { showPixelGrid = !showPixelGrid }
                )
                PaintOptionChip(
                    label = "Отразить",
                    icon = Icons.Rounded.Flip,
                    selected = false,
                    onClick = {
                        pushUndoSnapshot()
                        pixelGrid = MardiPaintEngine.flipHorizontal(pixelGrid, pixelGridSize)
                        pixelVersion++
                    }
                )
                PaintOptionChip(
                    label = "90°",
                    icon = Icons.Rounded.RotateRight,
                    selected = false,
                    onClick = {
                        pushUndoSnapshot()
                        pixelGrid = MardiPaintEngine.rotate90Cw(pixelGrid, pixelGridSize)
                        pixelVersion++
                    }
                )
                PaintOptionChip(
                    label = "Очистить",
                    icon = Icons.Rounded.DeleteSweep,
                    selected = false,
                    tint = ErrorCoral,
                    onClick = {
                        pushUndoSnapshot()
                        pixelGrid = MardiPaintEngine.createEmptyGrid(pixelGridSize)
                        pixelVersion++
                    }
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaintOptionChip(
                    label = if (vectorFillEnabled) "Заливка: ВКЛ" else "Контур",
                    selected = vectorFillEnabled,
                    onClick = { vectorFillEnabled = !vectorFillEnabled }
                )
                listOf(4f to "Тонкий", 12f to "Средн.", 22f to "Толстый").forEach { (w, lbl) ->
                    PaintOptionChip(
                        label = lbl,
                        selected = vectorStrokeWidth == w,
                        onClick = { vectorStrokeWidth = w }
                    )
                }
                PaintOptionChip(
                    label = "В пиксели",
                    selected = false,
                    tint = AccentCyan,
                    onClick = {
                        if (vectorShapes.isNotEmpty()) {
                            pushUndoSnapshot()
                            pixelGrid = MardiPaintEngine.rasterizeVectorsIntoPixels(pixelGrid, pixelGridSize, vectorShapes)
                            vectorShapes = emptyList()
                            mode = MardiPaintMode.PIXEL
                            pixelVersion++
                        }
                    }
                )
                PaintOptionChip(
                    label = "Очистить",
                    icon = Icons.Rounded.DeleteSweep,
                    selected = false,
                    tint = ErrorCoral,
                    onClick = {
                        pushUndoSnapshot()
                        vectorShapes = emptyList()
                    }
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Bottom Tool Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (mode == MardiPaintMode.PIXEL) {
                PixelTool.entries.forEach { tool ->
                    val icon = when (tool) {
                        PixelTool.BRUSH -> Icons.Rounded.Brush
                        PixelTool.ERASER -> Icons.Rounded.AutoFixHigh
                        PixelTool.FILL -> Icons.Rounded.FormatColorFill
                        PixelTool.EYEDROPPER -> Icons.Rounded.Colorize
                        PixelTool.LINE -> Icons.Rounded.ShowChart
                        PixelTool.RECT -> Icons.Rounded.CropSquare
                    }
                    PaintToolButton(
                        title = tool.title,
                        icon = icon,
                        selected = pixelTool == tool,
                        tag = "mardipaint_pixel_tool_${tool.name}",
                        onClick = { pixelTool = tool }
                    )
                }
            } else {
                VectorTool.entries.forEach { tool ->
                    val icon = when (tool) {
                        VectorTool.PEN -> Icons.Rounded.Brush
                        VectorTool.LINE -> Icons.Rounded.ShowChart
                        VectorTool.RECT -> Icons.Rounded.CropSquare
                        VectorTool.CIRCLE -> Icons.Rounded.RadioButtonUnchecked
                        VectorTool.STAR -> Icons.Rounded.StarBorder
                        VectorTool.TRIANGLE -> Icons.Rounded.ShowChart
                        VectorTool.ERASER -> Icons.Rounded.AutoFixHigh
                    }
                    PaintToolButton(
                        title = tool.title,
                        icon = icon,
                        selected = vectorTool == tool,
                        tag = "mardipaint_vector_tool_${tool.name}",
                        onClick = { vectorTool = tool }
                    )
                }
            }
        }
    }
}

@Composable
private fun PaintOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    tint: Color = TextWhite
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) CardPurple else SurfaceContainerHigh,
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
        }
    }
}

@Composable
private fun PaintToolButton(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) CardPurple else SurfaceElevated,
        modifier = Modifier
            .defaultMinSize(minWidth = 68.dp, minHeight = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) AccentCyan else OutlinePurple.copy(alpha = 0.35f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) AccentCyan else TextWhite,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color.White else TextLavender
            )
        }
    }
}

private fun DrawScope.drawVectorItem(item: VectorShapeItem) {
    val w = size.width
    val h = size.height
    val scale = w / 512f
    val color = Color(item.colorArgb)
    val stroke = Stroke(
        width = (item.strokeWidth * scale).coerceAtLeast(2f),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )
    val useFill = item.filled && item.kind != VectorShapeKind.FREEHAND && item.kind != VectorShapeKind.LINE

    when (item.kind) {
        VectorShapeKind.FREEHAND -> {
            if (item.points.size == 1) {
                val p = item.points.first()
                drawCircle(color, radius = stroke.width / 2f, center = Offset(p.first * w, p.second * h))
            } else if (item.points.size > 1) {
                val path = Path().apply {
                    moveTo(item.points[0].first * w, item.points[0].second * h)
                    for (i in 1 until item.points.size) {
                        val prev = item.points[i - 1]
                        val cur = item.points[i]
                        val mx = (prev.first + cur.first) * 0.5f * w
                        val my = (prev.second + cur.second) * 0.5f * h
                        quadraticTo(prev.first * w, prev.second * h, mx, my)
                    }
                    val last = item.points.last()
                    lineTo(last.first * w, last.second * h)
                }
                drawPath(path, color = color, style = stroke)
            }
        }

        VectorShapeKind.LINE -> {
            drawLine(
                color = color,
                start = Offset(item.x1 * w, item.y1 * h),
                end = Offset(item.x2 * w, item.y2 * h),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
        }

        VectorShapeKind.RECT -> {
            val left = min(item.x1, item.x2) * w
            val top = min(item.y1, item.y2) * h
            val rw = max((max(item.x1, item.x2) - min(item.x1, item.x2)) * w, 4f)
            val rh = max((max(item.y1, item.y2) - min(item.y1, item.y2)) * h, 4f)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(12f * scale, 12f * scale),
                style = if (useFill) Fill else stroke
            )
        }

        VectorShapeKind.CIRCLE -> {
            val left = min(item.x1, item.x2) * w
            val top = min(item.y1, item.y2) * h
            val rw = max((max(item.x1, item.x2) - min(item.x1, item.x2)) * w, 4f)
            val rh = max((max(item.y1, item.y2) - min(item.y1, item.y2)) * h, 4f)
            drawOval(
                color = color,
                topLeft = Offset(left, top),
                size = Size(rw, rh),
                style = if (useFill) Fill else stroke
            )
        }

        VectorShapeKind.TRIANGLE -> {
            val left = min(item.x1, item.x2) * w
            val right = max(item.x1, item.x2) * w
            val top = min(item.y1, item.y2) * h
            val bottom = max(item.y1, item.y2) * h
            val path = Path().apply {
                moveTo((left + right) / 2f, top)
                lineTo(right, bottom)
                lineTo(left, bottom)
                close()
            }
            drawPath(path, color = color, style = if (useFill) Fill else stroke)
        }

        VectorShapeKind.STAR -> {
            val left = min(item.x1, item.x2) * w
            val right = max(item.x1, item.x2) * w
            val top = min(item.y1, item.y2) * h
            val bottom = max(item.y1, item.y2) * h
            val cx = (left + right) / 2f
            val cy = (top + bottom) / 2f
            val rx = max((right - left) / 2f, 4f)
            val ry = max((bottom - top) / 2f, 4f)
            val path = Path().apply {
                for (i in 0 until 10) {
                    val angle = -PI / 2.0 + i * (PI / 5.0)
                    val rScale = if (i % 2 == 0) 1.0f else 0.44f
                    val px = cx + (rx * rScale * cos(angle)).toFloat()
                    val py = cy + (ry * rScale * sin(angle)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(path, color = color, style = if (useFill) Fill else stroke)
        }
    }
}
