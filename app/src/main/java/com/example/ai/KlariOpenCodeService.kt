package com.example.ai

import android.util.Log
import com.example.export.ProjectPackager
import com.example.model.BlockType
import com.example.model.ProjectData
import com.example.model.ProjectDimension
import com.example.model.SpriteShape
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class OpenCodeModelInfo(
    val id: String,
    val label: String,
    val isFree: Boolean = true
)

sealed interface KlariArtifact {
    data class HtmlGame(val code: String) : KlariArtifact
    data class NexttrobatProject(val project: ProjectData, val rawJson: String) : KlariArtifact
}

data class KlariChatMessage(
    val id: String = UUID.randomUUID().toString().take(10),
    val isUser: Boolean,
    val text: String,
    val modelUsed: String = "",
    val artifacts: List<KlariArtifact> = emptyList(),
    val isError: Boolean = false
)

object KlariCodeExtractor {
    private val FENCE_REGEX = Regex("```([a-zA-Z0-9_-]*)\\s*\\n([\\s\\S]*?)```")

    fun extractArtifacts(replyText: String, ownerUid: String): List<KlariArtifact> {
        val found = mutableListOf<KlariArtifact>()
        var hasHtml = false
        var hasNexttrobat = false

        FENCE_REGEX.findAll(replyText).forEach { match ->
            val lang = match.groupValues[1].trim().lowercase()
            val body = match.groupValues[2].trim()
            if (body.isEmpty()) return@forEach

            if ((lang == "html" || lang == "htm" || body.contains("<!doctype html", ignoreCase = true) || body.contains("<html", ignoreCase = true)) && !hasHtml) {
                hasHtml = true
                found.add(KlariArtifact.HtmlGame(body.take(100_000)))
            } else if ((lang == "json" || lang == "nexttrobat" || body.trimStart().startsWith("{")) && !hasNexttrobat) {
                parseNexttrobatProject(body, ownerUid)?.let { proj ->
                    hasNexttrobat = true
                    found.add(KlariArtifact.NexttrobatProject(proj, body))
                }
            }
        }

        if (!hasHtml) {
            val docIdx = replyText.indexOf("<!doctype html", ignoreCase = true)
            val htmlIdx = if (docIdx >= 0) docIdx else replyText.indexOf("<html", ignoreCase = true)
            if (htmlIdx >= 0) {
                val endIdx = replyText.lastIndexOf("</html>", ignoreCase = true)
                val raw = if (endIdx > htmlIdx) {
                    replyText.substring(htmlIdx, endIdx + "</html>".length)
                } else {
                    replyText.substring(htmlIdx)
                }.trim()
                if (raw.length > 40) {
                    found.add(KlariArtifact.HtmlGame(raw.take(100_000)))
                }
            }
        }

        return found
    }

    fun parseNexttrobatProject(rawJson: String, ownerUid: String): ProjectData? = runCatching {
        val obj = JSONObject(rawJson)
        if (!obj.has("sprites") && !obj.has("dimension")) return@runCatching null
        val parsed = ProjectPackager.deserializeProjectJson(obj, ownerUid)
        if (parsed.sprites.isEmpty() && parsed.htmlCode.isBlank()) return@runCatching null
        parsed.copy(
            dimension = if (parsed.htmlCode.isNotBlank() && parsed.sprites.isEmpty()) {
                ProjectDimension.DIM_HTML.label
            } else {
                ProjectDimension.DIM_2D.label
            }
        )
    }.getOrNull()
}

