package com.example.paint

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.net.Uri
import com.example.util.SpriteArtBridge
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class MardiPaintMode(val title: String) {
    PIXEL("Пиксель"),
    VECTOR("Вектор")
}

enum class PixelTool(val title: String) {
    BRUSH("Кисть"),
    ERASER("Ластик"),
    FILL("Заливка"),
    EYEDROPPER("Пипетка"),
    LINE("Линия"),
    RECT("Квадрат")
}

enum class VectorTool(val title: String) {
    PEN("Перо"),
    LINE("Линия"),
    RECT("Квадрат"),
    CIRCLE("Круг"),
    STAR("Звезда"),
    TRIANGLE("Треуг."),
    ERASER("Ластик")
}

enum class VectorShapeKind {
    FREEHAND,
    LINE,
    RECT,
    CIRCLE,
    STAR,
    TRIANGLE
}

data class VectorShapeItem(
    val id: String,
    val kind: VectorShapeKind,
    val points: List<Pair<Float, Float>> = emptyList(),
    val x1: Float = 0f,
    val y1: Float = 0f,
    val x2: Float = 0f,
    val y2: Float = 0f,
    val colorArgb: Int,
    val strokeWidth: Float = 10f,
    val filled: Boolean = false
)

object MardiPaintEngine {

    val DEFAULT_PALETTE: List<Int> = listOf(
        0xFF000000.toInt(), // Black
        0xFFFFFFFF.toInt(), // White
        0xFFEF4444.toInt(), // Red
        0xFFF97316.toInt(), // Orange
        0xFFFACC15.toInt(), // Yellow
        0xFF22C55E.toInt(), // Green
        0xFF10B981.toInt(), // Emerald
        0xFF06B6D4.toInt(), // Cyan
        0xFF3B82F6.toInt(), // Blue
        0xFF6366F1.toInt(), // Indigo
        0xFFA855F7.toInt(), // Purple
        0xFFEC4899.toInt(), // Pink
        0xFFFDA4AF.toInt(), // Peach/Rose
        0xFF92400E.toInt(), // Brown
        0xFF94A3B8.toInt(), // Silver
        0xFF334155.toInt()  // Slate
    )

    fun createEmptyGrid(size: Int): IntArray = IntArray(size * size)

