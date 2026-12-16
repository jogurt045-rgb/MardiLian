package com.example.export

import android.content.Context
import android.net.Uri
import com.example.model.BlockData
import com.example.model.ProjectData
import com.example.model.ProjectDimension
import com.example.model.SpriteData
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ExportResult(
    val fileName: String,
    val sizeBytes: Long,
    val cacheFile: File? = null
)

object ProjectPackager {

    fun safeFileSlug(name: String): String {
        val cleaned = name.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
        return cleaned.ifBlank { "MardiLianGame" }
    }

    fun writeNexttrobatToStream(project: ProjectData, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            val manifest = JSONObject().apply {
                put("format", "nexttrobat-v1")
                put("studio", "MardiLian")
                put("versionCode", 1)
                put("projectName", project.name)
                put("dimension", project.dimension)
                put("thumbnailKey", project.thumbnailKey)
                put("exportedAtEpochMs", System.currentTimeMillis())
            }
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            val projectJson = serializeProjectJson(project)
            zip.putNextEntry(ZipEntry("project.json"))
            zip.write(projectJson.toString(2).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            if (project.dimensionEnum() == ProjectDimension.DIM_HTML && project.htmlCode.isNotBlank()) {
                zip.putNextEntry(ZipEntry("index.html"))
                zip.write(project.htmlCode.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            val summary = buildString {
                appendLine("MardiLian Project Archive (.Nexttrobat)")
                appendLine("Name: ${project.name}")
                appendLine("Mode: ${project.dimension}")
                if (project.dimensionEnum() == ProjectDimension.DIM_HTML) {
                    appendLine("HTML5 Size: ${project.htmlCode.length} chars")
                } else {
                    appendLine("Sprites: ${project.sprites.size}")
                    project.sprites.forEachIndexed { idx, s ->
                        appendLine("  ${idx + 1}. ${s.name} (${s.shape}) - ${s.blocks.size} blocks")
                    }
                }
            }
            zip.putNextEntry(ZipEntry("README.txt"))
            zip.write(summary.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
    }

    fun exportNexttrobatToCache(context: Context, project: ProjectData): ExportResult {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "${safeFileSlug(project.name)}.Nexttrobat"
        val file = File(dir, fileName)
        FileOutputStream(file).use { fos ->
            writeNexttrobatToStream(project, fos)
        }
        return ExportResult(fileName = fileName, sizeBytes = file.length(), cacheFile = file)
    }

    fun exportNexttrobatToUri(context: Context, uri: Uri, project: ProjectData): Long {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            writeNexttrobatToStream(project, out)
        } ?: error("Cannot open output stream for URI")
        return 1L
    }

    fun writeApkBundleToStream(project: ProjectData, out: OutputStream) {
        val slug = safeFileSlug(project.name).lowercase().take(24).ifBlank { "game" }
        val pkgName = "com.mardilian.game.$slug"
        ZipOutputStream(out).use { zip ->
            val manifestXml = """
                <?xml version="1.0" encoding="utf-8"?>
                <manifest xmlns:android="http://schemas.android.com/apk/res/android"
                    package="$pkgName"
                    android:versionCode="1"
                    android:versionName="1.0">
                    <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="36" />
                    <application android:label="${project.name.replace("\"", "")}">
                        <activity android:name=".MardiLianPlayerActivity" android:exported="true">
                            <intent-filter>
                                <action android:name="android.intent.action.MAIN" />
                                <category android:name="android.intent.category.LAUNCHER" />
                            </intent-filter>
                        </activity>
                    </application>
                </manifest>
            """.trimIndent()
            zip.putNextEntry(ZipEntry("AndroidManifest.xml"))
            zip.write(manifestXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("assets/project.json"))
            zip.write(serializeProjectJson(project).toString(2).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            if (project.dimensionEnum() == ProjectDimension.DIM_HTML && project.htmlCode.isNotBlank()) {
                zip.putNextEntry(ZipEntry("assets/index.html"))
                zip.write(project.htmlCode.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            val stringsXml = """
                <resources>
                    <string name="app_name">${project.name.replace("<", "").replace(">", "")}</string>
                    <string name="mardilian_mode">${project.dimension}</string>
                </resources>
            """.trimIndent()
            zip.putNextEntry(ZipEntry("res/values/strings.xml"))
            zip.write(stringsXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            val metaInf = """
                Manifest-Version: 1.0
                Created-By: MardiLian Studio v1.0
                Package-Name: $pkgName
                Game-Dimension: ${project.dimension}
                Sprite-Count: ${project.sprites.size}
            """.trimIndent()
            zip.putNextEntry(ZipEntry("META-INF/MARDILIAN.MF"))
            zip.write(metaInf.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
    }

    fun exportApkBundleToCache(context: Context, project: ProjectData): ExportResult {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "${safeFileSlug(project.name)}.apk"
        val file = File(dir, fileName)
        FileOutputStream(file).use { fos ->
            writeApkBundleToStream(project, fos)
        }
        return ExportResult(fileName = fileName, sizeBytes = file.length(), cacheFile = file)
    }

    fun exportApkBundleToUri(context: Context, uri: Uri, project: ProjectData) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            writeApkBundleToStream(project, out)
        } ?: error("Cannot open output stream for APK")
    }

    fun importNexttrobatFromUri(context: Context, uri: Uri, ownerUid: String): ProjectData {
        var projectJsonText: String? = null
        var htmlText: String? = null
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "project.json") {
                        projectJsonText = zip.readBytes().toString(Charsets.UTF_8)
                    } else if (entry.name == "index.html") {
                        htmlText = zip.readBytes().toString(Charsets.UTF_8)
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } ?: error("Unable to open selected .Nexttrobat file")

        val jsonStr = projectJsonText ?: error("Invalid .Nexttrobat archive: missing project.json")
        val parsed = deserializeProjectJson(JSONObject(jsonStr), ownerUid)
        return if (parsed.htmlCode.isBlank() && !htmlText.isNullOrBlank()) {
            parsed.copy(htmlCode = htmlText.orEmpty().take(100_000))
        } else {
            parsed
        }
    }

    fun serializeProjectJson(project: ProjectData): JSONObject {
        val spritesArr = JSONArray()
        project.sprites.forEach { s ->
            val blocksArr = JSONArray()
            s.blocks.forEach { b ->
                blocksArr.put(JSONObject().apply {
                    put("id", b.id)
                    put("type", b.type)
                    put("num1", b.num1)
                    put("num2", b.num2)
                    put("textValue", b.textValue)
                })
            }
            spritesArr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("shape", s.shape)
                put("colorHex", s.colorHex)
                put("x", s.x)
                put("y", s.y)
                put("sizePercent", s.sizePercent)
                put("rotationDeg", s.rotationDeg)
                put("visible", s.visible)
                put("blocks", blocksArr)
            })
        }
        return JSONObject().apply {
            put("name", project.name)
            put("dimension", project.dimension)
            put("thumbnailKey", project.thumbnailKey)
            put("stageColorHex", project.stageColorHex)
            put("sprites", spritesArr)
            if (project.htmlCode.isNotEmpty()) {
                put("htmlCode", project.htmlCode)
            }
        }
    }

    fun deserializeProjectJson(obj: JSONObject, ownerUid: String): ProjectData {
        val spritesArr = obj.optJSONArray("sprites") ?: JSONArray()
        val sprites = buildList {
            for (i in 0 until minOf(spritesArr.length(), 30)) {
                val sObj = spritesArr.optJSONObject(i) ?: continue
                val blocksArr = sObj.optJSONArray("blocks") ?: JSONArray()
                val blocks = buildList {
                    for (j in 0 until minOf(blocksArr.length(), 100)) {
                        val bObj = blocksArr.optJSONObject(j) ?: continue
                        add(
                            BlockData(
                                id = bObj.optString("id").ifBlank { UUID.randomUUID().toString().take(8) },
                                type = bObj.optString("type", "MOVE_STEPS"),
                                num1 = bObj.optDouble("num1", 0.0),
                                num2 = bObj.optDouble("num2", 0.0),
                                textValue = bObj.optString("textValue", "")
                            )
                        )
                    }
                }
                add(
                    SpriteData(
                        id = sObj.optString("id").ifBlank { UUID.randomUUID().toString().take(8) },
                        name = sObj.optString("name", "Sprite"),
                        shape = sObj.optString("shape", "STAR"),
                        colorHex = sObj.optLong("colorHex", 0xFF38BDF8L),
                        x = sObj.optDouble("x", 0.0),
                        y = sObj.optDouble("y", 0.0),
                        sizePercent = sObj.optLong("sizePercent", 100L),
                        rotationDeg = sObj.optDouble("rotationDeg", 0.0),
                        visible = sObj.optBoolean("visible", true),
                        blocks = blocks
                    )
                )
            }
        }
        val dim = ProjectDimension.fromRaw(obj.optString("dimension", "2D")).label
        return ProjectData(
            userId = ownerUid,
            name = obj.optString("name", "Imported Game").take(60),
            dimension = dim,
            thumbnailKey = obj.optString("thumbnailKey", "rocket").take(40),
            stageColorHex = obj.optLong("stageColorHex", 0xFF1A1230L),
            sprites = sprites,
            htmlCode = obj.optString("htmlCode", "").take(100_000)
        )
    }
}
