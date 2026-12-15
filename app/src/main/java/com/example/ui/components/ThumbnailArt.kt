package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.SpriteShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ProjectThumbnail(
    thumbnailKey: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    if (thumbnailKey.startsWith("content://") || thumbnailKey.startsWith("file://")) {
        AsyncImage(
            model = Uri.parse(thumbnailKey),
            contentDescription = "Project thumbnail",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(shape)
                .background(Color(0xFF1F1638))
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(Color(0xFF1F1638))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (thumbnailKey) {
                    "seal" -> drawSealMascot()
                    "guinea_pig" -> drawGuineaPigMascot()
                    "rocket" -> drawRocketThumbnail()
                    "cube" -> drawCubeThumbnail()
                    "gem" -> drawGemThumbnail()
                    else -> drawStarThumbnail()
                }
            }
        }
    }
}

private fun DrawScope.drawSealMascot() {
    // Icy sky-blue background matching New project 1 thumbnail vibe
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFD6E9FA), Color(0xFFB7D6F2))
        )
    )
    val cx = size.width * 0.5f
    val cy = size.height * 0.56f
    val r = size.minDimension * 0.38f

    // Body
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color(0xFFF3F6FA), Color(0xFFB0BCC9)),
            center = Offset(cx, cy),
            radius = r * 1.4f
        ),
        topLeft = Offset(cx - r * 1.05f, cy - r * 0.85f),
        size = Size(r * 2.1f, r * 1.9f)
    )
    // Cute spots
    val spotColor = Color(0xFF64748B).copy(alpha = 0.45f)
    drawCircle(spotColor, r * 0.12f, Offset(cx - r * 0.6f, cy + r * 0.2f))
    drawCircle(spotColor, r * 0.09f, Offset(cx + r * 0.58f, cy + r * 0.3f))
    drawCircle(spotColor, r * 0.08f, Offset(cx - r * 0.45f, cy + r * 0.55f))
    drawCircle(spotColor, r * 0.1f, Offset(cx + r * 0.4f, cy + r * 0.58f))

    // Head
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1)),
            center = Offset(cx, cy - r * 0.42f),
            radius = r * 0.72f
        ),
        radius = r * 0.65f,
        center = Offset(cx, cy - r * 0.35f)
    )
    // Big dark glossy eyes
    val eyeY = cy - r * 0.42f
    drawCircle(Color(0xFF111827), r * 0.15f, Offset(cx - r * 0.25f, eyeY))
    drawCircle(Color(0xFF111827), r * 0.15f, Offset(cx + r * 0.25f, eyeY))
    drawCircle(Color.White, r * 0.045f, Offset(cx - r * 0.29f, eyeY - r * 0.05f))
    drawCircle(Color.White, r * 0.045f, Offset(cx + r * 0.21f, eyeY - r * 0.05f))
    // Nose & smile
    drawOval(
        Color(0xFF1E293B),
        topLeft = Offset(cx - r * 0.1f, cy - r * 0.22f),
        size = Size(r * 0.2f, r * 0.13f)
    )
    // Whiskers
    val whiskerColor = Color(0xFF475569).copy(alpha = 0.6f)
    drawLine(whiskerColor, Offset(cx - r * 0.22f, cy - r * 0.14f), Offset(cx - r * 0.56f, cy - r * 0.2f), 2f)
    drawLine(whiskerColor, Offset(cx - r * 0.22f, cy - r * 0.08f), Offset(cx - r * 0.56f, cy - r * 0.06f), 2f)
    drawLine(whiskerColor, Offset(cx + r * 0.22f, cy - r * 0.14f), Offset(cx + r * 0.56f, cy - r * 0.2f), 2f)
    drawLine(whiskerColor, Offset(cx + r * 0.22f, cy - r * 0.08f), Offset(cx + r * 0.56f, cy - r * 0.06f), 2f)
}

