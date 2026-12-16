package com.example.ai

import android.util.Log
import com.example.model.ProjectData
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

sealed interface ModerationOutcome {
    data class Approved(val summary: String) : ModerationOutcome
    data class Rejected(val reason: String, val flaggedCategories: List<String>) : ModerationOutcome
    data class Error(val message: String) : ModerationOutcome
}

class AiModerationService {

    private val moderationSchema = Schema.obj(
        properties = mapOf(
            "approved" to Schema.boolean(description = "True if the submission is safe for all ages and contains no 18+, profanity, insults, hate speech, or graphic violence."),
            "flaggedCategories" to Schema.array(
                items = Schema.string(),
                description = "List of violated categories if rejected, or empty list if approved."
            ),
            "reason" to Schema.string(description = "Short, clear explanation of the moderation verdict.")
        )
    )

    private val moderatorSystemInstruction = content {
        text(
            "You are a strict safety moderator for MardiLian, an all-ages mobile game creation community. " +
                "Inspect the submitted game, HTML5 source code, post, comment, or chat message across Russian, English, and other languages " +
                "(including obfuscated or slang profanity). " +
                "Reject (approved=false) ANY content containing: 18+ / sexually explicit material, profanity/swear words (мат), " +
                "insults/bullying/harassment (оскорбления), hate speech, extreme violence, phishing/malicious redirects, or illegal content. " +
                "Approve (approved=true) only if everything is clean and appropriate for all ages. " +
                "Respond concisely in Russian if the input is mostly Russian, otherwise in English."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = moderationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = moderatorSystemInstruction
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = moderatorSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary moderation model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary moderation model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun moderateGame(
        title: String,
        description: String,
        project: ProjectData
    ): ModerationOutcome {
        val spriteSummary = buildString {
            project.sprites.forEachIndexed { idx, s ->
                appendLine("Sprite ${idx + 1}: name='${s.name}', shape='${s.shape}'")
                s.blocks.forEach { b ->
                    if (b.textValue.isNotBlank()) {
                        appendLine("  - Block(${b.type}) text='${b.textValue}'")
                    }
                }
            }
        }
        val htmlSnippet = project.htmlCode.trim().take(12_000)

        val prompt = buildString {
            appendLine("Moderate this MardiLian game before publishing to the community feed:")
            appendLine("Title: $title")
            appendLine("Description: $description")
            appendLine("Dimension: ${project.dimension}")
            if (spriteSummary.isNotBlank()) {
                appendLine("Sprites & Texts:")
                appendLine(spriteSummary)
            }
            if (htmlSnippet.isNotBlank()) {
                appendLine("HTML5/CSS/JS Game Code:")
                appendLine(htmlSnippet)
            }
        }

        return evaluatePrompt(prompt)
    }

    suspend fun moderateTextContent(
        contentType: String,
        text: String,
        extraContext: String = ""
    ): ModerationOutcome {
        val prompt = buildString {
            appendLine("Moderate this MardiLian $contentType before publishing:")
            if (extraContext.isNotBlank()) {
                appendLine("Context: $extraContext")
            }
            appendLine("Text: ${text.take(600)}")
        }
        return evaluatePrompt(prompt)
    }

    private suspend fun evaluatePrompt(prompt: String): ModerationOutcome {
        return try {
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return ModerationOutcome.Error("AI moderator returned an empty response.")
            }

            val obj = JSONObject(jsonString)
            val approved = obj.optBoolean("approved", false)
            val reason = obj.optString("reason", "").trim()
                .ifBlank { if (approved) "Approved for all ages." else "Flagged by safety policy." }
                .take(235)
            val catsArr = obj.optJSONArray("flaggedCategories")
            val flagged = buildList {
                if (catsArr != null) {
                    for (i in 0 until catsArr.length()) {
                        val item = catsArr.optString(i).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }

            if (approved) {
                ModerationOutcome.Approved(reason)
            } else {
                ModerationOutcome.Rejected(reason = reason, flaggedCategories = flagged)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI moderation timed out", e)
            ModerationOutcome.Error("AI moderation timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI moderation failed", e)
            ModerationOutcome.Error(e.localizedMessage ?: "AI moderation failed.")
        }
    }

    private companion object {
        const val TAG = "AiModerationService"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
