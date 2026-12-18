package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.engine.RuntimeButton
import com.example.engine.RuntimeJoystick
import com.example.engine.StageState
import com.example.model.SpriteShape
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.BlockJoystickEmerald
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextWhite
import kotlin.math.hypot
import kotlin.math.roundToInt

fun DrawScope.drawSpriteVisual(
    shape: SpriteShape,
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color,
    customBitmap: ImageBitmap?
) {
    if (customBitmap != null) {
        val side = (radius * 2.1f).roundToInt().coerceAtLeast(16)
        val left = (cx - side / 2f).roundToInt()
        val top = (cy - side / 2f).roundToInt()
        drawImage(
            image = customBitmap,
            dstOffset = IntOffset(left, top),
            dstSize = IntSize(side, side)
        )
    } else {
        drawSpriteShape(
            shape = shape,
            cx = cx,
            cy = cy,
            radius = radius,
            color = color
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoxScope.StageControlsOverlay(
    stageState: StageState,
    onJoystickInput: (targetSpriteId: String, dx: Float, dy: Float) -> Unit,
    onButtonPressed: (String) -> Unit,
    compactMode: Boolean = false
) {
    if (!stageState.isRunning) return

    if (stageState.joysticks.isNotEmpty()) {
        val primaryStick = stageState.joysticks.first()
        VirtualJoystickPad(
            joystick = primaryStick,
            compactMode = compactMode,
            onMove = { dx, dy -> onJoystickInput(primaryStick.targetSpriteId, dx, dy) },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .let { if (!compactMode) it.navigationBarsPadding() else it }
                .padding(
                    start = if (compactMode) 12.dp else 20.dp,
                    bottom = if (compactMode) 12.dp else 56.dp
                )
        )
    }

    if (stageState.buttons.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .let { if (!compactMode) it.navigationBarsPadding() else it }
                .padding(
                    end = if (compactMode) 12.dp else 20.dp,
                    bottom = if (compactMode) 16.dp else 62.dp
                )
        ) {
            stageState.buttons.forEach { btn ->
                ArcadeVirtualButton(
                    button = btn,
                    compactMode = compactMode,
                    onClick = { onButtonPressed(btn.label) }
                )
            }
        }
    }
}

@Composable
private fun VirtualJoystickPad(
    joystick: RuntimeJoystick,
    compactMode: Boolean,
    onMove: (dx: Float, dy: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val padSize = if (compactMode) 96.dp else 124.dp
    var knobOffset by remember(joystick.id) { mutableStateOf(Offset.Zero) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.testTag("virtual_joystick_${joystick.targetSpriteId}")
    ) {
        Box(
            modifier = Modifier
                .size(padSize)
                .clip(CircleShape)
                .pointerInput(joystick.id) {
                    val maxRadius = (size.width / 2f) * 0.72f
                    detectDragGestures(
                        onDragStart = { start ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val delta = start - center
                            val dist = hypot(delta.x, delta.y)
                            val clamped = if (dist > maxRadius && dist > 0f) {
                                Offset(delta.x / dist * maxRadius, delta.y / dist * maxRadius)
                            } else delta
                            knobOffset = clamped
                            onMove(
                                (clamped.x / maxRadius).coerceIn(-1f, 1f),
                                (-clamped.y / maxRadius).coerceIn(-1f, 1f)
                            )
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val next = knobOffset + dragAmount
                            val dist = hypot(next.x, next.y)
                            val clamped = if (dist > maxRadius && dist > 0f) {
                                Offset(next.x / dist * maxRadius, next.y / dist * maxRadius)
                            } else next
                            knobOffset = clamped
                            onMove(
                                (clamped.x / maxRadius).coerceIn(-1f, 1f),
                                (-clamped.y / maxRadius).coerceIn(-1f, 1f)
                            )
                        },
                        onDragEnd = {
                            knobOffset = Offset.Zero
                            onMove(0f, 0f)
                        },
                        onDragCancel = {
                            knobOffset = Offset.Zero
                            onMove(0f, 0f)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = DeepPlumDark.copy(alpha = 0.62f),
                    radius = r * 0.96f,
                    center = center
                )
                drawCircle(
                    color = BlockJoystickEmerald.copy(alpha = 0.75f),
                    radius = r * 0.94f,
                    center = center,
                    style = Stroke(width = 3f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.16f),
                    radius = r * 0.55f,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
                val knobCenter = center + knobOffset
                drawCircle(
                    color = AccentCyan.copy(alpha = 0.88f),
                    radius = r * 0.34f,
                    center = knobCenter
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = r * 0.34f,
                    center = knobCenter,
                    style = Stroke(width = 2.5f)
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SurfaceElevated.copy(alpha = 0.78f)
        ) {
            Text(
                text = joystick.label,
                style = MaterialTheme.typography.labelSmall,
                color = TextWhite,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ArcadeVirtualButton(
    button: RuntimeButton,
    compactMode: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(button.colorHex).copy(alpha = 0.92f),
        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.7f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .defaultMinSize(minWidth = if (compactMode) 60.dp else 72.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("virtual_button_${button.label}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = if (compactMode) 12.dp else 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = button.label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
        }
    }
}
