package com.example.claw

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SmileClawMemoryEntity
import com.example.data.SmileClawNoteEntity
import com.example.data.SmileClawSessionEntity
import com.example.data.SmileClawTaskEntity
import com.example.ui.theme.SmileTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmileClawModelSelectorSheet(
    modelStatuses: List<InstalledModelStatus>,
    activeModelId: String,
    providerMode: SmileClawProviderMode = SmileClawProviderMode.OFFLINE,
    openRouterModels: List<OpenRouterModelInfo> = emptyList(),
    openRouterModelId: String = DEFAULT_OPENROUTER_MODEL_ID,
    openRouterModelsLoading: Boolean = false,
    openRouterModelsError: String? = null,
    openRouterKeyInfo: OpenRouterKeyInfo = OpenRouterKeyInfo(),
    downloadState: ModelDownloadState,
    engineState: EngineState,
    onSelectOrDownload: (SmileClawModelVariant) -> Unit,
    onSelectOpenRouterModel: (String) -> Unit = {},
    onRefreshOpenRouterModels: () -> Unit = {},
    onOpenModelSettings: () -> Unit = {},
    onPauseDownload: () -> Unit,
    onResumeDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteModel: (SmileClawModelVariant) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by rememberSaveable(providerMode) {
        mutableIntStateOf(if (providerMode == SmileClawProviderMode.OPENROUTER) 0 else 1)
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var freeOnly by rememberSaveable { mutableStateOf(false) }

    val filteredOnlineModels = remember(openRouterModels, searchQuery, freeOnly) {
        val q = searchQuery.trim().lowercase(Locale.US)
        openRouterModels.filter { m ->
            (!freeOnly || m.isFree) && (
                q.isEmpty() ||
                    m.id.lowercase(Locale.US).contains(q) ||
                    m.name.lowercase(Locale.US).contains(q)
                )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = smile.cardSurface,
        dragHandle = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(width = 34.dp, height = 3.dp),
                ) {}
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(width = 34.dp, height = 3.dp),
                ) {}
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (selectedTab == 0) "OpenRouter" else "LiquidAI",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = 21.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (selectedTab == 0) "Online Cloud Models" else "Offline GGUF Models",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 23.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (selectedTab == 0) {
                    IconButton(
                        onClick = onRefreshOpenRouterModels,
                        enabled = !openRouterModelsLoading,
                        modifier = Modifier.testTag("openrouter_refresh_models_button"),
                    ) {
                        if (openRouterModelsLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh OpenRouter models",
                                tint = primary,
                            )
                        }
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Online (${openRouterModels.size})", maxLines = 1)
                        }
                    },
                    modifier = Modifier.testTag("model_sheet_tab_online"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Offline (${modelStatuses.size})", maxLines = 1)
                        }
                    },
                    modifier = Modifier.testTag("model_sheet_tab_offline"),
                )
            }

            if (selectedTab == 0) {
                if (!openRouterKeyInfo.hasKey) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.amberSoft,
                        border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "API key needed to chat online",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Free models are listed first. Add & verify your OpenRouter key in Settings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onOpenModelSettings()
                                },
                                modifier = Modifier.testTag("model_sheet_add_key_button"),
                            ) {
                                Text("Add Key", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search models (e.g. lfm, gemma, llama)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("openrouter_search_input"),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = !freeOnly,
                        onClick = { freeOnly = false },
                        label = { Text("All (${openRouterModels.size})") },
                        modifier = Modifier.testTag("openrouter_filter_all"),
                    )
                    FilterChip(
                        selected = freeOnly,
                        onClick = { freeOnly = true },
                        label = { Text("Free Only (${openRouterModels.count { it.isFree }})") },
                        modifier = Modifier.testTag("openrouter_filter_free"),
                    )
                }

                if (!openRouterModelsError.isNullOrBlank()) {
                    Text(
                        text = openRouterModelsError,
                        style = MaterialTheme.typography.bodySmall,
                        color = smile.coralIcon,
                    )
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                ) {
                    items(filteredOnlineModels, key = { it.id }) { model ->
                        val isActive = providerMode == SmileClawProviderMode.OPENROUTER &&
                            model.id.equals(openRouterModelId, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isActive) smile.blueSoft else if (smile.isNight) smile.mutedPill else Color(0xFFF1F1F1),
                            border = if (isActive) BorderStroke(1.5.dp, primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onSelectOpenRouterModel(model.id)
                                    onDismiss()
                                }
                                .testTag("openrouter_model_${model.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = model.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = model.id,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (model.isFree) smile.successSoft else smile.mutedPill,
                                        ) {
                                            Text(
                                                text = model.priceLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                ),
                                                color = if (model.isFree) smile.successIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        if (model.contextLabel.isNotBlank()) {
                                            Text(
                                                text = model.contextLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (model.supportsReasoning) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = smile.blueSoft,
                                            ) {
                                                Text(
                                                    text = "Think",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 10.sp,
                                                    ),
                                                    color = primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Active online model",
                                        tint = primary,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MetaChip(icon = Icons.Outlined.Schedule, label = "LFM2.5 & LFM3")
                    MetaChip(icon = Icons.Rounded.Download, label = "On-device")
                    MetaChip(icon = Icons.Rounded.Memory, label = "Private")
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                ) {
                    items(modelStatuses, key = { it.variant.id }) { status ->
                        val variant = status.variant
                        val isSelected = providerMode == SmileClawProviderMode.OFFLINE && variant.id == activeModelId
                        val isDownloadingThis = downloadState is ModelDownloadState.Downloading && downloadState.modelId == variant.id
                        val isPausedThis = downloadState is ModelDownloadState.Paused && downloadState.modelId == variant.id
                        val isLoadedThis = engineState is EngineState.Ready && engineState.modelId == variant.id
                        val isLoadingThis = engineState is EngineState.Loading && engineState.modelName == variant.fileName

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (smile.isNight) smile.mutedPill else Color(0xFFEEEEEE),
                            border = if (isSelected) BorderStroke(1.5.dp, primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectOrDownload(variant) }
                                .testTag("model_variant_${variant.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = variant.displayLabel,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 15.sp,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = if (status.isInstalled) {
                                                    "${formatByteSize(status.actualSizeBytes)} • Installed"
                                                } else {
                                                    variant.sizeLabel
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )

                                            if (variant.isLighter) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = smile.successSoft,
                                                ) {
                                                    Text(
                                                        text = "Lighter & Faster",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.sp,
                                                        ),
                                                        color = smile.successIcon,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    )
                                                }
                                            }

                                            if (variant.isMemoryTight) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = smile.coralSoft,
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Memory,
                                                            contentDescription = null,
                                                            tint = smile.coralIcon,
                                                            modifier = Modifier.size(13.dp),
                                                        )
                                                        Text(
                                                            text = "Memory tight",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.SemiBold,
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                        )
                                                    }
                                                }
                                            }

                                            if (isLoadedThis) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = smile.successSoft,
                                                ) {
                                                    Text(
                                                        text = "Active",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = smile.successIcon,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    )
                                                }
                                            } else if (isLoadingThis) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = smile.blueSoft,
                                                ) {
                                                    Text(
                                                        text = "Loading...",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = primary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { onToggleBookmark(variant.id) },
                                        modifier = Modifier.testTag("bookmark_model_${variant.id}"),
                                    ) {
                                        Icon(
                                            imageVector = if (status.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = "Bookmark model",
                                            tint = if (status.isBookmarked) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    when {
                                        isDownloadingThis -> {
                                            IconButton(onClick = onPauseDownload) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Pause,
                                                    contentDescription = "Pause download",
                                                    tint = primary,
                                                )
                                            }
                                        }

                                        isPausedThis -> {
                                            IconButton(onClick = onResumeDownload) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "Resume download",
                                                    tint = primary,
                                                )
                                            }
                                        }

                                        status.isInstalled -> {
                                            IconButton(onClick = { onDeleteModel(variant) }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Delete downloaded model",
                                                    tint = smile.coralIcon,
                                                )
                                            }
                                        }

                                        else -> {
                                            IconButton(onClick = { onSelectOrDownload(variant) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Download,
                                                    contentDescription = "Download model",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (isDownloadingThis) {
                                    val dl = downloadState as ModelDownloadState.Downloading
                                    LinearProgressIndicator(
                                        progress = { dl.progress },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${dl.percent}% • ${formatByteSize(dl.bytesDownloaded)} / ${formatByteSize(dl.totalBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = primary,
                                        )
                                        Text(
                                            text = "${formatByteSize(dl.bytesPerSec)}/s",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else if (isPausedThis) {
                                    val paused = downloadState as ModelDownloadState.Paused
                                    LinearProgressIndicator(
                                        progress = { paused.progress },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (paused.waitingForNetwork) {
                                                "Waiting for network • ${paused.percent}%"
                                            } else {
                                                "Paused • ${paused.percent}% (${formatByteSize(paused.bytesDownloaded)})"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = smile.amberIcon,
                                        )
                                        TextButton(onClick = onCancelDownload) {
                                            Text("Cancel")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmileClawHistorySheet(
    sessions: List<SmileClawSessionEntity>,
    currentSessionId: Long?,
    onSelectSession: (Long) -> Unit,
    onCreateNewChat: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = smile.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Chat Sessions",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Button(
                    onClick = {
                        onCreateNewChat()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("history_new_chat_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Chat")
                }
            }

            if (sessions.isEmpty()) {
                Text(
                    text = "No past sessions yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                ) {
                    items(sessions, key = { it.id }) { session ->
                        val active = session.id == currentSessionId
                        val dateLabel = remember(session.updatedAt) {
                            SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(session.updatedAt))
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) smile.blueSoft else smile.mutedPill.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (active) primary.copy(alpha = 0.5f) else smile.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onSelectSession(session.id)
                                    onDismiss()
                                }
                                .testTag("session_item_${session.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.title.ifBlank { "New Chat" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "$dateLabel • ${session.modelName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteSession(session.id) },
                                    modifier = Modifier.testTag("delete_session_${session.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete chat session",
                                        tint = smile.coralIcon,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmileClawWorkspaceSheet(
    initialTab: Int = 0,
    tasks: List<SmileClawTaskEntity>,
    notes: List<SmileClawNoteEntity>,
    memories: List<SmileClawMemoryEntity>,
    onSaveTask: (id: Long, title: String, prompt: String, scheduledAtMs: Long) -> Unit,
    onDeleteTask: (SmileClawTaskEntity) -> Unit,
    onSaveNote: (id: Long, title: String, content: String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onSaveMemory: (id: Long, fact: String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    var editingTask by remember { mutableStateOf<SmileClawTaskEntity?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }

    var editingNote by remember { mutableStateOf<SmileClawNoteEntity?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }

    var editingMemory by remember { mutableStateOf<SmileClawMemoryEntity?>(null) }
    var showMemoryDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = smile.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Agent Workspace",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Button(
                    onClick = {
                        when (selectedTab) {
                            0 -> {
                                editingTask = null
                                showTaskDialog = true
                            }
                            1 -> {
                                editingNote = null
                                showNoteDialog = true
                            }
                            else -> {
                                editingMemory = null
                                showMemoryDialog = true
                            }
                        }
                    },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("workspace_add_item_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (selectedTab) {
                            0 -> "New Task"
                            1 -> "New Note"
                            else -> "New Fact"
                        },
                    )
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Tasks (${tasks.size})") },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Notes (${notes.size})") },
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Memory (${memories.size})") },
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
            ) {
                when (selectedTab) {
                    0 -> {
                        if (tasks.isEmpty()) {
                            item {
                                WorkspaceEmptyState("No scheduled tasks yet. Ask Smile Claw to remind you or tap + New Task.")
                            }
                        } else {
                            items(tasks, key = { it.id }) { task ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = smile.mutedPill.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, smile.divider),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = task.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (task.status == "COMPLETED") smile.successSoft else smile.blueSoft,
                                                ) {
                                                    Text(
                                                        text = task.status,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = if (task.status == "COMPLETED") smile.successIcon else primary,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = SmileClawToolParser.formatFriendlyTime(task.scheduledAtMs),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = primary,
                                            )
                                            Text(
                                                text = task.lastResultPreview ?: task.prompt,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(onClick = {
                                            editingTask = task
                                            showTaskDialog = true
                                        }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit task")
                                        }
                                        IconButton(onClick = { onDeleteTask(task) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = smile.coralIcon)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (notes.isEmpty()) {
                            item {
                                WorkspaceEmptyState("No saved notes yet. Ask Smile Claw to save a note or tap + New Note.")
                            }
                        } else {
                            items(notes, key = { it.id }) { note ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = smile.mutedPill.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, smile.divider),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                text = note.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = note.content,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(onClick = {
                                            editingNote = note
                                            showNoteDialog = true
                                        }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit note")
                                        }
                                        IconButton(onClick = { onDeleteNote(note.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = smile.coralIcon)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (memories.isEmpty()) {
                            item {
                                WorkspaceEmptyState("Persistent AI memory is empty. Saved facts are injected automatically into future chats.")
                            }
                        } else {
                            items(memories, key = { it.id }) { memory ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = smile.mutedPill.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, smile.divider),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = memory.fact,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(onClick = {
                                            editingMemory = memory
                                            showMemoryDialog = true
                                        }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit memory")
                                        }
                                        IconButton(onClick = { onDeleteMemory(memory.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = smile.coralIcon)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        EditTaskDialog(
            initial = editingTask,
            onSave = { title, prompt, timeMs ->
                onSaveTask(editingTask?.id ?: 0L, title, prompt, timeMs)
                showTaskDialog = false
            },
            onDismiss = { showTaskDialog = false },
        )
    }

    if (showNoteDialog) {
        EditNoteDialog(
            initial = editingNote,
            onSave = { title, content ->
                onSaveNote(editingNote?.id ?: 0L, title, content)
                showNoteDialog = false
            },
            onDismiss = { showNoteDialog = false },
        )
    }

    if (showMemoryDialog) {
        EditMemoryDialog(
            initial = editingMemory,
            onSave = { fact ->
                onSaveMemory(editingMemory?.id ?: 0L, fact)
                showMemoryDialog = false
            },
            onDismiss = { showMemoryDialog = false },
        )
    }
}

@Composable
private fun WorkspaceEmptyState(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 28.dp, horizontal = 8.dp),
    )
}

@Composable
private fun EditTaskDialog(
    initial: SmileClawTaskEntity?,
    onSave: (title: String, prompt: String, scheduledAtMs: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var prompt by remember { mutableStateOf(initial?.prompt ?: "") }
    var minutesOffset by remember {
        val diffMin = initial?.let { ((it.scheduledAtMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L) } ?: 30L
        mutableStateOf(diffMin.toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Schedule Agent Task" else "Edit Scheduled Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Task prompt / alert message") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = minutesOffset,
                    onValueChange = { v -> minutesOffset = v.filter { it.isDigit() } },
                    label = { Text("Trigger in (minutes from now)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = (minutesOffset.toLongOrNull() ?: 15L).coerceAtLeast(1L)
                    onSave(title, prompt, System.currentTimeMillis() + mins * 60_000L)
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun EditNoteDialog(
    initial: SmileClawNoteEntity?,
    onSave: (title: String, content: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Note" else "Edit Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Content") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, content) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun EditMemoryDialog(
    initial: SmileClawMemoryEntity?,
    onSave: (fact: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var fact by remember { mutableStateOf(initial?.fact ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Memory Fact" else "Edit Memory Fact") },
        text = {
            OutlinedTextField(
                value = fact,
                onValueChange = { fact = it },
                label = { Text("Fact for Smile Claw to remember") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = { onSave(fact) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
