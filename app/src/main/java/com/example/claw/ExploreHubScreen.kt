package com.example.claw

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.text.style.TextAlign
import com.example.smartcontrols.ExploreModuleInstallDialog
import com.example.smartcontrols.ExploreModuleManager
import com.example.smartcontrols.ModuleInstallState
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.theme.SmileTheme
import java.util.Locale

enum class ExploreHubLaunchAction {
    SMILE_CLAW_CHAT,
    SMILE_CLAW_SCHEDULE_NOTES,
    SMILE_CLAW_MODELS,
    SMILE_CLAW_MEMORY,
    SHARE_KNOWLEDGE,
    SMART_CONTROLS,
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
    isSignedIn: Boolean = false,
    isSigningIn: Boolean = false,
    onSignInClick: () -> Unit = {},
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

    val context = LocalContext.current
    val moduleStates by ExploreModuleManager.states.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(context) {
        ExploreModuleManager.load(context)
    }
    var pendingModuleTool by remember { mutableStateOf<ExploreHubTool?>(null) }

    var showNoticeModal by rememberSaveable(hasSeenNotice, isSignedIn) {
        mutableStateOf(isSignedIn && !hasSeenNotice)
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val modelStatusLabel = remember(engineState, downloadState) {
        when (val dl = downloadState) {
            is ModelDownloadState.Downloading -> "Downloading ${dl.percent}%"
            is ModelDownloadState.Paused -> "Paused ${dl.percent}%"
            else -> when (engineState) {
                is EngineState.Ready -> "Ready"
                is EngineState.Loading -> "Loading..."
                else -> "Offline AI"
            }
        }
    }

    val allTools = remember(isPinned, modelStatusLabel) {
        listOf(
            ExploreHubTool(
                id = "smile_claw",
                title = "Smile Offline Assistant",
                subtitle = "Offline & Online AI Chat",
                keywords = listOf(
                    "smile offline assistant", "smile", "offline", "assistant", "ai", "llm", "lfm3",
                    "lfm2.5", "gguf", "reasoning", "think", "chat", "openrouter",
                ),
                iconUrl = SMILE_CLAW_ICON_URL,
                fallbackIcon = Icons.Rounded.AutoAwesome,
                badge = modelStatusLabel,
                action = ExploreHubLaunchAction.SMILE_CLAW_CHAT,
            ),
            ExploreHubTool(
                id = "share_knowledge",
                title = "WisdomHub",
                subtitle = "Curated Videos & Shorts",
                keywords = listOf(
                    "wisdomhub", "wisdom", "hub", "share", "knowledge", "videos", "shorts", "youtube",
                    "learn", "education", "tips", "ideas", "useful", "tutorial", "community",
                ),
                iconUrl = WISDOM_HUB_IDEA_GIF_URL,
                fallbackIcon = Icons.Rounded.PlayCircleOutline,
                badge = "Videos & Shorts",
                action = ExploreHubLaunchAction.SHARE_KNOWLEDGE,
            ),
            ExploreHubTool(
                id = "smart_controls",
                title = "Smart Controls",
                subtitle = "System & Quick Gestures",
                keywords = listOf(
                    "smart", "controls", "system", "settings", "custom", "double tap", "lock",
                    "screen off", "turn off", "display", "battery", "dnd", "accessibility", "utility",
                ),
                iconUrl = SMART_CONTROLS_ICON_URL,
                fallbackIcon = Icons.Rounded.Tune,
                badge = "System Tools",
                action = ExploreHubLaunchAction.SMART_CONTROLS,
            ),
        )
    }

    val filteredTools = remember(allTools, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) {
            allTools
        } else {
            allTools.filter { tool ->
                tool.title.lowercase(Locale.US).contains(q) ||
                    tool.subtitle.lowercase(Locale.US).contains(q) ||
                    tool.keywords.any { it.lowercase(Locale.US).contains(q) }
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

            if (!isSignedIn) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        shadowElevation = if (smile.isNight) 0.dp else 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .testTag("explore_hub_signin_gate"),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = smile.blueSoft,
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Sign in required",
                                        tint = primary,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Sign In to Open Explore Hub",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Explore Hub utilities — including Smile Offline Assistant, WisdomHub, and Smart Controls — require a Google account to protect your recommendations and keep your profile synced.",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onSignInClick,
                                enabled = !isSigningIn,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("explore_hub_signin_button"),
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Signing in...", fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Continue with Google", fontWeight = FontWeight.Bold)
                                }
                            }
                            TextButton(onClick = onBack) {
                                Text("Go Back")
                            }
                        }
                    }
                }
            } else {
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
                        top = 12.dp,
                        bottom = 28.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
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
                                        text = "Try searching \"Assistant\", \"WisdomHub\", or \"Videos\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredTools, key = { it.id }) { tool ->
                            val modState = moduleStates[tool.id] ?: ModuleInstallState.NotInstalled
                            ExploreHubToolCard(
                                tool = tool,
                                moduleState = modState,
                                isPinned = false,
                                onManageClick = { pendingModuleTool = tool },
                                onClick = {
                                    if (modState is ModuleInstallState.Installed) {
                                        onOpenSmileClaw(tool.action)
                                    } else {
                                        pendingModuleTool = tool
                                    }
                                },
                            )
                        }
                    }
                }
            }
            }
        }
    }

    if (isSignedIn && showNoticeModal) {
        ExploreHubWelcomeDialog(
            onDismiss = {
                viewModel.markExploreHubNoticeSeen()
                showNoticeModal = false
            },
        )
    }

    pendingModuleTool?.let { tool ->
        val spec = ExploreModuleManager.specFor(tool.id)
        if (spec != null) {
            ExploreModuleInstallDialog(
                spec = spec,
                icon = tool.fallbackIcon,
                state = moduleStates[tool.id] ?: ModuleInstallState.NotInstalled,
                onDismiss = { pendingModuleTool = null },
                onOpen = { onOpenSmileClaw(tool.action) },
            )
        }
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
                        text = "Search smart utilities...",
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
private fun ExploreHubToolCard(
    tool: ExploreHubTool,
    moduleState: ModuleInstallState,
    isPinned: Boolean,
    onManageClick: () -> Unit,
    onClick: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val accentColor = remember(tool.id, primary) {
        when (tool.id) {
            "share_knowledge" -> Color(0xFF0EA5E9)
            "smart_controls" -> if (smile.isNight) Color.White else Color(0xFF1F1F1F)
            else -> primary
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = smile.cardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = accentColor.copy(alpha = if (smile.isNight) 0.36f else 0.24f),
        ),
        shadowElevation = if (smile.isNight) 0.dp else 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(206.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("explore_hub_tool_${tool.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Icon + Status Pill Row (uniform size & alignment on every card!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f)),
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (tool.id == "share_knowledge") {
                            AnimatedCosmeticImage(
                                source = tool.iconUrl,
                                contentDescription = "${tool.title} animated idea icon",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        } else {
                            ExploreToolRemoteIcon(
                                url = tool.iconUrl.orEmpty(),
                                fallbackIcon = tool.fallbackIcon,
                                contentDescription = "${tool.title} icon",
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                if (!tool.badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = tool.badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                            ),
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Middle Title & Subtitle
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = tool.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Bottom Uniform Action Strip (Install / Installing % / Open + Uninstall chip)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val actionLabel = when (moduleState) {
                    is ModuleInstallState.Installed -> "Open"
                    is ModuleInstallState.Installing -> "${moduleState.percent}%"
                    ModuleInstallState.NotInstalled -> "Install"
                }
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (moduleState is ModuleInstallState.Installed) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accentColor.copy(alpha = 0.08f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onManageClick),
                        ) {
                            Text(
                                text = "Manage",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(26.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (moduleState is ModuleInstallState.Installing) {
                                CircularProgressIndicator(
                                    color = accentColor,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .then(Modifier.graphicsLayer { rotationZ = 180f }),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExploreToolRemoteIcon(
    url: String,
    fallbackIcon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    var retryKey by remember { mutableIntStateOf(0) }

    key(url, retryKey) {
        val request = remember(url, retryKey, context) {
            ImageRequest.Builder(context)
                .data(url)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .allowHardware(false)
                .crossfade(180)
                .build()
        }
        SubcomposeAsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape),
            loading = {
                ShimmerSkeletonBox(
                    modifier = Modifier.fillMaxSize(),
                    shape = shape,
                )
            },
            error = {
                Surface(
                    shape = shape,
                    color = smile.blueSoft,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { retryKey++ },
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
}

@Composable
fun ExploreHubWelcomeDialog(
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val context = LocalContext.current
    var coverRetryKey by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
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
                // Header cover image with shimmer loader and retryable error fallback
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
                ) {
                    key(coverRetryKey) {
                        val request = remember(coverRetryKey, context) {
                            ImageRequest.Builder(context)
                                .data(EXPLORE_HUB_COVER_IMAGE_URL)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .allowHardware(false)
                                .crossfade(220)
                                .build()
                        }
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
                                            modifier = Modifier.size(34.dp),
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Explore Hub Utilities",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = primary,
                                        )
                                        TextButton(onClick = { coverRetryKey++ }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Retry Image")
                                        }
                                    }
                                }
                            },
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Welcome to Explore Hub",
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
                            text = "The tools inside Explore Hub are independent smart utilities completely unrelated to sleep tracking, designed to perform different everyday tasks and offline AI workflows.",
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
                            text = "Understood / Continue",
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
