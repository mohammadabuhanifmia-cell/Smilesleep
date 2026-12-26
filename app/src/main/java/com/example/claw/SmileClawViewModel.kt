package com.example.claw

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmilesleepApplication
import com.example.data.SmileClawMemoryEntity
import com.example.data.SmileClawMessageEntity
import com.example.data.SmileClawNoteEntity
import com.example.data.SmileClawSessionEntity
import com.example.data.SmileClawTaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class InstalledModelStatus(
    val variant: SmileClawModelVariant,
    val isInstalled: Boolean,
    val isBookmarked: Boolean,
    val actualSizeBytes: Long,
    val partialBytes: Long,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SmileClawViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SmilesleepApplication
    private val repository = app.repository
    val prefs = SmileClawPrefs(application)
    val ttsController = SmileClawTtsController(application)
    val secureStore = SmileClawSecureStore(application)

    val hasSeenExploreHubNotice: StateFlow<Boolean> = prefs.hasSeenExploreHubNotice
    val isSmileClawPinned: StateFlow<Boolean> = prefs.isSmileClawPinned
    val activeModelId: StateFlow<String> = prefs.activeModelId
    val providerMode: StateFlow<SmileClawProviderMode> = prefs.providerMode
    val openRouterModelId: StateFlow<String> = prefs.openRouterModelId
    val thinkEnabled: StateFlow<Boolean> = prefs.thinkEnabled
    val ttsAutoSpeak: StateFlow<Boolean> = prefs.ttsAutoSpeak
    val ttsLocaleTag: StateFlow<String> = prefs.ttsLocaleTag
    val bookmarkedModelIds: StateFlow<Set<String>> = prefs.bookmarkedModelIds

    val downloadState: StateFlow<ModelDownloadState> = SmileClawDownloadService.state
    val engineState: StateFlow<EngineState> = SmileClawEngine.engineState
    val liveStreamingState: StateFlow<LiveStreamingMessageState> = SmileClawInferenceService.liveState
    val speakingMessageId: StateFlow<Long?> = ttsController.speakingMessageId

    private val _currentSessionId = MutableStateFlow<Long?>(null)
    val currentSessionId: StateFlow<Long?> = _currentSessionId.asStateFlow()

    private val _uiNotice = MutableStateFlow<String?>(null)
    val uiNotice: StateFlow<String?> = _uiNotice.asStateFlow()

    private val _isImportingModel = MutableStateFlow(false)
    val isImportingModel: StateFlow<Boolean> = _isImportingModel.asStateFlow()

    private val _openRouterModels = MutableStateFlow<List<OpenRouterModelInfo>>(OpenRouterClient.fallbackFreeModels)
    val openRouterModels: StateFlow<List<OpenRouterModelInfo>> = _openRouterModels.asStateFlow()

    private val _openRouterModelsLoading = MutableStateFlow(false)
    val openRouterModelsLoading: StateFlow<Boolean> = _openRouterModelsLoading.asStateFlow()

    private val _openRouterModelsError = MutableStateFlow<String?>(null)
    val openRouterModelsError: StateFlow<String?> = _openRouterModelsError.asStateFlow()

    private val _openRouterKeyInfo = MutableStateFlow(secureStore.getLocalKeyInfo())
    val openRouterKeyInfo: StateFlow<OpenRouterKeyInfo> = _openRouterKeyInfo.asStateFlow()

    private val _isVerifyingOpenRouterKey = MutableStateFlow(false)
    val isVerifyingOpenRouterKey: StateFlow<Boolean> = _isVerifyingOpenRouterKey.asStateFlow()

    private val _openRouterKeyError = MutableStateFlow<String?>(null)
    val openRouterKeyError: StateFlow<String?> = _openRouterKeyError.asStateFlow()

    private val _fileRefreshTick = MutableStateFlow(0)

    val sessions: StateFlow<List<SmileClawSessionEntity>> = repository.smileClawSessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<SmileClawNoteEntity>> = repository.smileClawNotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<SmileClawTaskEntity>> = repository.smileClawTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<SmileClawMemoryEntity>> = repository.smileClawMemoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<SmileClawMessageEntity>> = _currentSessionId
        .flatMapLatest { sid ->
            if (sid == null || sid <= 0L) flowOf(emptyList())
            else repository.observeSmileClawMessages(sid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val modelVariantsStatus: StateFlow<List<InstalledModelStatus>> = combine(
        prefs.importedModels,
        prefs.bookmarkedModelIds,
        downloadState,
        _fileRefreshTick,
    ) { imported, bookmarks, dlState, _ ->
        val importedVariants = imported.map {
            SmileClawModelVariant(
                id = it.id,
                fileName = it.fileName,
                displayLabel = it.fileName,
                sizeLabel = formatByteSize(it.sizeBytes),
                approxSizeBytes = it.sizeBytes,
                downloadUrl = "",
                isImported = true,
                supportsReasoning = inferGgufSupportsReasoning(it.fileName),
                customFilePath = it.filePath,
            )
        }
        (LFM3_DEFAULT_CATALOG + importedVariants).map { variant ->
            val file = variant.resolveFile(app)
            val part = variant.resolvePartFile(app)
            val installed = SmileClawDownloadService.isValidCompleteModelFile(file, variant)
            val partBytes = if (part.exists()) part.length() else 0L
            InstalledModelStatus(
                variant = variant,
                isInstalled = installed,
                isBookmarked = variant.id in bookmarks,
                actualSizeBytes = if (installed) file.length() else variant.approxSizeBytes,
                partialBytes = if (dlState is ModelDownloadState.Downloading && dlState.modelId == variant.id) {
                    dlState.bytesDownloaded
                } else {
                    partBytes
                },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeModelSupportsThink: StateFlow<Boolean> = combine(
        providerMode,
        openRouterModelId,
        _openRouterModels,
        activeModelId,
        prefs.importedModels,
    ) { mode, orModelId, orModels, localModelId, imported ->
        if (mode == SmileClawProviderMode.OPENROUTER) {
            orModels.firstOrNull { it.id.equals(orModelId, ignoreCase = true) }?.supportsReasoning == true
        } else {
            val fromCatalog = LFM3_DEFAULT_CATALOG.firstOrNull { it.id == localModelId }
            if (fromCatalog != null) {
                fromCatalog.supportsReasoning
            } else {
                val fromImported = imported.firstOrNull { it.id == localModelId }
                if (fromImported != null) inferGgufSupportsReasoning(fromImported.fileName) else false
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private var lastAutoSpokenMessageId: Long = -1L

    init {
        viewModelScope.launch {
            ensureActiveSession()
        }

        // Auto-load downloaded model into memory when download reaches 100%
        viewModelScope.launch {
            downloadState.collect { dl ->
                if (dl is ModelDownloadState.Completed) {
                    _fileRefreshTick.value++
                    prefs.setActiveModelId(dl.modelId)
                    SmileClawEngine.ensureModelLoaded(
                        modelId = dl.modelId,
                        modelName = dl.fileName,
                        modelPath = dl.filePath,
                    )
                    SmileClawDownloadService.resetCompletedOrError()
                }
            }
        }

        // Auto-load the active installed model if ready on startup (when in OFFLINE mode)
        viewModelScope.launch {
            if (providerMode.value == SmileClawProviderMode.OFFLINE) {
                autoLoadActiveModelIfInstalled()
            }
        }

        // Sync OpenRouter key from signed-in account and fetch live OpenRouter model catalog
        viewModelScope.launch {
            refreshOpenRouterAccountSync()
            refreshOpenRouterModels()
        }

        // Auto-speak latest assistant reply when TTS Auto-Speak is enabled
        viewModelScope.launch {
            messages.collect { list ->
                val latest = list.lastOrNull() ?: return@collect
                if (ttsAutoSpeak.value &&
                    latest.role == "assistant" &&
                    latest.id != lastAutoSpokenMessageId &&
                    !liveStreamingState.value.isGenerating &&
                    SmileClawInferenceService.isAppInForeground
                ) {
                    lastAutoSpokenMessageId = latest.id
                    ttsController.speak(latest.id, latest.content, "auto")
                }
            }
        }
    }

    private suspend fun ensureActiveSession(): Long {
        val existingId = _currentSessionId.value
        if (existingId != null && existingId > 0L) {
            if (repository.getSmileClawSessionById(existingId) != null) return existingId
        }
        val latest = repository.getLatestSmileClawSession()
        if (latest != null) {
            _currentSessionId.value = latest.id
            return latest.id
        }
        val newId = repository.createSmileClawSession(
            title = "New Chat",
            modelName = currentSessionModelLabel(),
        )
        _currentSessionId.value = newId
        return newId
    }

    private fun currentSessionModelLabel(): String =
        if (providerMode.value == SmileClawProviderMode.OPENROUTER) {
            openRouterModelId.value.substringAfter('/')
        } else {
            activeModelVariant().fileName
        }

    fun activeModelVariant(): SmileClawModelVariant {
        val id = activeModelId.value
        val fromStatuses = modelVariantsStatus.value.firstOrNull { it.variant.id == id }?.variant
        if (fromStatuses != null) return fromStatuses
        val fromImported = prefs.importedModels.value.firstOrNull { it.id == id }?.let {
            SmileClawModelVariant(
                id = it.id,
                fileName = it.fileName,
                displayLabel = it.fileName,
                sizeLabel = formatByteSize(it.sizeBytes),
                approxSizeBytes = it.sizeBytes,
                downloadUrl = "",
                isImported = true,
                supportsReasoning = inferGgufSupportsReasoning(it.fileName),
                customFilePath = it.filePath,
            )
        }
        return fromImported ?: LFM3_DEFAULT_CATALOG.first { it.isRecommended }
    }

    fun isActiveModelInstalled(): Boolean {
        val variant = activeModelVariant()
        val file = variant.resolveFile(app)
        return SmileClawDownloadService.isValidCompleteModelFile(file, variant)
    }

    fun autoLoadActiveModelIfInstalled() {
        viewModelScope.launch {
            val variant = activeModelVariant()
            val file = variant.resolveFile(app)
            if (SmileClawDownloadService.isValidCompleteModelFile(file, variant)) {
                SmileClawEngine.ensureModelLoaded(
                    modelId = variant.id,
                    modelName = variant.fileName,
                    modelPath = file.absolutePath,
                )
            }
        }
    }

    fun markExploreHubNoticeSeen() {
        prefs.setHasSeenExploreHubNotice(true)
    }

    fun setSmileClawPinned(pinned: Boolean) {
        prefs.setSmileClawPinned(pinned)
        _uiNotice.value = if (pinned) {
            "Smile Offline Assistant pinned to navigation bar"
        } else {
            "Smile Offline Assistant unpinned from navigation bar"
        }
    }

    fun toggleSmileClawFavorite(): Boolean {
        val pinned = prefs.toggleSmileClawPinned()
        _uiNotice.value = if (pinned) {
            "Smile Offline Assistant pinned to navigation bar"
        } else {
            "Smile Offline Assistant unpinned from navigation bar"
        }
        return pinned
    }

    fun addSmileClawHomeShortcut(onFinished: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            when (val res = SmileClawShortcutHelper.pinSmileClawToHomeScreen(app)) {
                PinShortcutResult.Requested -> {
                    _uiNotice.value = "Confirm adding Smile Offline Assistant to your Home screen"
                    onFinished(true)
                }
                PinShortcutResult.NotSupportedByLauncher -> {
                    _uiNotice.value = "Your launcher does not support automatic pinned shortcuts"
                    onFinished(false)
                }
                is PinShortcutResult.Failed -> {
                    _uiNotice.value = res.message
                    onFinished(false)
                }
            }
        }
    }

    fun setThinkEnabled(enabled: Boolean) {
        prefs.setThinkEnabled(enabled)
    }

    fun toggleTtsAutoSpeak() {
        val next = !ttsAutoSpeak.value
        prefs.setTtsAutoSpeak(next)
        if (!next) ttsController.stop()
    }

    fun setTtsLocaleTag(tag: String) {
        prefs.setTtsLocaleTag(tag)
    }

    fun toggleSpeakMessage(message: SmileClawMessageEntity) {
        ttsController.speak(message.id, message.content, "auto")
    }

    fun toggleBookmarkModel(modelId: String) {
        prefs.toggleBookmarkedModel(modelId)
    }

    fun setProviderMode(mode: SmileClawProviderMode) {
        prefs.setProviderMode(mode)
        if (mode == SmileClawProviderMode.OFFLINE) {
            autoLoadActiveModelIfInstalled()
        } else if (!_openRouterKeyInfo.value.hasKey) {
            _uiNotice.value = "Add your OpenRouter API key in Settings to chat online"
        }
    }

    fun selectOpenRouterModel(modelId: String) {
        val clean = modelId.trim().ifBlank { DEFAULT_OPENROUTER_MODEL_ID }
        prefs.setOpenRouterModelId(clean)
        prefs.setProviderMode(SmileClawProviderMode.OPENROUTER)
        _uiNotice.value = "Switched to ${clean.substringAfter('/')}"
    }

    fun refreshOpenRouterModels() {
        if (_openRouterModelsLoading.value) return
        viewModelScope.launch {
            _openRouterModelsLoading.value = true
            _openRouterModelsError.value = null
            val res = OpenRouterClient.fetchModels(secureStore.getLocalApiKey())
            res.onSuccess { list ->
                if (list.isNotEmpty()) {
                    _openRouterModels.value = list
                }
            }.onFailure { err ->
                _openRouterModelsError.value = err.message ?: "Could not load live models list"
            }
            _openRouterModelsLoading.value = false
        }
    }

    fun refreshOpenRouterAccountSync() {
        viewModelScope.launch {
            val info = secureStore.syncFromAccountIfSignedIn()
            _openRouterKeyInfo.value = info
        }
    }

    fun verifyAndSaveOpenRouterKey(rawKey: String, onDone: (Boolean) -> Unit = {}) {
        val clean = rawKey.trim()
        if (clean.isBlank()) {
            _openRouterKeyError.value = "Paste your OpenRouter API key first."
            onDone(false)
            return
        }
        viewModelScope.launch {
            _isVerifyingOpenRouterKey.value = true
            _openRouterKeyError.value = null
            val verify = OpenRouterClient.verifyApiKey(clean)
            if (!verify.valid) {
                _openRouterKeyError.value = verify.errorMessage ?: "Invalid OpenRouter API key."
                _isVerifyingOpenRouterKey.value = false
                onDone(false)
                return@launch
            }
            val saved = secureStore.saveAndSyncApiKey(
                apiKey = clean,
                label = verify.label,
                verified = true,
                limitRemainingText = verify.limitRemainingText,
            )
            _openRouterKeyInfo.value = saved
            _isVerifyingOpenRouterKey.value = false
            _uiNotice.value = if (saved.syncedToAccount) {
                "OpenRouter key verified & saved to your account"
            } else {
                "OpenRouter key verified & encrypted on this device"
            }
            refreshOpenRouterModels()
            onDone(true)
        }
    }

    fun clearOpenRouterKey() {
        viewModelScope.launch {
            secureStore.clearApiKey()
            _openRouterKeyInfo.value = OpenRouterKeyInfo()
            _openRouterKeyError.value = null
            if (providerMode.value == SmileClawProviderMode.OPENROUTER) {
                prefs.setProviderMode(SmileClawProviderMode.OFFLINE)
            }
            _uiNotice.value = "OpenRouter key removed"
        }
    }

    fun selectOrDownloadModel(variant: SmileClawModelVariant) {
        prefs.setProviderMode(SmileClawProviderMode.OFFLINE)
        val file = variant.resolveFile(app)
        if (SmileClawDownloadService.isValidCompleteModelFile(file, variant)) {
            prefs.setActiveModelId(variant.id)
            viewModelScope.launch {
                val res = SmileClawEngine.ensureModelLoaded(variant.id, variant.fileName, file.absolutePath)
                if (res.isFailure) {
                    _uiNotice.value = res.exceptionOrNull()?.message ?: "Failed to load model"
                }
            }
        } else {
            prefs.setActiveModelId(variant.id)
            SmileClawDownloadService.startDownload(app, variant)
        }
    }

    fun startDefaultModelDownload() {
        val target = LFM3_DEFAULT_CATALOG.firstOrNull { it.id == activeModelId.value }
            ?: LFM3_DEFAULT_CATALOG.firstOrNull { it.isLighter }
            ?: LFM3_DEFAULT_CATALOG.first { it.isRecommended }
        selectOrDownloadModel(target)
    }

    fun pauseDownload() = SmileClawDownloadService.pauseDownload(app)

    fun resumeDownload() {
        val dl = downloadState.value
        val modelId = when (dl) {
            is ModelDownloadState.Paused -> dl.modelId
            is ModelDownloadState.Error -> dl.modelId
            else -> activeModelId.value
        }
        SmileClawDownloadService.resumeDownload(app, modelId)
    }

    fun cancelDownload() {
        SmileClawDownloadService.cancelDownload(app)
        _fileRefreshTick.value++
    }

    fun deleteInstalledModel(variant: SmileClawModelVariant) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = variant.resolveFile(app)
            val part = variant.resolvePartFile(app)
            val engine = engineState.value
            if (engine is EngineState.Ready && engine.modelId == variant.id) {
                SmileClawEngine.unloadModel()
            }
            runCatching { if (file.exists()) file.delete() }
            runCatching { if (part.exists()) part.delete() }
            if (variant.isImported) {
                prefs.removeImportedModel(variant.id)
            }
            _fileRefreshTick.value++
            _uiNotice.value = "Removed ${variant.fileName}"
        }
    }

    fun importLocalGguf(uri: Uri) {
        viewModelScope.launch {
            _isImportingModel.value = true
            val result = withContext(Dispatchers.IO) {
                SmileClawDownloadService.importGgufFromUri(app, uri)
            }
            _isImportingModel.value = false
            result.onSuccess { imported ->
                prefs.addImportedModel(imported)
                prefs.setActiveModelId(imported.id)
                _fileRefreshTick.value++
                SmileClawEngine.ensureModelLoaded(
                    modelId = imported.id,
                    modelName = imported.fileName,
                    modelPath = imported.filePath,
                )
                _uiNotice.value = "Imported ${imported.fileName}"
            }.onFailure { err ->
                _uiNotice.value = err.message ?: "Could not import GGUF file"
            }
        }
    }

    fun createNewChat() {
        viewModelScope.launch {
            if (liveStreamingState.value.isGenerating) {
                SmileClawInferenceService.stopGeneration(app)
            }
            ttsController.stop()
            val newId = repository.createSmileClawSession(
                title = "New Chat",
                modelName = currentSessionModelLabel(),
            )
            _currentSessionId.value = newId
        }
    }

    fun openSession(sessionId: Long) {
        if (sessionId <= 0L) return
        viewModelScope.launch {
            if (repository.getSmileClawSessionById(sessionId) != null) {
                _currentSessionId.value = sessionId
            }
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSmileClawSession(sessionId)
            if (_currentSessionId.value == sessionId) {
                _currentSessionId.value = null
                ensureActiveSession()
            }
        }
    }

    fun sendUserMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (liveStreamingState.value.isGenerating) return

        val mode = providerMode.value
        val variant = activeModelVariant()
        val modelFile = variant.resolveFile(app)

        if (mode == SmileClawProviderMode.OPENROUTER) {
            if (!_openRouterKeyInfo.value.hasKey || secureStore.getLocalApiKey().isNullOrBlank()) {
                _uiNotice.value = "Add & verify your OpenRouter API key in Settings first"
                return
            }
        } else {
            if (!SmileClawDownloadService.isValidCompleteModelFile(modelFile, variant)) {
                _uiNotice.value = "Download ${variant.fileName} first, import a .gguf, or switch to OpenRouter online"
                return
            }
        }

        viewModelScope.launch {
            val sid = ensureActiveSession()
            val session = repository.getSmileClawSessionById(sid)
            if (session != null && (session.title == "New Chat" || session.title.isBlank())) {
                repository.updateSmileClawSessionTitle(sid, clean.take(42))
            }

            repository.insertSmileClawMessage(
                SmileClawMessageEntity(
                    sessionId = sid,
                    role = "user",
                    content = clean,
                ),
            )

            val effectiveThink = thinkEnabled.value && activeModelSupportsThink.value
            SmileClawInferenceService.startGeneration(
                context = app,
                sessionId = sid,
                userPrompt = clean,
                modelId = variant.id,
                modelName = variant.fileName,
                modelPath = modelFile.absolutePath,
                thinkEnabled = effectiveThink,
                providerMode = mode,
                openRouterModelId = openRouterModelId.value,
            )
        }
    }

    fun stopGeneration() {
        SmileClawInferenceService.stopGeneration(app)
    }

    fun deleteMessage(messageId: Long) {
        viewModelScope.launch {
            repository.deleteSmileClawMessage(messageId)
        }
    }

    fun saveNote(id: Long = 0L, title: String, content: String) {
        val cleanTitle = title.trim().ifBlank { "Untitled Note" }
        val cleanContent = content.trim()
        if (cleanContent.isBlank()) return
        viewModelScope.launch {
            repository.upsertSmileClawNote(
                SmileClawNoteEntity(
                    id = id,
                    title = cleanTitle,
                    content = cleanContent,
                ),
            )
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            repository.deleteSmileClawNote(noteId)
        }
    }

    fun saveScheduledTask(id: Long = 0L, title: String, prompt: String, scheduledAtMs: Long) {
        val cleanTitle = title.trim().ifBlank { "Scheduled Task" }
        val cleanPrompt = prompt.trim().ifBlank { cleanTitle }
        val safeTime = scheduledAtMs.coerceAtLeast(System.currentTimeMillis() + 10_000L)
        viewModelScope.launch {
            val entity = SmileClawTaskEntity(
                id = id,
                title = cleanTitle,
                prompt = cleanPrompt,
                isoDatetime = SmileClawToolParser.formatIso8601(safeTime),
                scheduledAtMs = safeTime,
                status = "SCHEDULED",
            )
            val savedId = repository.upsertSmileClawTask(entity)
            val workId = SmileClawTaskScheduler.scheduleTask(app, entity.copy(id = savedId))
            repository.updateSmileClawTaskWorkId(savedId, workId)
        }
    }

    fun deleteScheduledTask(task: SmileClawTaskEntity) {
        viewModelScope.launch {
            SmileClawTaskScheduler.cancelTask(app, task.id, task.workRequestId)
            repository.deleteSmileClawTask(task.id)
        }
    }

    fun saveMemoryFact(id: Long = 0L, fact: String) {
        val clean = fact.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.upsertSmileClawMemory(
                SmileClawMemoryEntity(id = id, fact = clean),
            )
        }
    }

    fun deleteMemoryFact(memoryId: Long) {
        viewModelScope.launch {
            repository.deleteSmileClawMemory(memoryId)
        }
    }

    fun clearNotice() {
        _uiNotice.value = null
    }

    override fun onCleared() {
        ttsController.shutdown()
        super.onCleared()
    }
}