private fun DrawScope.drawGuineaPigMascot() {
    // Warm golden-dark frame matching New project 2 guinea pig vibe
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF1E293B), Color(0xFF0F172A))
        )
    )
    val cx = size.width * 0.5f
    val cy = size.height * 0.54f
    val r = size.minDimension * 0.42f

    // Plump calico body/head
    drawOval(
        color = Color(0xFFFDFBF7),
        topLeft = Offset(cx - r * 0.95f, cy - r * 0.72f),
        size = Size(r * 1.9f, r * 1.45f)
    )
    // Ginger left patch
    drawArc(
        color = Color(0xFFD97706),
        startAngle = 120f,
        sweepAngle = 140f,
        useCenter = true,
        topLeft = Offset(cx - r * 0.95f, cy - r * 0.72f),
        size = Size(r * 1.3f, r * 1.25f)
    )
    // Dark brown right patch
    drawArc(
        color = Color(0xFF292524),
        startAngle = -55f,
        sweepAngle = 125f,
        useCenter = true,
        topLeft = Offset(cx - r * 0.2f, cy - r * 0.72f),
        size = Size(r * 1.15f, r * 1.2f)
    )
    // Floppy ears
    drawOval(Color(0xFFB45309), Offset(cx - r * 0.88f, cy - r * 0.56f), Size(r * 0.34f, r * 0.42f))
    drawOval(Color(0xFF1C1917), Offset(cx + r * 0.54f, cy - r * 0.56f), Size(r * 0.34f, r * 0.42f))
    // Cute eyes
    drawCircle(Color(0xFF111827), r * 0.1f, Offset(cx - r * 0.34f, cy - r * 0.15f))
    drawCircle(Color(0xFF111827), r * 0.1f, Offset(cx + r * 0.34f, cy - r * 0.15f))
    drawCircle(Color.White, r * 0.035f, Offset(cx - r * 0.36f, cy - r * 0.18f))
    drawCircle(Color.White, r * 0.035f, Offset(cx + r * 0.32f, cy - r * 0.18f))
    // Pink nose & friendly smile
    drawOval(Color(0xFFFDA4AF), Offset(cx - r * 0.12f, cy - r * 0.02f), Size(r * 0.24f, r * 0.16f))
    drawArc(
        color = Color(0xFF334155),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.22f, cy + r * 0.08f),
        size = Size(r * 0.44f, r * 0.22f),
        style = Stroke(width = 4f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawRocketThumbnail() {
    drawRect(Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF312E81))))
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = size.minDimension * 0.3f
    // Stars
    drawCircle(Color.White.copy(alpha = 0.7f), 2.5f, Offset(cx - r * 1.1f, cy - r))
    drawCircle(Color(0xFF38BDF8), 3f, Offset(cx + r * 1.0f, cy - r * 0.8f))
    drawCircle(Color.White.copy(alpha = 0.5f), 2f, Offset(cx - r * 0.9f, cy + r))

    rotate(-35f, pivot = Offset(cx, cy)) {
        // Flame
        val flame = Path().apply {
            moveTo(cx - r * 0.22f, cy + r * 0.55f)
            lineTo(cx, cy + r * 1.15f)
            lineTo(cx + r * 0.22f, cy + r * 0.55f)
            close()
        }
        drawPath(flame, Color(0xFFF59E0B))
        // Fins
        drawPath(Path().apply {
            moveTo(cx - r * 0.35f, cy + r * 0.1f)
            lineTo(cx - r * 0.65f, cy + r * 0.65f)
            lineTo(cx - r * 0.25f, cy + r * 0.55f)
            close()
        }, Color(0xFFEC4899))
        drawPath(Path().apply {
            moveTo(cx + r * 0.35f, cy + r * 0.1f)
            lineTo(cx + r * 0.65f, cy + r * 0.65f)
            lineTo(cx + r * 0.25f, cy + r * 0.55f)
            close()
        }, Color(0xFFEC4899))
        // Body
        drawOval(Color(0xFFF8FAFC), Offset(cx - r * 0.38f, cy - r * 0.85f), Size(r * 0.76f, r * 1.5f))
        // Window
        drawCircle(Color(0xFF38BDF8), r * 0.2f, Offset(cx, cy - r * 0.18f))
        drawCircle(Color.White, r * 0.2f, Offset(cx, cy - r * 0.18f), style = Stroke(3f))
    }
}

private fun DrawScope.drawCubeThumbnail() {
    drawRect(Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF3B0764))))
    val cx = size.width * 0.5f
    val cy = size.height * 0.52f
    val r = size.minDimension * 0.32f
    val top = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + r * 0.88f, cy - r * 0.45f)
        lineTo(cx, cy + r * 0.08f)
        lineTo(cx - r * 0.88f, cy - r * 0.45f)
        close()
    }
    val left = Path().apply {
        moveTo(cx - r * 0.88f, cy - r * 0.45f)
        lineTo(cx, cy + r * 0.08f)
        lineTo(cx, cy + r)
        lineTo(cx - r * 0.88f, cy + r * 0.45f)
        close()
    }
    val right = Path().apply {
        moveTo(cx + r * 0.88f, cy - r * 0.45f)
        lineTo(cx, cy + r * 0.08f)
        lineTo(cx, cy + r)
        lineTo(cx + r * 0.88f, cy + r * 0.45f)
        close()
    }
    drawPath(top, Color(0xFF38BDF8))
    drawPath(left, Color(0xFF7C3AED))
    drawPath(right, Color(0xFF2563EB))
}

