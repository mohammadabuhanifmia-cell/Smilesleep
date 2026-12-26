package com.example.claw

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.theme.SmileTheme
import java.util.Locale

enum class ExploreHubLaunchAction {
    SMILE_CLAW_CHAT,
    SMILE_CLAW_SCHEDULE_NOTES,
    SMILE_CLAW_MODELS,
    SMILE_CLAW_MEMORY,
}

private data class ExploreHubTool(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String>,
    val iconUrl: String? = null,
    val fallbackIcon: ImageVector = Icons.Rounded.AutoAwesome,
    val badge: String? = null,
    val action: ExploreHubLaunchAction,
)

@Composable
fun ExploreHubScreen(
    viewModel: SmileClawViewModel,
    onBack: () -> Unit,
    onOpenSmileClaw: (ExploreHubLaunchAction) -> Unit,
) {
    BackHandler(onBack = onBack)

    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val hasSeenNotice by viewModel.hasSeenExploreHubNotice.collectAsStateWithLifecycle()
    val isPinned by viewModel.isSmileClawPinned.collectAsStateWithLifecycle()
    val engineState by viewModel.engineState.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()

    var showNoticeModal by rememberSaveable(hasSeenNotice) { mutableStateOf(!hasSeenNotice) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val modelStatusLabel = remember(engineState, downloadState) {
        when (val dl = downloadState) {
            is ModelDownloadState.Downloading -> "Downloading ${dl.percent}%"
            is ModelDownloadState.Paused -> "Paused ${dl.percent}%"
            else -> when (engineState) {
                is EngineState.Ready -> "Model Loaded"
                is EngineState.Loading -> "Loading..."
                else -> "Offline Ready"
            }
        }
    }

    val allTools = remember(isPinned, modelStatusLabel) {
        listOf(
            ExploreHubTool(
                id = "smile_claw",
                title = "Smile Claw",
                subtitle = "Offline Reasoning & Agent AI",
                keywords = listOf(
                    "smile claw", "claw", "openclaw", "ai", "offline", "llm", "lfm3",
                    "gguf", "reasoning", "think", "chat", "agent", "arabic", "ذكاء", "مساعد",
                ),
                iconUrl = SMILE_CLAW_ICON_URL,
                fallbackIcon = Icons.Rounded.Psychology,
                badge = if (isPinned) "Pinned" else modelStatusLabel,
                action = ExploreHubLaunchAction.SMILE_CLAW_CHAT,
            ),
            ExploreHubTool(
                id = "claw_schedule_notes",
                title = "Tasks & Notes",
                subtitle = "Scheduled Agent Tasks & Notes",
                keywords = listOf(
                    "tasks", "schedule", "notes", "reminder", "workmanager", "calendar",
                    "agent", "smile claw", "مهام", "ملاحظات", "تذكير",
                ),
                fallbackIcon = Icons.Rounded.EventNote,
                badge = "Agent",
                action = ExploreHubLaunchAction.SMILE_CLAW_SCHEDULE_NOTES,
            ),
            ExploreHubTool(
                id = "claw_models",
                title = "Offline AI Models",
                subtitle = "LFM3-1.7B GGUF & Local Import",
                keywords = listOf(
                    "models", "gguf", "lfm3", "liquidai", "download", "import", "offline",
                    "q4_k_m", "نماذج", "تحميل",
                ),
                fallbackIcon = Icons.Rounded.Memory,
                badge = "GGUF",
                action = ExploreHubLaunchAction.SMILE_CLAW_MODELS,
            ),
            ExploreHubTool(
                id = "claw_memory",
                title = "Persistent Memory",
                subtitle = "Manage AI Facts & Context",
                keywords = listOf(
                    "memory", "facts", "context", "personalize", "recall", "ذاكرة", "حقائق",
                ),
                fallbackIcon = Icons.Rounded.BookmarkAdded,
                badge = "Vault",
                action = ExploreHubLaunchAction.SMILE_CLAW_MEMORY,
            ),
        )
    }

    val filteredTools = remember(allTools, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) {
            allTools
        } else {
            allTools.filter { tool ->
                tool.title.lowercase(Locale.getDefault()).contains(q) ||
                    tool.subtitle.lowercase(Locale.getDefault()).contains(q) ||
                    tool.keywords.any { it.lowercase(Locale.getDefault()).contains(q) }
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("explore_hub_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("explore_hub_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back from Explore Hub",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                ) {
                    Text(
                        text = "Explore Hub",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Standalone Smart Utilities",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = { showNoticeModal = true },
                    modifier = Modifier.testTag("explore_hub_info_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "About Explore Hub utilities",
                        tint = primary,
                    )
                }
            }

            // Smart Search Bar
            ExploreHubSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )

            // Responsive Adaptive Tool Grid
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val columns = when {
                    maxWidth >= 840.dp -> 3
                    else -> 2
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 10.dp,
                        bottom = 28.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // Featured banner card on top when not actively searching
                    if (searchQuery.isBlank()) {
                        item(span = { GridItemSpan(columns) }) {
                            ExploreHubHeroBanner(
                                onOpenSmileClaw = { onOpenSmileClaw(ExploreHubLaunchAction.SMILE_CLAW_CHAT) },
                                isPinned = isPinned,
                                statusLabel = modelStatusLabel,
                            )
                        }
                    }

                    if (filteredTools.isEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = smile.cardSurface,
                                border = BorderStroke(1.dp, smile.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Text(
                                        text = "No matching tools",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Try searching \"Smile Claw\", \"Offline\", or \"Tasks\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredTools, key = { it.id }) { tool ->
                            ExploreHubToolCard(
                                tool = tool,
                                isHighlighted = tool.id == "smile_claw",
                                onClick = { onOpenSmileClaw(tool.action) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNoticeModal) {
        ExploreHubWelcomeDialog(
            onDismiss = {
                viewModel.markExploreHubNoticeSeen()
                showNoticeModal = false
            },
        )
    }
}

@Composable
private fun ExploreHubSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        shadowElevation = if (smile.isNight) 0.dp else 1.dp,
        modifier = modifier.height(50.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search tools",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search tools, AI agents, or keywords...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_hub_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("explore_hub_search_clear"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreHubHeroBanner(
    onOpenSmileClaw: () -> Unit,
    isPinned: Boolean,
    statusLabel: String,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.25f)),
        shadowElevation = if (smile.isNight) 0.dp else 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpenSmileClaw)
            .testTag("explore_hub_featured_smile_claw"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            smile.blueSoft,
                            smile.cardSurface,
                        ),
                    ),
                )
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ExploreToolRemoteIcon(
                    url = SMILE_CLAW_ICON_URL,
                    fallbackIcon = Icons.Rounded.Psychology,
                    contentDescription = "Smile Claw icon",
                    modifier = Modifier.size(60.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Smile Claw",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isPinned) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = primary.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = "Pinned",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                        ),
                                        color = primary,
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "Offline Reasoning & Agent AI • $statusLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreHubToolCard(
    tool: ExploreHubTool,
    isHighlighted: Boolean,
    onClick: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = smile.cardSurface,
        border = BorderStroke(
            width = if (isHighlighted) 1.3.dp else 1.dp,
            color = if (isHighlighted) primary.copy(alpha = 0.32f) else smile.divider,
        ),
        shadowElevation = if (smile.isNight) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("explore_hub_tool_${tool.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                if (!tool.iconUrl.isNullOrBlank()) {
                    ExploreToolRemoteIcon(
                        url = tool.iconUrl,
                        fallbackIcon = tool.fallbackIcon,
                        contentDescription = "${tool.title} icon",
                        modifier = Modifier.size(48.dp),
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.blueSoft,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = tool.fallbackIcon,
                                contentDescription = "${tool.title} icon",
                                tint = primary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                if (!tool.badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = smile.mutedPill,
                    ) {
                        Text(
                            text = tool.badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = tool.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ExploreToolRemoteIcon(
    url: String,
    fallbackIcon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val request = remember(url, context) {
        ImageRequest.Builder(context)
            .data(url)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(180)
            .build()
    }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(15.dp)),
        loading = {
            ShimmerSkeletonBox(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(15.dp),
            )
        },
        error = {
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = smile.blueSoft,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = contentDescription,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        },
    )
}

@Composable
fun ExploreHubWelcomeDialog(
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val context = LocalContext.current
    val defaultArabic = remember {
        Locale.getDefault().language.equals("ar", ignoreCase = true)
    }
    var isArabic by rememberSaveable { mutableStateOf(defaultArabic) }
    val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    val request = remember(context) {
        ImageRequest.Builder(context)
            .data(EXPLORE_HUB_COVER_IMAGE_URL)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(220)
            .build()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("explore_hub_welcome_dialog"),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Header cover image with shimmer loader and fallback error widget
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
                    ) {
                        SubcomposeAsyncImage(
                            model = request,
                            contentDescription = "Explore Hub utilities cover image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            loading = {
                                ShimmerSkeletonBox(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                                )
                            },
                            error = {
                                Surface(
                                    color = smile.blueSoft,
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BrokenImage,
                                            contentDescription = "Cover image unavailable",
                                            tint = primary,
                                            modifier = Modifier.size(36.dp),
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (isArabic) "مركز الأدوات الذكية" else "Explore Hub Utilities",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = primary,
                                        )
                                    }
                                }
                            },
                        )

                        // Language Switcher Pill overlay (English / العربية)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.58f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                LanguagePillChoice(
                                    label = "EN",
                                    selected = !isArabic,
                                    onClick = { isArabic = false },
                                    modifier = Modifier.testTag("explore_notice_lang_en"),
                                )
                                LanguagePillChoice(
                                    label = "عربي",
                                    selected = isArabic,
                                    onClick = { isArabic = true },
                                    modifier = Modifier.testTag("explore_notice_lang_ar"),
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = if (isArabic) {
                                "مرحباً بك في مركز الاستكشاف (Explore Hub)"
                            } else {
                                "Welcome to Explore Hub"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = smile.blueSoft,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (isArabic) {
                                    "الأدوات الموجودة داخل مركز الاستكشاف هي أدوات ذكية مستقلة تماماً وغير مرتبطة بتتبع النوم، وقد صُممت لتنفيذ مهام ذكية متنوعة وتجارب ذكاء اصطناعي تعمل بدون إنترنت."
                                } else {
                                    "Tools inside Explore Hub are completely standalone utilities unrelated to sleep tracking, crafted to perform diverse smart tasks and offline AI workflows."
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineHeight = 22.sp,
                                ),
                                color = smile.infoText,
                                modifier = Modifier.padding(14.dp),
                            )
                        }

                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("explore_hub_notice_continue_button"),
                        ) {
                            Text(
                                text = if (isArabic) "فهمت / متابعة" else "Understood / Continue",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguagePillChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) Color.White else Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) Color(0xFF141414) else Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
