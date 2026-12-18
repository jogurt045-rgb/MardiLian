package com.example.ai

import android.util.Log
import com.example.export.ProjectPackager
import com.example.model.BlockType
import com.example.model.ProjectData
import com.example.model.ProjectDimension
import com.example.model.SpriteShape
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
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
    data class MardibatProject(val project: ProjectData, val rawJson: String) : KlariArtifact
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
        var hasMardibat = false

        FENCE_REGEX.findAll(replyText).forEach { match ->
            val lang = match.groupValues[1].trim().lowercase()
            val body = match.groupValues[2].trim()
            if (body.isEmpty()) return@forEach

            if ((lang == "html" || lang == "htm" || body.contains("<!doctype html", ignoreCase = true) || body.contains("<html", ignoreCase = true)) && !hasHtml) {
                hasHtml = true
                found.add(KlariArtifact.HtmlGame(body.take(100_000)))
            } else if ((lang == "json" || lang == "mardibat" || lang == "nexttrobat" || body.trimStart().startsWith("{")) && !hasMardibat) {
                parseMardibatProject(body, ownerUid)?.let { proj ->
                    hasMardibat = true
                    found.add(KlariArtifact.MardibatProject(proj, body))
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

    fun parseMardibatProject(rawJson: String, ownerUid: String): ProjectData? = runCatching {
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
                        val item = data.optJSONObject(i) ?: continue
                        val id = item.optString("id").trim()
                        val type = item.optString("type").trim()
                        if (id.isBlank()) continue
                        if (type.isNotBlank() && type != "chat") continue

                        val inputCost = item.optJSONObject("cost")
                            ?.optJSONObject("text")
                            ?.optJSONObject("input")
                            ?.optDouble("price", -1.0) ?: -1.0
                        val isFree = inputCost == 0.0 ||
                            id.endsWith("-free", ignoreCase = true) ||
                            id == "big-pickle"
                        val displayName = item.optString("name").trim().ifBlank { formatModelLabel(id, isFree) }
                        if (isFree || apiKey.isNotBlank()) {
                            add(
                                OpenCodeModelInfo(
                                    id = id,
                                    label = if (isFree && !displayName.contains("Free", ignoreCase = true)) {
                                        "$displayName (Free)"
                                    } else {
                                        displayName
                                    },
                                    isFree = isFree
                                )
                            )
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

            // Refresh live valid models if preferred ID looks invalid or deprecated
            val cleanedPreferred = preferredModelId.trim().ifBlank { KlariConfig.DEFAULT_KLARI_MODEL }
            val liveFreeIds = if (!isCustomKey) {
                fetchFreeModels(apiKey).getOrNull()
                    ?.filter { it.isFree }
                    ?.map { it.id }
                    .orEmpty()
            } else emptyList()

            val candidateModels = buildList {
                if (liveFreeIds.isEmpty() || cleanedPreferred in liveFreeIds || isCustomKey) {
                    add(cleanedPreferred)
                }
                liveFreeIds.forEach { if (it !in this) add(it) }
                DEFAULT_FREE_MODELS.map { it.id }.forEach { if (it !in this) add(it) }
            }.take(if (isCustomKey) 2 else 5)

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
                    if (isCustomKey && (e.code == 401 || e.code == 403)) {
                        break
                    }
                    // On 400/404 (invalid/rotated model) or 429, continue trying remaining live models
                } catch (e: Exception) {
                    lastError = e
                    Log.w(TAG, "Model $modelId request failed", e)
                }
            }

            // If on free tier (no custom OpenCode key) and OpenCode Zen shared quota/models failed,
            // seamlessly serve via Firebase AI Logic so Клари Free always works for the user.
            if (!isCustomKey) {
                runCatching {
                    val fallbackReply = executeFirebaseKlariFallback(
                        systemPrompt = systemPrompt,
                        history = history,
                        userPrompt = userPrompt
                    )
                    return@withContext Result.success(fallbackReply to "opencode-free-cloud")
                }.onFailure { fbErr ->
                    Log.w(TAG, "Cloud free fallback failed", fbErr)
                }
            }

            Result.failure(lastError ?: IllegalStateException("Не удалось получить ответ от OpenCode."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun executeFirebaseKlariFallback(
        systemPrompt: String,
        history: List<KlariChatMessage>,
        userPrompt: String
    ): String {
        val model = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = content { text(systemPrompt) }
        )
        val conversationPrompt = buildString {
            history.takeLast(6).filter { !it.isError }.forEach { msg ->
                appendLine(if (msg.isUser) "Пользователь: ${msg.text.take(2000)}" else "Клари: ${msg.text.take(2000)}")
            }
            appendLine("Пользователь: ${userPrompt.take(4000)}")
        }
        return withTimeout(30_000L) {
            val buffer = StringBuilder()
            model.generateContentStream(conversationPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            val text = buffer.toString().trim()
            if (text.isBlank()) error("Empty response from free fallback")
            text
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
            KlariOutputMode.MARDIBAT ->
                "РЕЖИМ ВЫВОДА: .mardibat (2D визуальный проект MardiLian). Выдавай валидный JSON файла project.json внутри блока ```json ... ```."
            KlariOutputMode.AUTO ->
                "РЕЖИМ ВЫВОДА: Авто. Выбирай HTML5 (```html ... ```) для веб/аркадных Canvas-игр или .mardibat (```json ... ```) для блочных 2D-спрайтов в зависимости от запроса пользователя."
        }
        appendLine(modeDirective)
        appendLine()
        appendLine("СПЕЦИФИКАЦИЯ .mardibat (project.json):")
        appendLine("""{"name":"Game Name","dimension":"2D","thumbnailKey":"rocket","stageColorHex":4279898672,"sprites":[{"id":"spr_1","name":"Hero","shape":"ROCKET","colorHex":4281909240,"x":0,"y":0,"sizePercent":100,"rotationDeg":0,"visible":true,"blocks":[{"id":"b1","type":"WHEN_SCENE_STARTS","num1":0,"num2":0,"textValue":""},{"id":"b2","type":"ADD_JOYSTICK","num1":4,"num2":1,"textValue":"Move"}]}]}""")
        appendLine("Допустимые shape: ${SpriteShape.entries.joinToString(",") { it.name }}")
        appendLine("Допустимые block type: ${BlockType.entries.joinToString(",") { it.name }}")
        appendLine("Примечание: colorHex и stageColorHex — это ARGB Long числа (например 4281909240 для #FF38BDF8, 4279898672 для #FF1A1230). Координаты сцены x,y от -90 до 90. Блок ADD_JOYSTICK сразу даёт виртуальный джойстик для управления спрайтом, а ADD_BUTTON + WHEN_BUTTON_TAPPED создают экранные кнопки!")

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
            code == 429 -> parsed ?: "Лимит бесплатных запросов OpenCode исчерпан, вставьте свой API ключ или повторите."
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
            OpenCodeModelInfo("big-pickle", "Big Pickle (Free)", true),
            OpenCodeModelInfo("deepseek-v4.1-flash-free", "DeepSeek V4.1 Flash (Free)", true),
            OpenCodeModelInfo("mimo-v2.6-flash-free", "MiMo V2.6 Flash (Free)", true),
            OpenCodeModelInfo("nemotron-3.5-lightning-free", "Nemotron 3.5 Lightning (Free)", true),
            OpenCodeModelInfo("nemotron-3.5-super-vl-free", "Nemotron 3.5 Super VL (Free)", true),
            OpenCodeModelInfo("iceman-free", "Iceman (Free)", true),
            OpenCodeModelInfo("hy4-flash-free", "Hy4 Flash (Free)", true),
            OpenCodeModelInfo("subq-savant-1.4-free", "SubQ Savant 1.4 (Free)", true),
            OpenCodeModelInfo("muse-ember-1.1-free", "Muse Ember 1.1 (Free)", true),
            OpenCodeModelInfo("flint-v1.1-free", "Flint 1.1 (Free)", true)
        )
    }
}
