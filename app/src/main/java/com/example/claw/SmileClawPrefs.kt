package com.example.claw

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class SmileClawPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _hasSeenExploreHubNotice = MutableStateFlow(
        prefs.getBoolean(KEY_HAS_SEEN_EXPLORE_HUB_NOTICE, false),
    )
    val hasSeenExploreHubNotice: StateFlow<Boolean> = _hasSeenExploreHubNotice.asStateFlow()

    private val _isSmileClawPinned = MutableStateFlow(
        prefs.getBoolean(KEY_SMILE_CLAW_PINNED_FAVORITE, false),
    )
    val isSmileClawPinned: StateFlow<Boolean> = _isSmileClawPinned.asStateFlow()

    private val _activeModelId = MutableStateFlow(
        prefs.getString(KEY_ACTIVE_MODEL_ID, DEFAULT_MODEL_ID) ?: DEFAULT_MODEL_ID,
    )
    val activeModelId: StateFlow<String> = _activeModelId.asStateFlow()

    private val _providerMode = MutableStateFlow(
        runCatching {
            SmileClawProviderMode.valueOf(
                prefs.getString(KEY_PROVIDER_MODE, SmileClawProviderMode.OFFLINE.name)
                    ?: SmileClawProviderMode.OFFLINE.name,
            )
        }.getOrDefault(SmileClawProviderMode.OFFLINE),
    )
    val providerMode: StateFlow<SmileClawProviderMode> = _providerMode.asStateFlow()

    private val _openRouterModelId = MutableStateFlow(
        prefs.getString(KEY_OPENROUTER_MODEL_ID, DEFAULT_OPENROUTER_MODEL_ID)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_OPENROUTER_MODEL_ID,
    )
    val openRouterModelId: StateFlow<String> = _openRouterModelId.asStateFlow()

    private val _thinkEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_THINK_ENABLED, true),
    )
    val thinkEnabled: StateFlow<Boolean> = _thinkEnabled.asStateFlow()

    private val _ttsAutoSpeak = MutableStateFlow(
        prefs.getBoolean(KEY_TTS_AUTO_SPEAK, false),
    )
    val ttsAutoSpeak: StateFlow<Boolean> = _ttsAutoSpeak.asStateFlow()

    private val _ttsLocaleTag = MutableStateFlow(
        prefs.getString(KEY_TTS_LOCALE_TAG, "auto") ?: "auto",
    )
    val ttsLocaleTag: StateFlow<String> = _ttsLocaleTag.asStateFlow()

    private val _bookmarkedModelIds = MutableStateFlow(
        prefs.getStringSet(KEY_BOOKMARKED_MODELS, emptySet())?.toSet() ?: emptySet(),
    )
    val bookmarkedModelIds: StateFlow<Set<String>> = _bookmarkedModelIds.asStateFlow()

    private val _importedModels = MutableStateFlow(loadImportedModels())
    val importedModels: StateFlow<List<ImportedGgufModel>> = _importedModels.asStateFlow()

    fun setHasSeenExploreHubNotice(seen: Boolean) {
        prefs.edit().putBoolean(KEY_HAS_SEEN_EXPLORE_HUB_NOTICE, seen).apply()
        _hasSeenExploreHubNotice.value = seen
    }

    fun toggleSmileClawPinned(): Boolean {
        val next = !_isSmileClawPinned.value
        prefs.edit().putBoolean(KEY_SMILE_CLAW_PINNED_FAVORITE, next).apply()
        _isSmileClawPinned.value = next
        return next
    }

    fun setSmileClawPinned(pinned: Boolean) {
        prefs.edit().putBoolean(KEY_SMILE_CLAW_PINNED_FAVORITE, pinned).apply()
        _isSmileClawPinned.value = pinned
    }

    fun setActiveModelId(modelId: String) {
        prefs.edit().putString(KEY_ACTIVE_MODEL_ID, modelId).apply()
        _activeModelId.value = modelId
    }

    fun setProviderMode(mode: SmileClawProviderMode) {
        prefs.edit().putString(KEY_PROVIDER_MODE, mode.name).apply()
        _providerMode.value = mode
    }

    fun setOpenRouterModelId(modelId: String) {
        val clean = modelId.trim().ifBlank { DEFAULT_OPENROUTER_MODEL_ID }
        prefs.edit().putString(KEY_OPENROUTER_MODEL_ID, clean).apply()
        _openRouterModelId.value = clean
    }

    fun setThinkEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_THINK_ENABLED, enabled).apply()
        _thinkEnabled.value = enabled
    }

    fun setTtsAutoSpeak(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TTS_AUTO_SPEAK, enabled).apply()
        _ttsAutoSpeak.value = enabled
    }

    fun setTtsLocaleTag(tag: String) {
        prefs.edit().putString(KEY_TTS_LOCALE_TAG, tag).apply()
        _ttsLocaleTag.value = tag
    }

    fun toggleBookmarkedModel(modelId: String) {
        val next = _bookmarkedModelIds.value.toMutableSet()
        if (!next.add(modelId)) {
            next.remove(modelId)
        }
        prefs.edit().putStringSet(KEY_BOOKMARKED_MODELS, next).apply()
        _bookmarkedModelIds.value = next
    }

    fun addImportedModel(model: ImportedGgufModel) {
        val next = _importedModels.value.filterNot { it.id == model.id || it.filePath == model.filePath } + model
        saveImportedModels(next)
        _importedModels.value = next
    }

    fun removeImportedModel(modelId: String) {
        val next = _importedModels.value.filterNot { it.id == modelId }
        saveImportedModels(next)
        _importedModels.value = next
    }

    private fun loadImportedModels(): List<ImportedGgufModel> {
        val raw = prefs.getString(KEY_IMPORTED_MODELS_JSON, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val fileName = obj.optString("fileName").trim()
                    val filePath = obj.optString("filePath").trim()
                    val sizeBytes = obj.optLong("sizeBytes", 0L)
                    if (id.isNotBlank() && fileName.isNotBlank() && filePath.isNotBlank()) {
                        add(
                            ImportedGgufModel(
                                id = id,
                                fileName = fileName,
                                filePath = filePath,
                                sizeBytes = sizeBytes,
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveImportedModels(items: List<ImportedGgufModel>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("fileName", item.fileName)
                    put("filePath", item.filePath)
                    put("sizeBytes", item.sizeBytes)
                },
            )
        }
        prefs.edit().putString(KEY_IMPORTED_MODELS_JSON, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "smile_claw_prefs"
        const val KEY_HAS_SEEN_EXPLORE_HUB_NOTICE = "has_seen_explore_hub_notice"
        const val KEY_SMILE_CLAW_PINNED_FAVORITE = "smile_claw_pinned_favorite"
        const val KEY_ACTIVE_MODEL_ID = "smile_claw_active_model_id"
        const val KEY_THINK_ENABLED = "smile_claw_think_enabled"
        const val KEY_TTS_AUTO_SPEAK = "smile_claw_tts_auto_speak"
        const val KEY_TTS_LOCALE_TAG = "smile_claw_tts_locale_tag"
        const val KEY_BOOKMARKED_MODELS = "smile_claw_bookmarked_models"
        const val KEY_IMPORTED_MODELS_JSON = "smile_claw_imported_models_json"
        const val KEY_PROVIDER_MODE = "smile_claw_provider_mode"
        const val KEY_OPENROUTER_MODEL_ID = "smile_claw_openrouter_model_id"
        const val DEFAULT_MODEL_ID = "LFM2.5-1.2B-Instruct-QAD-Q4_0.gguf"
    }
}
