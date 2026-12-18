package com.example.ai

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class KlariOutputMode(val label: String) {
    AUTO("Авто"),
    HTML("HTML5"),
    MARDIBAT(".mardibat");

    companion object {
        fun fromRaw(raw: String?): KlariOutputMode = when (raw) {
            "NEXTTROBAT", "MARDIBAT" -> MARDIBAT
            "HTML" -> HTML
            else -> AUTO
        }
    }
}

data class KlariConfig(
    val selectedModelId: String = DEFAULT_KLARI_MODEL,
    val customInstruction: String = "",
    val customApiKey: String = "",
    val outputMode: KlariOutputMode = KlariOutputMode.AUTO
) {
    val hasCustomKey: Boolean get() = customApiKey.isNotBlank()

    companion object {
        const val DEFAULT_KLARI_MODEL = "big-pickle"
    }
}

class KlariPreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadFromPrefs())
    val config: StateFlow<KlariConfig> = _config.asStateFlow()

    private fun loadFromPrefs(): KlariConfig {
        val savedModel = prefs.getString(KEY_MODEL, KlariConfig.DEFAULT_KLARI_MODEL)
            ?.trim()
            ?.ifBlank { KlariConfig.DEFAULT_KLARI_MODEL }
            ?: KlariConfig.DEFAULT_KLARI_MODEL
        val sanitizedModel = if (savedModel in DEPRECATED_INVALID_MODELS) {
            prefs.edit().putString(KEY_MODEL, KlariConfig.DEFAULT_KLARI_MODEL).apply()
            KlariConfig.DEFAULT_KLARI_MODEL
        } else {
            savedModel
        }
        return KlariConfig(
            selectedModelId = sanitizedModel,
            customInstruction = prefs.getString(KEY_INSTRUCTION, "").orEmpty(),
            customApiKey = prefs.getString(KEY_API_KEY, "").orEmpty(),
            outputMode = KlariOutputMode.fromRaw(prefs.getString(KEY_OUTPUT_MODE, null))
        )
    }

    fun updateConfig(
        selectedModelId: String = _config.value.selectedModelId,
        customInstruction: String = _config.value.customInstruction,
        customApiKey: String = _config.value.customApiKey,
        outputMode: KlariOutputMode = _config.value.outputMode
    ) {
        val cleaned = KlariConfig(
            selectedModelId = selectedModelId.trim().ifBlank { KlariConfig.DEFAULT_KLARI_MODEL },
            customInstruction = customInstruction.take(2000),
            customApiKey = customApiKey.trim().take(256),
            outputMode = outputMode
        )
        prefs.edit()
            .putString(KEY_MODEL, cleaned.selectedModelId)
            .putString(KEY_INSTRUCTION, cleaned.customInstruction)
            .putString(KEY_API_KEY, cleaned.customApiKey)
            .putString(KEY_OUTPUT_MODE, cleaned.outputMode.name)
            .apply()
        _config.value = cleaned
    }

    fun setOutputMode(mode: KlariOutputMode) {
        updateConfig(outputMode = mode)
    }

    private companion object {
        const val PREFS_NAME = "klari_assistant_prefs"
        const val KEY_MODEL = "selected_model_id"
        const val KEY_INSTRUCTION = "custom_instruction"
        const val KEY_API_KEY = "custom_api_key"
        const val KEY_OUTPUT_MODE = "output_mode"
        val DEPRECATED_INVALID_MODELS = setOf(
            "deepseek-v4-flash-free",
            "nemotron-3-ultra-free"
        )
    }
}