private fun DrawScope.drawGemThumbnail() {
    drawRect(Brush.linearGradient(listOf(Color(0xFF1F1235), Color(0xFF581C87))))
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = size.minDimension * 0.34f
    val diamond = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + r * 0.85f, cy)
        lineTo(cx, cy + r)
        lineTo(cx - r * 0.85f, cy)
        close()
    }
    drawPath(diamond, Color(0xFFEC4899))
    drawPath(diamond, Color(0xFFFBCFE8), style = Stroke(3f))
}

private fun DrawScope.drawStarThumbnail() {
    drawRect(Brush.linearGradient(listOf(Color(0xFF2E1065), Color(0xFF4C1D95))))
    drawStarShape(
        cx = size.width * 0.5f,
        cy = size.height * 0.5f,
        outerR = size.minDimension * 0.34f,
        color = Color(0xFFFACC15)
    )
}

fun DrawScope.drawSpriteShape(
    shape: SpriteShape,
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color
) {
    when (shape) {
        SpriteShape.SEAL -> {
            drawCircle(color, radius * 0.95f, Offset(cx, cy))
            drawCircle(Color.White.copy(alpha = 0.6f), radius * 0.72f, Offset(cx, cy + radius * 0.1f))
            drawCircle(Color(0xFF111827), radius * 0.15f, Offset(cx - radius * 0.28f, cy - radius * 0.15f))
            drawCircle(Color(0xFF111827), radius * 0.15f, Offset(cx + radius * 0.28f, cy - radius * 0.15f))
            drawOval(Color(0xFF1E293B), Offset(cx - radius * 0.12f, cy + radius * 0.02f), Size(radius * 0.24f, radius * 0.14f))
        }
        SpriteShape.GUINEA_PIG -> {
            drawOval(Color(0xFFFDFBF7), Offset(cx - radius, cy - radius * 0.78f), Size(radius * 2f, radius * 1.56f))
            drawCircle(color, radius * 0.45f, Offset(cx - radius * 0.45f, cy - radius * 0.2f))
            drawCircle(Color(0xFF111827), radius * 0.12f, Offset(cx - radius * 0.35f, cy - radius * 0.12f))
            drawCircle(Color(0xFF111827), radius * 0.12f, Offset(cx + radius * 0.35f, cy - radius * 0.12f))
            drawOval(Color(0xFFFDA4AF), Offset(cx - radius * 0.12f, cy + radius * 0.05f), Size(radius * 0.24f, radius * 0.14f))
        }
        SpriteShape.ROCKET -> {
            val body = Path().apply {
                moveTo(cx + radius, cy)
                lineTo(cx - radius * 0.65f, cy - radius * 0.65f)
                lineTo(cx - radius * 0.35f, cy)
                lineTo(cx - radius * 0.65f, cy + radius * 0.65f)
                close()
            }
            drawPath(body, color)
            drawPath(body, Color.White.copy(alpha = 0.8f), style = Stroke(3f))
            drawCircle(Color.White, radius * 0.2f, Offset(cx + radius * 0.15f, cy))
        }
        SpriteShape.STAR -> {
            drawStarShape(cx, cy, radius, color)
        }
        SpriteShape.ORB -> {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White, color, color.copy(alpha = 0.7f)),
                    center = Offset(cx - radius * 0.25f, cy - radius * 0.25f),
                    radius = radius * 1.2f
                ),
                radius = radius,
                center = Offset(cx, cy)
            )
        }
        SpriteShape.GEM -> {
            val gem = Path().apply {
                moveTo(cx, cy - radius)
                lineTo(cx + radius * 0.82f, cy)
                lineTo(cx, cy + radius)
                lineTo(cx - radius * 0.82f, cy)
                close()
            }
            drawPath(gem, color)
            drawPath(gem, Color.White.copy(alpha = 0.7f), style = Stroke(3f))
        }
        SpriteShape.BOX -> {
            drawRoundRect(
                color = color,
                topLeft = Offset(cx - radius * 0.82f, cy - radius * 0.82f),
                size = Size(radius * 1.64f, radius * 1.64f),
                cornerRadius = CornerRadius(radius * 0.28f, radius * 0.28f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.65f),
                topLeft = Offset(cx - radius * 0.82f, cy - radius * 0.82f),
                size = Size(radius * 1.64f, radius * 1.64f),
                cornerRadius = CornerRadius(radius * 0.28f, radius * 0.28f),
                style = Stroke(3f)
            )
        }
    }
}

private fun DrawScope.drawStarShape(cx: Float, cy: Float, outerR: Float, color: Color) {
    val innerR = outerR * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = (i * 36.0 - 90.0) * PI / 180.0
        val px = cx + (r * cos(angle)).toFloat()
        val py = cy + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color)
    drawPath(path, Color.White.copy(alpha = 0.65f), style = Stroke(2.5f))
}
