package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ProjectData
import com.example.ui.components.ExportProjectSheet
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumBg
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Preview3DScreen(
    project: ProjectData,
    onBack: () -> Unit,
    onCloneAs2D: () -> Unit,
    onFeedback: (String) -> Unit
) {
    BackHandler { onBack() }

    var yaw by remember { mutableFloatStateOf(0.55f) }
    var pitch by remember { mutableFloatStateOf(0.45f) }
    var autoSpin by remember { mutableStateOf(true) }
    var showExportSheet by remember { mutableStateOf(false) }

    LaunchedEffect(autoSpin) {
        while (autoSpin) {
            yaw += 0.02f
            delay(16L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepPlumBg, DeepPlumDark)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_from_3d")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to projects",
                            tint = TextWhite
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextWhite
                        )
                        Text(
                            text = "3D Engine Preview (v2 Roadmap)",
                            style = MaterialTheme.typography.labelMedium,
                            color = AccentCyan
                        )
                    }
                }

                IconButton(onClick = { showExportSheet = true }) {
                    Icon(Icons.Rounded.Archive, contentDescription = "Export 3D project", tint = TextWhite)
                }
            }

            // Interactive 3D Canvas Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(Color(0xFF130B24), RoundedCornerShape(28.dp))
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { autoSpin = false },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                yaw += dragAmount.x * 0.01f
                                pitch = (pitch + dragAmount.y * 0.01f).coerceIn(-1.2f, 1.2f)
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val scale = size.minDimension * 0.25f

                    data class Vec3(val x: Float, val y: Float, val z: Float)

                    fun project(v: Vec3): Offset {
                        // Rotate Y (yaw)
                        val x1 = v.x * cos(yaw) - v.z * sin(yaw)
                        val z1 = v.x * sin(yaw) + v.z * cos(yaw)
                        // Rotate X (pitch)
                        val y2 = v.y * cos(pitch) - z1 * sin(pitch)
                        val z2 = v.y * sin(pitch) + z1 * cos(pitch)
                        val dist = 3.6f / (3.6f + z2)
                        return Offset(cx + x1 * scale * dist, cy - y2 * scale * dist)
                    }

                    // Floor grid in 3D space
                    val gridColor = Color(0xFF6B4E9D).copy(alpha = 0.35f)
                    for (i in -3..3) {
                        val f = i * 0.6f
                        drawLine(
                            gridColor,
                            project(Vec3(-1.8f, -1.1f, f)),
                            project(Vec3(1.8f, -1.1f, f)),
                            2f
                        )
                        drawLine(
                            gridColor,
                            project(Vec3(f, -1.1f, -1.8f)),
                            project(Vec3(f, -1.1f, 1.8f)),
                            2f
                        )
                    }

                    // 3D Cube vertices
                    val verts = listOf(
                        Vec3(-0.85f, -0.85f, -0.85f),
                        Vec3(0.85f, -0.85f, -0.85f),
                        Vec3(0.85f, 0.85f, -0.85f),
                        Vec3(-0.85f, 0.85f, -0.85f),
                        Vec3(-0.85f, -0.85f, 0.85f),
                        Vec3(0.85f, -0.85f, 0.85f),
                        Vec3(0.85f, 0.85f, 0.85f),
                        Vec3(-0.85f, 0.85f, 0.85f)
                    )
                    val projected = verts.map(::project)

                    // Shaded translucent front/top faces
                    val face = Path().apply {
                        moveTo(projected[4].x, projected[4].y)
                        lineTo(projected[5].x, projected[5].y)
                        lineTo(projected[6].x, projected[6].y)
                        lineTo(projected[7].x, projected[7].y)
                        close()
                    }
                    drawPath(face, Color(0xFF38BDF8).copy(alpha = 0.16f))

                    val edges = listOf(
                        0 to 1, 1 to 2, 2 to 3, 3 to 0,
                        4 to 5, 5 to 6, 6 to 7, 7 to 4,
                        0 to 4, 1 to 5, 2 to 6, 3 to 7
                    )
                    edges.forEach { (a, b) ->
                        drawLine(
                            color = AccentCyan,
                            start = projected[a],
                            end = projected[b],
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                    }
                    projected.forEach { pt ->
                        drawCircle(Color.White, 7f, pt)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceElevated.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Drag to orbit 3D mesh",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextLavender,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Bottom v1 Notice & Actions
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = SurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = AccentCyan)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "2D Only in Version 1",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Full 3D visual scripting and physics arrive in Pocket Next v2. Right now you can orbit this 3D scene, export it as .Nexttrobat, or clone it into a playable 2D project.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextLavender
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onCloneAs2D,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("clone_3d_to_2d_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit as 2D")
                        }
                        OutlinedButton(
                            onClick = { showExportSheet = true },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Archive, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export", color = TextWhite)
                        }
                    }
                }
            }
        }
    }

    if (showExportSheet) {
        ExportProjectSheet(
            project = project,
            onDismiss = { showExportSheet = false },
            onFeedback = onFeedback
        )
    }
}