class KlariOpenCodeService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetchFreeModels(apiKey: String): Result<List<OpenCodeModelInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val bearer = apiKey.trim().ifBlank { PUBLIC_TOKEN }
            val request = Request.Builder()
                .url(MODELS_URL)
                .header("Authorization", "Bearer $bearer")
                .header("Accept", "application/json")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: ${extractErrorMessage(body)}")
                }
                val root = JSONObject(body)
                val data = root.optJSONArray("data") ?: JSONArray()
                val liveModels = buildList {
                    for (i in 0 until data.length()) {
                        val id = data.optJSONObject(i)?.optString("id")?.trim().orEmpty()
                        if (id.isNotBlank()) {
                            val isFree = id.endsWith("-free", ignoreCase = true) ||
                                id.contains("free", ignoreCase = true) ||
                                id == "big-pickle"
                            if (isFree || apiKey.isNotBlank()) {
                                add(
                                    OpenCodeModelInfo(
                                        id = id,
                                        label = formatModelLabel(id, isFree),
                                        isFree = isFree
                                    )
                                )
                            }
                        }
                    }
                }
                val merged = (liveModels + DEFAULT_FREE_MODELS)
                    .distinctBy { it.id }
                    .sortedByDescending { it.isFree }
                merged
            }
        }
    }

    suspend fun askKlari(
        history: List<KlariChatMessage>,
        userPrompt: String,
        outputMode: KlariOutputMode,
        customInstruction: String,
        apiKey: String,
        preferredModelId: String,
        activeProject: ProjectData? = null
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        try {
            val bearer = apiKey.trim().ifBlank { PUBLIC_TOKEN }
            val isCustomKey = apiKey.isNotBlank()
            val candidateModels = buildList {
                add(preferredModelId.trim().ifBlank { KlariConfig.DEFAULT_KLARI_MODEL })
                if (!isCustomKey) {
                    DEFAULT_FREE_MODELS.map { it.id }.forEach { fallbackId ->
                        if (fallbackId !in this) add(fallbackId)
                    }
                }
            }.take(3)

            val systemPrompt = buildSystemPrompt(
                outputMode = outputMode,
                customInstruction = customInstruction,
                activeProject = activeProject
            )

            var lastError: Throwable? = null
            for (modelId in candidateModels) {
                try {
                    val reply = executeCompletion(
                        modelId = modelId,
                        bearer = bearer,
                        systemPrompt = systemPrompt,
                        history = history,
                        userPrompt = userPrompt
                    )
                    return@withContext Result.success(reply to modelId)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: OpenCodeHttpException) {
                    lastError = e
                    Log.w(TAG, "Model $modelId failed with HTTP ${e.code}: ${e.message}")
                    if (e.code == 401 || e.code == 403 || e.code == 400) {
                        break
                    }
                } catch (e: Exception) {
                    lastError = e
                    Log.w(TAG, "Model $modelId request failed", e)
                }
            }
            Result.failure(lastError ?: IllegalStateException("Не удалось получить ответ от OpenCode."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun executeCompletion(
        modelId: String,
        bearer: String,
        systemPrompt: String,
        history: List<KlariChatMessage>,
        userPrompt: String
    ): String {
        val messagesJson = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(8).filter { !it.isError }.forEach { msg ->
                put(
                    JSONObject()
                        .put("role", if (msg.isUser) "user" else "assistant")
                        .put("content", msg.text.take(6000))
                )
            }
            put(JSONObject().put("role", "user").put("content", userPrompt.take(6000)))
        }

        val payload = JSONObject().apply {
            put("model", modelId)
            put("messages", messagesJson)
            put("temperature", 0.6)
        }

        val request = Request.Builder()
            .url(CHAT_COMPLETIONS_URL)
            .header("Authorization", "Bearer $bearer")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw OpenCodeHttpException(response.code, extractErrorMessage(rawBody, response.code))
            }
            val root = JSONObject(rawBody)
            val choices = root.optJSONArray("choices")
            val firstChoice = choices?.optJSONObject(0)
            val message = firstChoice?.optJSONObject("message")
            val content = message?.optString("content")?.trim().orEmpty()
            if (content.isBlank()) {
                error("Модель $modelId вернула пустой ответ.")
            }
            return content
        }
    }

    private fun buildSystemPrompt(
        outputMode: KlariOutputMode,
        customInstruction: String,
        activeProject: ProjectData?
    ): String = buildString {
        appendLine("Ты — Клари, дружелюбное облачко-помощник для создания мобильных игр в приложении MardiLian.")
        appendLine("Отвечай по делу, понятно и помогай писать рабочий код игр без лишней воды.")
        appendLine("Разрешено писать ТОЛЬКО безопасный контент для всех возрастов (без 18+, мата и оскорблений).")
        appendLine()

        val modeDirective = when (outputMode) {
            KlariOutputMode.HTML ->
                "РЕЖИМ ВЫВОДА: HTML5. Пиши полноценную однофайловую мобильную HTML5 игру (<!doctype html> с <canvas>, touch/pointer управлением, requestAnimationFrame и HUD) внутри блока ```html ... ```."
            KlariOutputMode.NEXTTROBAT ->
                "РЕЖИМ ВЫВОДА: .Nexttrobat (2D визуальный проект MardiLian). Выдавай валидный JSON файла project.json внутри блока ```json ... ```."
            KlariOutputMode.AUTO ->
                "РЕЖИМ ВЫВОДА: Авто. Выбирай HTML5 (```html ... ```) для веб/аркадных Canvas-игр или .Nexttrobat (```json ... ```) для блочных 2D-спрайтов в зависимости от запроса пользователя."
        }
        appendLine(modeDirective)
        appendLine()
        appendLine("СПЕЦИФИКАЦИЯ .Nexttrobat (project.json):")
        appendLine("""{"name":"Game Name","dimension":"2D","thumbnailKey":"rocket","stageColorHex":4279898672,"sprites":[{"id":"spr_1","name":"Hero","shape":"ROCKET","colorHex":4281909240,"x":0,"y":0,"sizePercent":100,"rotationDeg":0,"visible":true,"blocks":[{"id":"b1","type":"WHEN_SCENE_STARTS","num1":0,"num2":0,"textValue":""}]}]}""")
        appendLine("Допустимые shape: ${SpriteShape.entries.joinToString(",") { it.name }}")
        appendLine("Допустимые block type: ${BlockType.entries.joinToString(",") { it.name }}")
        appendLine("Примечание: colorHex и stageColorHex — это ARGB Long числа (например 4281909240 для #FF38BDF8, 4279898672 для #FF1A1230). Координаты сцены x,y от -90 до 90.")

        if (activeProject != null) {
            appendLine()
            appendLine("ТЕКУЩИЙ ОТКРЫТЫЙ ПРОЕКТ: \"${activeProject.name}\" (режим ${activeProject.dimension}).")
            if (activeProject.dimensionEnum() == ProjectDimension.DIM_HTML && activeProject.htmlCode.isNotBlank()) {
                appendLine("Текущий HTML код (фрагмент):")
                appendLine(activeProject.htmlCode.take(2500))
            } else if (activeProject.sprites.isNotEmpty()) {
                val summary = activeProject.sprites.take(6).joinToString("; ") { s ->
                    "${s.name}(${s.shape}, blocks=${s.blocks.joinToString(",") { it.type }})"
                }
                appendLine("Текущие спрайты: $summary")
            }
        }

        if (customInstruction.isNotBlank()) {
            appendLine()
            appendLine("ПОЛЬЗОВАТЕЛЬСКАЯ ИНСТРУКЦИЯ (соблюдай в приоритете):")
            appendLine(customInstruction.trim())
        }
    }

    private fun extractErrorMessage(rawBody: String, code: Int? = null): String {
        val parsed = runCatching {
            val obj = JSONObject(rawBody)
            obj.optJSONObject("error")?.optString("message")
                ?.ifBlank { null }
                ?: obj.optString("message").ifBlank { null }
        }.getOrNull()
        return when {
            code == 401 || code == 403 -> parsed ?: "Неверный API ключ OpenCode или доступ запрещён."
            code == 429 -> parsed ?: "Лимит бесплатных запросов OpenCode исчерпан, попробуй другую бесплатную модель или вставь свой API ключ."
            !parsed.isNullOrBlank() -> parsed
            else -> rawBody.take(160).ifBlank { "Ошибка сети при обращении к OpenCode." }
        }
    }

    private fun formatModelLabel(id: String, isFree: Boolean): String {
        val pretty = id.replace("-", " ")
            .replaceFirstChar { it.uppercaseChar() }
        return if (isFree) "$pretty (Free)" else pretty
    }

    private class OpenCodeHttpException(val code: Int, message: String) : Exception(message)

    companion object {
        private const val TAG = "KlariOpenCode"
        private const val BASE_URL = "https://opencode.ai/zen/v1"
        private const val CHAT_COMPLETIONS_URL = "$BASE_URL/chat/completions"
        private const val MODELS_URL = "$BASE_URL/models"
        private const val PUBLIC_TOKEN = "public"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        val DEFAULT_FREE_MODELS: List<OpenCodeModelInfo> = listOf(
            OpenCodeModelInfo("deepseek-v4.1-flash-free", "DeepSeek V4.1 Flash Free", true),
            OpenCodeModelInfo("deepseek-v4-flash-free", "DeepSeek V4 Flash Free", true),
            OpenCodeModelInfo("nemotron-3.5-lightning-free", "Nemotron 3.5 Lightning Free", true),
            OpenCodeModelInfo("nemotron-3-ultra-free", "Nemotron 3 Ultra Free", true),
            OpenCodeModelInfo("big-pickle", "Big Pickle (OpenCode Free)", true)
        )
    }
}
