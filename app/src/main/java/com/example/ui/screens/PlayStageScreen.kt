package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.GameRuntime
import com.example.model.ProjectData
import com.example.ui.components.StageControlsOverlay
import com.example.ui.components.drawSpriteVisual
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoogleSansFontFamily
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextWhite
import com.example.util.rememberSpriteImageBitmap
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun PlayStageScreen(
    project: ProjectData,
    onStopAndBack: () -> Unit
) {
    BackHandler { onStopAndBack() }

    val scope = rememberCoroutineScope()
    val runtime = remember { GameRuntime(scope) }
    val stageState by runtime.state.collectAsStateWithLifecycle()
    val textMeasurer = rememberTextMeasurer()
    val spriteBitmaps = project.sprites.associate { spr ->
        spr.id to rememberSpriteImageBitmap(spr.imageUri)
    }

    LaunchedEffect(project.id) {
        runtime.start(project)
    }

    DisposableEffect(Unit) {
        onDispose {
            runtime.stop()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(stageState.stageColorHex))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(stageState.sprites.size) {
                    detectTapGestures { tapOffset ->
                        val halfW = size.width / 2f
                        val halfH = size.height / 2f
                        val scale = minOf(halfW, halfH) / 100f

                        val hitSprite = stageState.sprites.asReversed().firstOrNull { spr ->
                            if (!spr.visible) return@firstOrNull false
                            val sx = halfW + spr.x * scale
                            val sy = halfH - spr.y * scale
                            val hitRadius = (28f * (spr.sizePercent / 100f)).coerceAtLeast(24f) * (scale / 3f).coerceAtLeast(1.2f)
                            hypot(tapOffset.x - sx, tapOffset.y - sy) <= hitRadius * 1.4f
                        }
                        if (hitSprite != null) {
                            runtime.onSpriteTapped(hitSprite.id)
                        }
                        runtime.onScreenTapped()
                    }
                }
        ) {
            val shakeDx = if (stageState.shakeIntensity > 0.2f) {
                (Random.nextFloat() * 2f - 1f) * stageState.shakeIntensity * 2.4f
            } else 0f
            val shakeDy = if (stageState.shakeIntensity > 0.2f) {
                (Random.nextFloat() * 2f - 1f) * stageState.shakeIntensity * 2.4f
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
                    val radius = (18f * unitScale * (sprite.sizePercent / 100f)).coerceIn(22f, 160f)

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
                        drawSpeechBubble(textMeasurer, speech, sx, sy - radius - 14f)
                    }
                }
            }
        }

        // Virtual Joysticks & On-Screen Arcade Buttons
        StageControlsOverlay(
            stageState = stageState,
            onJoystickInput = runtime::onJoystickInput,
            onButtonPressed = runtime::onVirtualButtonPressed,
            compactMode = false
        )

        // Top HUD: Score & Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceElevated.copy(alpha = 0.9f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SCORE",
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentCyan
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${stageState.score}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = TextWhite
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceElevated.copy(alpha = 0.9f)
                ) {
                    IconButton(
                        onClick = { runtime.start(project) },
                        modifier = Modifier.testTag("restart_stage_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Restart game", tint = TextWhite)
                    }
                }

                Button(
                    onClick = onStopAndBack,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCoral, contentColor = DeepPlumDark),
                    modifier = Modifier.testTag("stop_stage_button")
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Stop", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (stageState.joysticks.isEmpty() && stageState.buttons.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardPurple.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    text = "Playing: ${project.name} • Tap sprites to trigger events",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextWhite,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawSpeechBubble(
    textMeasurer: TextMeasurer,
    text: String,
    anchorX: Float,
    anchorBottomY: Float
) {
    val measured = textMeasurer.measure(
        text = text,
        style = TextStyle(color = Color(0xFF1E1B4B), fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = GoogleSansFontFamily)
    )
    val padH = 18f
    val padV = 10f
    val boxW = measured.size.width + padH * 2
    val boxH = measured.size.height + padV * 2
    val left = (anchorX - boxW / 2f).coerceIn(12f, (size.width - boxW - 12f).coerceAtLeast(12f))
    val top = (anchorBottomY - boxH).coerceAtLeast(12f)

    drawRoundRect(
        color = Color.White,
        topLeft = Offset(left, top),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(20f, 20f)
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(left + padH, top + padV)
    )
}
