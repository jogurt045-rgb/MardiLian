package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.example.model.SpriteData
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object SpriteArtBridge {
    const val POCKET_PAINT_PACKAGE = "org.catrobat.paintroid"
    const val PIXEL_STUDIO_PACKAGE = "com.PixelStudio"

    sealed interface PaintLaunchResult {
        data class Launched(val appName: String, val editableFileUri: String) : PaintLaunchResult
        data class NotInstalled(val appName: String, val packageName: String) : PaintLaunchResult
        data class Failed(val message: String) : PaintLaunchResult
    }

    fun spritesDir(context: Context): File =
        File(context.filesDir, "sprites").apply { mkdirs() }

    /**
     * Copies any picked gallery or external image into internal app storage as a PNG
     * so custom sprites remain valid across sessions without broad storage permissions.
     */
    fun importSpriteImageFromUri(context: Context, sourceUri: Uri): Result<String> = runCatching {
        val rawBitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input)
        } ?: error("Не удалось открыть выбранное изображение")

        val maxDim = 512
        val scaled = if (rawBitmap.width > maxDim || rawBitmap.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / rawBitmap.width, maxDim.toFloat() / rawBitmap.height)
            Bitmap.createScaledBitmap(
                rawBitmap,
                (rawBitmap.width * ratio).toInt().coerceAtLeast(1),
                (rawBitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            rawBitmap
        }

        val outFile = File(spritesDir(context), "spr_${UUID.randomUUID().toString().take(8)}.png")
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        if (scaled !== rawBitmap) scaled.recycle()
        rawBitmap.recycle()

        Uri.fromFile(outFile).toString()
    }

    fun createEditableSpriteFile(context: Context, sprite: SpriteData): File {
        val outFile = File(spritesDir(context), "edit_${sprite.id.ifBlank { "spr" }}.png")
        val existingBitmap = if (sprite.imageUri.isNotBlank()) {
            loadBitmapFromUriString(context, sprite.imageUri)
        } else {
            null
        }
        val bmp = existingBitmap ?: Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888).apply {
            val c = AndroidCanvas(this)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = (sprite.colorHex and 0xFFFFFFFFL).toInt()
                style = Paint.Style.FILL
            }
            c.drawCircle(128f, 128f, 84f, paint)
        }
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bmp.recycle()
        return outFile
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return context.packageManager.getLaunchIntentForPackage(packageName) != null
    }

    fun launchExternalPaintApp(
        context: Context,
        packageName: String,
        appName: String,
        sprite: SpriteData
    ): PaintLaunchResult {
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(packageName)
            ?: return PaintLaunchResult.NotInstalled(appName, packageName)

        return try {
            val editableFile = createEditableSpriteFile(context, sprite)
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                editableFile
            )
            val editIntent = Intent(Intent.ACTION_EDIT).apply {
                setDataAndType(contentUri, "image/png")
                setPackage(packageName)
                putExtra(MediaStore.EXTRA_OUTPUT, contentUri)
                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                        Intent.FLAG_ACTIVITY_NEW_TASK
                )
            }
            try {
                context.startActivity(editIntent)
            } catch (_: ActivityNotFoundException) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
            }
            PaintLaunchResult.Launched(appName, Uri.fromFile(editableFile).toString())
        } catch (e: Exception) {
            PaintLaunchResult.Failed(e.localizedMessage ?: "Не удалось открыть $appName")
        }
    }

    fun openPlayStoreListing(context: Context, packageName: String) {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(marketIntent)
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun loadBitmapFromUriString(context: Context, uriStr: String): Bitmap? {
        if (uriStr.isBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriStr)
            if (uri.scheme == "file" && uri.path != null) {
                BitmapFactory.decodeFile(uri.path)
            } else {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input)
                }
            }
        }.getOrNull()
    }
}

@Composable
fun rememberSpriteImageBitmap(imageUri: String, refreshKey: Int = 0): ImageBitmap? {
    val context = LocalContext.current
    return remember(imageUri, refreshKey) {
        if (imageUri.isBlank()) {
            null
        } else {
            SpriteArtBridge.loadBitmapFromUriString(context, imageUri)?.asImageBitmap()
        }
    }
}
