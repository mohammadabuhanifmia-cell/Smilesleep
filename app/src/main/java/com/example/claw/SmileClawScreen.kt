package com.example.claw

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.launch

@Composable
fun SmileClawScreen(
    viewModel: SmileClawViewModel,
    initialAction: ExploreHubLaunchAction = ExploreHubLaunchAction.SMILE_CLAW_CHAT,
    openScheduleImmediately: Boolean = false,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val scope = rememberCoroutineScope()

    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val currentSessionId by viewModel.currentSessionId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val modelStatuses by viewModel.modelVariantsStatus.collectAsStateWithLifecycle()
    val activeModelId by viewModel.activeModelId.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val engineState by viewModel.engineState.collectAsStateWithLifecycle()
    val liveStreaming by viewModel.liveStreamingState.collectAsStateWithLifecycle()
    val thinkEnabled by viewModel.thinkEnabled.collectAsStateWithLifecycle()
    val ttsAutoSpeak by viewModel.ttsAutoSpeak.collectAsStateWithLifecycle()
    val ttsLocaleTag by viewModel.ttsLocaleTag.collectAsStateWithLifecycle()
    val speakingMessageId by viewModel.speakingMessageId.collectAsStateWithLifecycle()
    val isPinned by viewModel.isSmileClawPinned.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImportingModel.collectAsStateWithLifecycle()
    val uiNotice by viewModel.uiNotice.collectAsStateWithLifecycle()

    var inputText by rememberSaveable { mutableStateOf("") }
    var showModelSheet by rememberSaveable { mutableStateOf(initialAction == ExploreHubLaunchAction.SMILE_CLAW_MODELS) }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    var showWorkspaceSheet by rememberSaveable {
        mutableStateOf(
            openScheduleImmediately ||
                initialAction == ExploreHubLaunchAction.SMILE_CLAW_SCHEDULE_NOTES ||
                initialAction == ExploreHubLaunchAction.SMILE_CLAW_MEMORY,
        )
    }
    var workspaceInitialTab by rememberSaveable {
        mutableIntStateOf(if (initialAction == ExploreHubLaunchAction.SMILE_CLAW_MEMORY) 2 else 0)
    }
    var showPlusMenu by remember { mutableStateOf(false) }
    var showPromptsMenu by remember { mutableStateOf(false) }
    var showTtsMenu by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val isScrolledUp by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 1 && lastVisible < total - 2
        }
    }

    val ggufPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importLocalGguf(uri)
        }
    }

    LaunchedEffect(uiNotice) {
        val msg = uiNotice ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.clearNotice()
    }

    LaunchedEffect(messages.size, liveStreaming.rawText.length) {
        val total = messages.size + if (liveStreaming.isGenerating) 1 else 0
        if (total > 0 && !isScrolledUp) {
            listState.animateScrollToItem((total - 1).coerceAtLeast(0))
        }
    }

    val activeSession = remember(sessions, currentSessionId) {
        sessions.firstOrNull { it.id == currentSessionId }
    }
    val activeStatus = remember(modelStatuses, activeModelId) {
        modelStatuses.firstOrNull { it.variant.id == activeModelId } ?: modelStatuses.firstOrNull()
    }
    val activeModelLabel = activeStatus?.variant?.displayLabel ?: activeModelId

    val copyToClipboard: (String) -> Unit = { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Smile Claw", text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("smile_claw_screen"),
        color = if (smile.isNight) MaterialTheme.colorScheme.background else Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("smile_claw_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }

                IconButton(
                    onClick = { showHistorySheet = true },
                    modifier = Modifier.testTag("smile_claw_history_drawer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Open chat history drawer",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }

                // Title + Model Selector Pill
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showModelSheet = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("smile_claw_model_selector_pill"),
                ) {
                    Text(
                        text = activeSession?.title?.takeIf { it.isNotBlank() && it != "New Chat" } ?: "Smile Claw",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.5.sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val dotColor = when (engineState) {
                            is EngineState.Ready -> smile.successIcon
                            is EngineState.Loading -> smile.amberIcon
                            is EngineState.Error -> smile.coralIcon
                            EngineState.Unloaded -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Text(
                            text = activeModelLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Select model",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.createNewChat() },
                    modifier = Modifier.testTag("smile_claw_new_chat_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = "New chat",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }

                IconButton(
                    onClick = {
                        workspaceInitialTab = 0
                        showWorkspaceSheet = true
                    },
                    modifier = Modifier.testTag("smile_claw_schedule_notes_button"),
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Outlined.EventNote,
                            contentDescription = "Schedule, Notes and Memory",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                        val activeCount = tasks.count { it.status == "SCHEDULED" } + notes.size
                        if (activeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(primary),
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { viewModel.toggleSmileClawFavorite() },
                    modifier = Modifier.testTag("smile_claw_favorite_pin_button"),
                ) {
                    Icon(
                        imageVector = if (isPinned) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (isPinned) "Remove Smile Claw from favorites" else "Pin Smile Claw to navigation bar",
                        tint = if (isPinned) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            HorizontalDivider(color = smile.divider.copy(alpha = 0.65f))

            // Model Download / Memory Loading Banner
            ModelStatusBanner(
                activeStatus = activeStatus,
                downloadState = downloadState,
                engineState = engineState,
                isImporting = isImporting,
                onDownloadDefault = { viewModel.startDefaultModelDownload() },
                onPause = { viewModel.pauseDownload() },
                onResume = { viewModel.resumeDownload() },
                onCancel = { viewModel.cancelDownload() },
                onImportGguf = { ggufPickerLauncher.launch(arrayOf("*/*")) },
                onOpenModels = { showModelSheet = true },
                onReloadModel = { viewModel.autoLoadActiveModelIfInstalled() },
            )

            // Message Stream Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val isLiveHere = liveStreaming.isGenerating && liveStreaming.sessionId == currentSessionId
                if (messages.isEmpty() && !isLiveHere) {
                    SmileClawEmptyState(
                        isModelInstalled = activeStatus?.isInstalled == true,
                        onPromptSuggestion = { prompt ->
                            if (activeStatus?.isInstalled == true) {
                                viewModel.sendUserMessage(prompt)
                            } else {
                                inputText = prompt
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .align(Alignment.TopCenter),
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            if (msg.role == "user") {
                                SmileClawUserMessageBubble(
                                    message = msg,
                                    onCopy = copyToClipboard,
                                    onDelete = { viewModel.deleteMessage(msg.id) },
                                )
                            } else {
                                val badges = remember(msg.toolSummaryJson) {
                                    SmileClawToolParser.decodeToolBadges(msg.toolSummaryJson)
                                }
                                SmileClawAssistantMessageBlock(
                                    messageId = msg.id,
                                    reasoning = msg.reasoning,
                                    content = msg.content,
                                    toolBadges = badges,
                                    metricsText = msg.metricsText,
                                    isStreaming = false,
                                    isThinkingLiveOpen = false,
                                    isSpeakingThisMessage = speakingMessageId == msg.id,
                                    onToggleSpeak = { viewModel.toggleSpeakMessage(msg) },
                                    onCopy = copyToClipboard,
                                    onDelete = { viewModel.deleteMessage(msg.id) },
                                )
                            }
                        }

                        if (isLiveHere) {
                            item(key = "live_streaming_reply") {
                                if (!liveStreaming.statusLabel.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = smile.blueSoft,
                                        modifier = Modifier.padding(vertical = 6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = liveStreaming.statusLabel!!,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = primary,
                                            )
                                        }
                                    }
                                }
                                SmileClawAssistantMessageBlock(
                                    messageId = -99L,
                                    reasoning = liveStreaming.reasoningText.takeIf { it.isNotBlank() },
                                    content = liveStreaming.answerText,
                                    toolBadges = emptyList(),
                                    metricsText = liveStreaming.metrics?.formatSummary(),
                                    isStreaming = true,
                                    isThinkingLiveOpen = liveStreaming.isThinkingOpen,
                                    isSpeakingThisMessage = false,
                                    onToggleSpeak = {},
                                    onCopy = copyToClipboard,
                                    onDelete = null,
                                )
                            }
                        }
                    }
                }

                // Floating Scroll-to-Bottom Button (matching Screenshot 3)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isScrolledUp,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 14.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (smile.isNight) primary else Color(0xFF2B2B2B),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                scope.launch {
                                    val target = (messages.size - 1).coerceAtLeast(0)
                                    listState.animateScrollToItem(target)
                                }
                            }
                            .testTag("smile_claw_scroll_bottom_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "Scroll to latest message",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Bottom Message Composer Bar (matching Screenshots 1, 3, 4)
            SmileClawComposerBar(
                inputText = inputText,
                onInputTextChange = { inputText = it },
                thinkEnabled = thinkEnabled,
                onToggleThink = { viewModel.setThinkEnabled(!thinkEnabled) },
                ttsAutoSpeak = ttsAutoSpeak,
                ttsLocaleTag = ttsLocaleTag,
                onToggleTtsAutoSpeak = { viewModel.toggleTtsAutoSpeak() },
                onSelectTtsLocale = { viewModel.setTtsLocaleTag(it) },
                isGenerating = liveStreaming.isGenerating,
                canSend = inputText.isNotBlank(),
                onSend = {
                    val toSend = inputText
                    inputText = ""
                    viewModel.sendUserMessage(toSend)
                },
                onStop = { viewModel.stopGeneration() },
                showPlusMenu = showPlusMenu,
                onShowPlusMenuChange = { showPlusMenu = it },
                showPromptsMenu = showPromptsMenu,
                onShowPromptsMenuChange = { showPromptsMenu = it },
                showTtsMenu = showTtsMenu,
                onShowTtsMenuChange = { showTtsMenu = it },
                onOpenModels = { showModelSheet = true },
                onImportGguf = { ggufPickerLauncher.launch(arrayOf("*/*")) },
                onNewChat = { viewModel.createNewChat() },
                onInsertPrompt = { prompt ->
                    inputText = prompt
                },
            )
        }
    }

    if (showModelSheet) {
        SmileClawModelSelectorSheet(
            modelStatuses = modelStatuses,
            activeModelId = activeModelId,
            downloadState = downloadState,
            engineState = engineState,
            isImporting = isImporting,
            onSelectOrDownload = { variant ->
                viewModel.selectOrDownloadModel(variant)
            },
            onPauseDownload = { viewModel.pauseDownload() },
            onResumeDownload = { viewModel.resumeDownload() },
            onCancelDownload = { viewModel.cancelDownload() },
            onDeleteModel = { viewModel.deleteInstalledModel(it) },
            onToggleBookmark = { viewModel.toggleBookmarkModel(it) },
            onImportLocalGguf = { ggufPickerLauncher.launch(arrayOf("*/*")) },
            onDismiss = { showModelSheet = false },
        )
    }

    if (showHistorySheet) {
        SmileClawHistorySheet(
            sessions = sessions,
            currentSessionId = currentSessionId,
            onSelectSession = { viewModel.openSession(it) },
            onCreateNewChat = { viewModel.createNewChat() },
            onDeleteSession = { viewModel.deleteSession(it) },
            onDismiss = { showHistorySheet = false },
        )
    }

    if (showWorkspaceSheet) {
        SmileClawWorkspaceSheet(
            initialTab = workspaceInitialTab,
            tasks = tasks,
            notes = notes,
            memories = memories,
            onSaveTask = { id, title, prompt, timeMs -> viewModel.saveScheduledTask(id, title, prompt, timeMs) },
            onDeleteTask = { viewModel.deleteScheduledTask(it) },
            onSaveNote = { id, title, content -> viewModel.saveNote(id, title, content) },
            onDeleteNote = { viewModel.deleteNote(it) },
            onSaveMemory = { id, fact -> viewModel.saveMemoryFact(id, fact) },
            onDeleteMemory = { viewModel.deleteMemoryFact(it) },
            onDismiss = { showWorkspaceSheet = false },
        )
    }
}

@Composable
private fun ModelStatusBanner(
    activeStatus: InstalledModelStatus?,
    downloadState: ModelDownloadState,
    engineState: EngineState,
    isImporting: Boolean,
    onDownloadDefault: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onImportGguf: () -> Unit,
    onOpenModels: () -> Unit,
    onReloadModel: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    when {
        downloadState is ModelDownloadState.Downloading -> {
            Surface(
                color = smile.blueSoft,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Downloading ${downloadState.fileName} (${downloadState.percent}%)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row {
                            IconButton(onClick = onPause) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause download", tint = primary)
                            }
                            TextButton(onClick = onCancel) {
                                Text("Cancel")
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { downloadState.progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "${formatByteSize(downloadState.bytesDownloaded)} / ${formatByteSize(downloadState.totalBytes)} • ${formatByteSize(downloadState.bytesPerSec)}/s",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        downloadState is ModelDownloadState.Paused -> {
            Surface(
                color = smile.amberSoft,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (downloadState.waitingForNetwork) {
                                    "Waiting for network to auto-resume (${downloadState.percent}%)"
                                } else {
                                    "Download paused (${downloadState.percent}%)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${formatByteSize(downloadState.bytesDownloaded)} / ${formatByteSize(downloadState.totalBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            TextButton(onClick = onResume) {
                                Text("Resume")
                            }
                            TextButton(onClick = onCancel) {
                                Text("Cancel")
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { downloadState.progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        downloadState is ModelDownloadState.Error -> {
            Surface(
                color = smile.alertBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = downloadState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = smile.alertText,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onResume) { Text("Retry") }
                }
            }
        }

        engineState is EngineState.Loading -> {
            Surface(
                color = smile.blueSoft,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Loading Model into Memory... (${engineState.modelName})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = primary,
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        engineState is EngineState.Error -> {
            Surface(
                color = smile.alertBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = engineState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = smile.alertText,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onReloadModel) { Text("Retry") }
                }
            }
        }

        activeStatus?.isInstalled != true -> {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Install Offline AI Model (LiquidAI LFM3-1.7B)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Download LFM3-1.7B-Q4_K_M.gguf (~1.10 GB) once for private, offline Arabic & English reasoning, or import an existing .gguf file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onDownloadDefault,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_lfm3_default_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download (1.10 GB)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onImportGguf,
                            enabled = !isImporting,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("banner_import_gguf_button"),
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(if (isImporting) "Importing" else "Import")
                        }
                    }
                    TextButton(
                        onClick = onOpenModels,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    ) {
                        Text("View all 6 LFM3 quantization files")
                    }
                }
            }
        }
    }
}

@Composable
private fun SmileClawEmptyState(
    isModelInstalled: Boolean,
    onPromptSuggestion: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val suggestions = remember {
        listOf(
            "Remind me tomorrow at 9:00 AM to review my notes",
            "Save a note titled Weekend Plan with 3 priorities",
            "Remember that I prefer concise replies in Arabic & English",
            "اشرح لي مفهوم الذكاء الاصطناعي المحلي باختصار",
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = smile.blueSoft,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Smile Claw",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (isModelInstalled) {
                "Offline reasoning, Arabic/English chat, memory, notes & scheduled tasks."
            } else {
                "Download LFM3-1.7B above or import a local .gguf file to start chatting offline."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(18.dp))
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            suggestions.forEachIndexed { idx, prompt ->
                val dir = detectTextDirection(prompt)
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.mutedPill.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPromptSuggestion(prompt) }
                            .testTag("smile_claw_suggestion_$idx"),
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmileClawComposerBar(
    inputText: String,
    onInputTextChange: (String) -> Unit,
    thinkEnabled: Boolean,
    onToggleThink: () -> Unit,
    ttsAutoSpeak: Boolean,
    ttsLocaleTag: String,
    onToggleTtsAutoSpeak: () -> Unit,
    onSelectTtsLocale: (String) -> Unit,
    isGenerating: Boolean,
    canSend: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    showPlusMenu: Boolean,
    onShowPlusMenuChange: (Boolean) -> Unit,
    showPromptsMenu: Boolean,
    onShowPromptsMenuChange: (Boolean) -> Unit,
    showTtsMenu: Boolean,
    onShowTtsMenuChange: (Boolean) -> Unit,
    onOpenModels: () -> Unit,
    onImportGguf: () -> Unit,
    onNewChat: () -> Unit,
    onInsertPrompt: (String) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val inputDir = remember(inputText) { detectTextDirection(inputText) }
    val darkFill = if (smile.isNight) primary else Color(0xFF141414)

    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = if (smile.isNight) smile.cardSurface else Color(0xFFFAFAFA),
        border = BorderStroke(1.dp, smile.divider),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides inputDir) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = "Type your message here",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputTextChange,
                        maxLines = 5,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smile_claw_message_input"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // + Action Menu
                    Box {
                        IconButton(
                            onClick = { onShowPlusMenuChange(true) },
                            modifier = Modifier.testTag("smile_claw_plus_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Model and chat actions",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = showPlusMenu,
                            onDismissRequest = { onShowPlusMenuChange(false) },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Import local .gguf model") },
                                leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                                onClick = {
                                    onShowPlusMenuChange(false)
                                    onImportGguf()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Browse & download LFM3 models") },
                                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                onClick = {
                                    onShowPlusMenuChange(false)
                                    onOpenModels()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Start new chat") },
                                leadingIcon = { Icon(Icons.Outlined.EditNote, contentDescription = null) },
                                onClick = {
                                    onShowPlusMenuChange(false)
                                    onNewChat()
                                },
                            )
                        }
                    }

                    // ^ Quick Agent Prompts Chevron Button
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = if (smile.isNight) smile.mutedPill else Color(0xFF707070),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { onShowPromptsMenuChange(true) }
                                .testTag("smile_claw_quick_prompts_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Quick agent prompts",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showPromptsMenu,
                            onDismissRequest = { onShowPromptsMenuChange(false) },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Schedule a reminder task") },
                                onClick = {
                                    onShowPromptsMenuChange(false)
                                    onInsertPrompt("Schedule a task for 9:00 AM tomorrow to ")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Save a structured note") },
                                onClick = {
                                    onShowPromptsMenuChange(false)
                                    onInsertPrompt("Save a note titled ")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Remember a personal fact") },
                                onClick = {
                                    onShowPromptsMenuChange(false)
                                    onInsertPrompt("Remember this about me: ")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("تحدث معي بالعربية") },
                                onClick = {
                                    onShowPromptsMenuChange(false)
                                    onInsertPrompt("من فضلك ساعدني في ")
                                },
                            )
                        }
                    }

                    // Think Pill Toggle (Matches Screenshot 1 OFF & Screenshot 3 ON)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (thinkEnabled) darkFill else Color.Transparent,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (thinkEnabled) darkFill else smile.divider,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleThink)
                            .testTag("smile_claw_think_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = if (thinkEnabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Think",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = if (thinkEnabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Speaker + Language Dropdown Pill (Android TTS)
                    Box {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (ttsAutoSpeak) smile.blueSoft else smile.mutedPill,
                            border = if (ttsAutoSpeak) BorderStroke(1.dp, primary.copy(alpha = 0.45f)) else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { onShowTtsMenuChange(true) }
                                .testTag("smile_claw_tts_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (ttsAutoSpeak) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                                    contentDescription = "Voice readout settings",
                                    tint = if (ttsAutoSpeak) primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showTtsMenu,
                            onDismissRequest = { onShowTtsMenuChange(false) },
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (ttsAutoSpeak) "Auto-speak replies: ON" else "Auto-speak replies: OFF") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (ttsAutoSpeak) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    onShowTtsMenuChange(false)
                                    onToggleTtsAutoSpeak()
                                },
                            )
                            HorizontalDivider()
                            listOf("auto" to "Voice: Auto (AR / EN)", "en" to "Voice: English", "ar" to "Voice: العربية").forEach { (tag, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    trailingIcon = {
                                        if (ttsLocaleTag == tag) Icon(Icons.Rounded.Check, contentDescription = null, tint = primary)
                                    },
                                    onClick = {
                                        onShowTtsMenuChange(false)
                                        onSelectTtsLocale(tag)
                                    },
                                )
                            }
                        }
                    }

                    // Send / Stop Circular Button
                    if (isGenerating) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onStop)
                                .testTag("smile_claw_stop_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "Stop generating",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = if (canSend) darkFill else smile.mutedPill,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(enabled = canSend, onClick = onSend)
                                .testTag("smile_claw_send_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Send message",
                                    tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