    fun bitmapToPixelGrid(bitmap: Bitmap, targetSize: Int): IntArray {
        val scaled = if (bitmap.width == targetSize && bitmap.height == targetSize) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, targetSize, targetSize, false)
        }
        val pixels = IntArray(targetSize * targetSize)
        scaled.getPixels(pixels, 0, targetSize, 0, 0, targetSize, targetSize)
        if (scaled !== bitmap) scaled.recycle()
        return pixels
    }

    fun resizePixelGrid(grid: IntArray, oldSize: Int, newSize: Int): IntArray {
        if (oldSize == newSize) return grid.copyOf()
        val next = IntArray(newSize * newSize)
        for (ny in 0 until newSize) {
            val oy = (ny * oldSize) / newSize
            for (nx in 0 until newSize) {
                val ox = (nx * oldSize) / newSize
                next[ny * newSize + nx] = grid[oy * oldSize + ox]
            }
        }
        return next
    }

    fun paintPixelBrush(
        grid: IntArray,
        gridSize: Int,
        cx: Int,
        cy: Int,
        brushSize: Int,
        colorArgb: Int,
        mirrorX: Boolean
    ) {
        val halfLow = (brushSize - 1) / 2
        val halfHigh = brushSize / 2
        for (dy in -halfLow..halfHigh) {
            for (dx in -halfLow..halfHigh) {
                setPixelSafe(grid, gridSize, cx + dx, cy + dy, colorArgb)
                if (mirrorX) {
                    val mx = (gridSize - 1) - (cx + dx)
                    setPixelSafe(grid, gridSize, mx, cy + dy, colorArgb)
                }
            }
        }
    }

    private fun setPixelSafe(grid: IntArray, gridSize: Int, x: Int, y: Int, colorArgb: Int) {
        if (x in 0 until gridSize && y in 0 until gridSize) {
            grid[y * gridSize + x] = colorArgb
        }
    }

    fun floodFillPixels(
        grid: IntArray,
        gridSize: Int,
        startX: Int,
        startY: Int,
        replacementColor: Int
    ): Boolean {
        if (startX !in 0 until gridSize || startY !in 0 until gridSize) return false
        val targetColor = grid[startY * gridSize + startX]
        if (targetColor == replacementColor) return false

        val queue = ArrayDeque<Int>()
        queue.addLast(startY * gridSize + startX)
        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            if (grid[idx] != targetColor) continue
            grid[idx] = replacementColor
            val x = idx % gridSize
            val y = idx / gridSize
            if (x > 0 && grid[idx - 1] == targetColor) queue.addLast(idx - 1)
            if (x < gridSize - 1 && grid[idx + 1] == targetColor) queue.addLast(idx + 1)
            if (y > 0 && grid[idx - gridSize] == targetColor) queue.addLast(idx - gridSize)
            if (y < gridSize - 1 && grid[idx + gridSize] == targetColor) queue.addLast(idx + gridSize)
        }
        return true
    }

    fun drawPixelLine(
        grid: IntArray,
        gridSize: Int,
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
        brushSize: Int,
        colorArgb: Int,
        mirrorX: Boolean
    ) {
        var cx = x0
        var cy = y0
        val dx = abs(x1 - x0)
        val sx = if (x0 < x1) 1 else -1
        val dy = -abs(y1 - y0)
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            paintPixelBrush(grid, gridSize, cx, cy, brushSize, colorArgb, mirrorX)
            if (cx == x1 && cy == y1) break
            val e2 = 2 * err
            if (e2 >= dy) {
                err += dy
                cx += sx
            }
            if (e2 <= dx) {
                err += dx
                cy += sy
            }
        }
    }

    fun drawPixelRect(
        grid: IntArray,
        gridSize: Int,
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
        brushSize: Int,
        colorArgb: Int,
        mirrorX: Boolean,
        filled: Boolean = false
    ) {
        val minX = min(x0, x1).coerceIn(0, gridSize - 1)
        val maxX = max(x0, x1).coerceIn(0, gridSize - 1)
        val minY = min(y0, y1).coerceIn(0, gridSize - 1)
        val maxY = max(y0, y1).coerceIn(0, gridSize - 1)
        if (filled) {
            for (py in minY..maxY) {
                for (px in minX..maxX) {
                    paintPixelBrush(grid, gridSize, px, py, 1, colorArgb, mirrorX)
                }
            }
        } else {
            drawPixelLine(grid, gridSize, minX, minY, maxX, minY, brushSize, colorArgb, mirrorX)
            drawPixelLine(grid, gridSize, minX, maxY, maxX, maxY, brushSize, colorArgb, mirrorX)
            drawPixelLine(grid, gridSize, minX, minY, minX, maxY, brushSize, colorArgb, mirrorX)
            drawPixelLine(grid, gridSize, maxX, minY, maxX, maxY, brushSize, colorArgb, mirrorX)
        }
    }

    fun flipHorizontal(grid: IntArray, gridSize: Int): IntArray {
        val out = IntArray(grid.size)
        for (y in 0 until gridSize) {
            for (x in 0 until gridSize) {
                out[y * gridSize + (gridSize - 1 - x)] = grid[y * gridSize + x]
            }
        }
        return out
    }

    fun rotate90Cw(grid: IntArray, gridSize: Int): IntArray {
        val out = IntArray(grid.size)
        for (y in 0 until gridSize) {
            for (x in 0 until gridSize) {
                val nx = gridSize - 1 - y
                val ny = x
                out[ny * gridSize + nx] = grid[y * gridSize + x]
            }
        }
        return out
    }

    fun findHitVectorShapeIndex(shapes: List<VectorShapeItem>, nx: Float, ny: Float): Int {
        for (i in shapes.indices.reversed()) {
            val item = shapes[i]
            when (item.kind) {
                VectorShapeKind.FREEHAND -> {
                    if (item.points.any { (px, py) -> hypot(px - nx, py - ny) <= 0.065f }) {
                        return i
                    }
                }
                VectorShapeKind.LINE -> {
                    val mx = (item.x1 + item.x2) / 2f
                    val my = (item.y1 + item.y2) / 2f
                    val half = max(hypot(item.x2 - item.x1, item.y2 - item.y1) / 2f, 0.06f)
                    if (hypot(nx - mx, ny - my) <= half + 0.04f) return i
                }
                else -> {
                    val minX = min(item.x1, item.x2) - 0.04f
                    val maxX = max(item.x1, item.x2) + 0.04f
                    val minY = min(item.y1, item.y2) - 0.04f
                    val maxY = max(item.y1, item.y2) + 0.04f
                    if (nx in minX..maxX && ny in minY..maxY) return i
                }
            }
        }
        return -1
    }

    fun renderVectorShapesToCanvas(
        canvas: AndroidCanvas,
        width: Float,
        height: Float,
        shapes: List<VectorShapeItem>
    ) {
        val scale = width / 512f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        shapes.forEach { item ->
            paint.color = item.colorArgb
            paint.strokeWidth = (item.strokeWidth * scale).coerceAtLeast(1.5f)
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            paint.style = if (item.filled && item.kind != VectorShapeKind.FREEHAND && item.kind != VectorShapeKind.LINE) {
                Paint.Style.FILL
            } else {
                Paint.Style.STROKE
            }

            when (item.kind) {
                VectorShapeKind.FREEHAND -> {
                    if (item.points.size == 1) {
                        val p = item.points.first()
                        paint.style = Paint.Style.FILL
                        canvas.drawCircle(p.first * width, p.second * height, paint.strokeWidth / 2f, paint)
                    } else if (item.points.size > 1) {
                        val path = AndroidPath()
                        path.moveTo(item.points[0].first * width, item.points[0].second * height)
                        for (idx in 1 until item.points.size) {
                            val prev = item.points[idx - 1]
                            val cur = item.points[idx]
                            val midX = (prev.first + cur.first) * 0.5f * width
                            val midY = (prev.second + cur.second) * 0.5f * height
                            path.quadTo(prev.first * width, prev.second * height, midX, midY)
                        }
                        val last = item.points.last()
                        path.lineTo(last.first * width, last.second * height)
                        canvas.drawPath(path, paint)
                    }
                }

                VectorShapeKind.LINE -> {
                    canvas.drawLine(item.x1 * width, item.y1 * height, item.x2 * width, item.y2 * height, paint)
                }

                VectorShapeKind.RECT -> {
                    val rect = RectF(
                        min(item.x1, item.x2) * width,
                        min(item.y1, item.y2) * height,
                        max(item.x1, item.x2) * width,
                        max(item.y1, item.y2) * height
                    )
                    canvas.drawRoundRect(rect, 12f * scale, 12f * scale, paint)
                }

                VectorShapeKind.CIRCLE -> {
                    val rect = RectF(
                        min(item.x1, item.x2) * width,
                        min(item.y1, item.y2) * height,
                        max(item.x1, item.x2) * width,
                        max(item.y1, item.y2) * height
                    )
                    canvas.drawOval(rect, paint)
                }

                VectorShapeKind.TRIANGLE -> {
                    val left = min(item.x1, item.x2) * width
                    val right = max(item.x1, item.x2) * width
                    val top = min(item.y1, item.y2) * height
                    val bottom = max(item.y1, item.y2) * height
                    val path = AndroidPath().apply {
                        moveTo((left + right) / 2f, top)
                        lineTo(right, bottom)
                        lineTo(left, bottom)
                        close()
                    }
                    canvas.drawPath(path, paint)
                }

                VectorShapeKind.STAR -> {
                    val left = min(item.x1, item.x2) * width
                    val right = max(item.x1, item.x2) * width
                    val top = min(item.y1, item.y2) * height
                    val bottom = max(item.y1, item.y2) * height
                    val cx = (left + right) / 2f
                    val cy = (top + bottom) / 2f
                    val rx = max((right - left) / 2f, 4f)
                    val ry = max((bottom - top) / 2f, 4f)
                    val path = AndroidPath()
                    for (i in 0 until 10) {
                        val angle = -PI / 2.0 + i * (PI / 5.0)
                        val rScale = if (i % 2 == 0) 1.0f else 0.44f
                        val px = cx + (rx * rScale * cos(angle)).toFloat()
                        val py = cy + (ry * rScale * sin(angle)).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    canvas.drawPath(path, paint)
                }
            }
        }
    }

    fun renderCompositeBitmap(
        outputSize: Int = 512,
        pixelGrid: IntArray,
        pixelGridSize: Int,
        vectorShapes: List<VectorShapeItem>
    ): Bitmap {
        val out = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(out)

        // 1. Crisp nearest-neighbor pixel art layer
        val smallBmp = Bitmap.createBitmap(pixelGridSize, pixelGridSize, Bitmap.Config.ARGB_8888)
        smallBmp.setPixels(pixelGrid, 0, pixelGridSize, 0, 0, pixelGridSize, pixelGridSize)
        val pixelPaint = Paint().apply { isFilterBitmap = false }
        canvas.drawBitmap(smallBmp, null, RectF(0f, 0f, outputSize.toFloat(), outputSize.toFloat()), pixelPaint)
        smallBmp.recycle()

        // 2. Smooth vector graphics layer
        if (vectorShapes.isNotEmpty()) {
            renderVectorShapesToCanvas(canvas, outputSize.toFloat(), outputSize.toFloat(), vectorShapes)
        }
        return out
    }

    fun rasterizeVectorsIntoPixels(
        pixelGrid: IntArray,
        pixelGridSize: Int,
        vectorShapes: List<VectorShapeItem>
    ): IntArray {
        val bmp = renderCompositeBitmap(pixelGridSize, pixelGrid, pixelGridSize, vectorShapes)
        val out = IntArray(pixelGridSize * pixelGridSize)
        bmp.getPixels(out, 0, pixelGridSize, 0, 0, pixelGridSize, pixelGridSize)
        bmp.recycle()
        return out
    }

    fun saveMardiPaintBitmap(context: Context, spriteId: String, bitmap: Bitmap): String {
        val cleanId = spriteId.ifBlank { "spr" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(SpriteArtBridge.spritesDir(context), "mp_${cleanId}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        return Uri.fromFile(file).toString()
    }
}
