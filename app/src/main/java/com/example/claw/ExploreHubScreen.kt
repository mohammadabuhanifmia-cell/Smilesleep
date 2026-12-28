package com.example.claw

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.smartcontrols.ExploreModuleManager
import com.example.smartcontrols.ModuleInstallState
import com.example.smartcontrols.ModuleStorageEntry
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.launch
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Strict clean black & white palette across Explore Hub
    val pageBg = if (smile.isNight) Color(0xFF0D0D0D) else Color.White
    val cardBg = if (smile.isNight) Color(0xFF171717) else Color(0xFFF7F7F7)
    val surfaceElevated = if (smile.isNight) Color(0xFF1D1D1D) else Color.White
    val inkPrimary = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val inkSecondary = if (smile.isNight) Color(0xFFA3A3A3) else Color(0xFF5A5A5A)
    val dividerColor = if (smile.isNight) Color(0xFF2B2B2B) else Color(0xFFE5E5E5)
    val accentBg = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val accentFg = if (smile.isNight) Color(0xFF0F0F0F) else Color.White

    val hasSeenNotice by viewModel.hasSeenExploreHubNotice.collectAsStateWithLifecycle()
    val engineState by viewModel.engineState.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val hubState by ExploreModuleManager.hubState.collectAsStateWithLifecycle()

    LaunchedEffect(context) {
        ExploreModuleManager.load(context)
    }

    var showNoticeModal by rememberSaveable(hasSeenNotice, isSignedIn) {
        mutableStateOf(isSignedIn && !hasSeenNotice && hubState is ModuleInstallState.Installed)
    }
    var showStorageDialog by remember { mutableStateOf(false) }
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

    val allTools = remember(modelStatusLabel) {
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
                badge = "Videos",
                action = ExploreHubLaunchAction.SHARE_KNOWLEDGE,
            ),
            ExploreHubTool(
                id = "smart_controls",
                title = "Smart Controls",
                subtitle = "System & Quick Gestures",
                keywords = listOf(
                    "smart", "controls", "system", "settings", "custom", "double tap", "lock",
                    "screen off", "turn off", "display", "battery", "dnd", "utility", "vault",
                ),
                iconUrl = SMART_CONTROLS_ICON_URL,
                fallbackIcon = Icons.Rounded.Tune,
                badge = "Utilities",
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

    val isHubInstalled = hubState is ModuleInstallState.Installed

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("explore_hub_screen"),
        color = pageBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top Bar (strict monochrome B&W)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("explore_hub_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back from Explore Hub",
                        tint = inkPrimary,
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
                        color = inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Standalone Smart Utilities",
                        style = MaterialTheme.typography.bodySmall,
                        color = inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (isSignedIn && isHubInstalled) {
                    IconButton(
                        onClick = { showStorageDialog = true },
                        modifier = Modifier.testTag("explore_hub_storage_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storage,
                            contentDescription = "Manage Explore Hub storage",
                            tint = inkPrimary,
                        )
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                val res = SmileClawShortcutHelper.pinAppPageShortcut(
                                    context = context,
                                    shortcutId = "shortcut_explore_hub",
                                    shortLabel = "Explore Hub",
                                    longLabel = "Smilesleep Explore Hub",
                                    pageKey = "explore_hub",
                                    iconUrl = EXPLORE_HUB_DRAWER_ICON_URL,
                                )
                                val msg = when (res) {
                                    PinShortcutResult.Requested -> "Shortcut request sent to Home Screen."
                                    PinShortcutResult.NotSupportedByLauncher -> "Home Screen shortcuts aren't supported on this launcher."
                                    is PinShortcutResult.Failed -> res.message
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("explore_hub_add_shortcut_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddToHomeScreen,
                            contentDescription = "Add Explore Hub to Home Screen",
                            tint = inkPrimary,
                        )
                    }
                }

                IconButton(
                    onClick = { showNoticeModal = true },
                    modifier = Modifier.testTag("explore_hub_info_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "About Explore Hub utilities",
                        tint = inkPrimary,
                    )
                }
            }

            HorizontalDivider(color = dividerColor, thickness = 0.8.dp)

            when {
                !isSignedIn -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, dividerColor),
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
                                    shape = RoundedCornerShape(18.dp),
                                    color = accentBg,
                                    modifier = Modifier.size(60.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Sign in required",
                                            tint = accentFg,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "Sign In to Open Explore Hub",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = inkPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Explore Hub utilities — including Smile Offline Assistant, WisdomHub, and Smart Controls — require a Google account to keep your preferences synced.",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                    color = inkSecondary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = onSignInClick,
                                    enabled = !isSigningIn,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentBg,
                                        contentColor = accentFg,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("explore_hub_signin_button"),
                                ) {
                                    if (isSigningIn) {
                                        CircularProgressIndicator(
                                            color = accentFg,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Signing in...", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    } else {
                                        Text("Continue with Google", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    }
                                }
                                TextButton(onClick = onBack) {
                                    Text("Go Back", color = inkSecondary, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                !isHubInstalled -> {
                    // Single bottom-anchored Explore Hub install window (button text is strictly "Install")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = cardBg,
                                border = BorderStroke(1.dp, dividerColor),
                                modifier = Modifier.size(84.dp),
                            ) {
                                ExploreToolRemoteIcon(
                                    url = EXPLORE_HUB_DRAWER_ICON_URL,
                                    fallbackIcon = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Explore Hub pack icon",
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "Explore Hub",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = inkPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Apps, plugins, offline AI assistant, WisdomHub, and Smart Controls — downloaded once into a single pack.",
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                color = inkSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 360.dp),
                            )
                            Spacer(Modifier.height(22.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 380.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    "Smile Offline Assistant (Local & Online AI)",
                                    "WisdomHub curated videos & shorts",
                                    "Double-Tap Screen Off & Knock Turn On",
                                    "Focus Mode, App Lock & Smart Files Hider",
                                ).forEach { line ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(cardBg)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(inkPrimary),
                                        )
                                        Text(
                                            text = line,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = true,
                            enter = slideInVertically { it / 2 } + fadeIn(),
                            modifier = Modifier.align(Alignment.BottomCenter),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                                color = surfaceElevated,
                                border = BorderStroke(1.dp, dividerColor),
                                shadowElevation = if (smile.isNight) 0.dp else 10.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("explore_hub_install_sheet"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = "Interested in Explore Hub?",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = inkPrimary,
                                    )
                                    Text(
                                        text = "Download the Explore Hub pack once to unlock every tool and Smart Control inside — no separate installs needed.",
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                        color = inkSecondary,
                                    )

                                    when (val state = hubState) {
                                        is ModuleInstallState.Installing -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                LinearProgressIndicator(
                                                    progress = { (state.percent / 100f).coerceIn(0f, 1f) },
                                                    color = accentBg,
                                                    trackColor = dividerColor,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(50)),
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = state.statusLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = inkSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = "${state.percent}%",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = inkPrimary,
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = { ExploreModuleManager.cancelExploreHubInstall() },
                                                    shape = RoundedCornerShape(50),
                                                    border = BorderStroke(1.dp, dividerColor),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("explore_hub_cancel_install_button"),
                                                ) {
                                                    Text("Cancel", color = inkPrimary, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                                }
                                            }
                                        }
                                        else -> {
                                            Button(
                                                onClick = { ExploreModuleManager.installExploreHub(context) },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = accentBg,
                                                    contentColor = accentFg,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 50.dp)
                                                    .testTag("explore_hub_install_button"),
                                            ) {
                                                Text(
                                                    text = "Install",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 15.5.sp,
                                                    ),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // All Explore Hub pages unlocked — clean strict B&W grid, zero per-page install prompts
                    ExploreHubSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        bg = cardBg,
                        border = dividerColor,
                        inkPrimary = inkPrimary,
                        inkSecondary = inkSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        val columns = if (maxWidth >= 840.dp) 3 else 2
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (filteredTools.isEmpty()) {
                                item(span = { GridItemSpan(columns) }) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = cardBg,
                                        border = BorderStroke(1.dp, dividerColor),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Search,
                                                contentDescription = null,
                                                tint = inkSecondary,
                                                modifier = Modifier.size(30.dp),
                                            )
                                            Text(
                                                text = "No matching tools",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = inkPrimary,
                                            )
                                            Text(
                                                text = "Try \"Assistant\", \"WisdomHub\", or \"Smart Controls\"",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = inkSecondary,
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(filteredTools, key = { it.id }) { tool ->
                                    ExploreHubToolCard(
                                        tool = tool,
                                        cardBg = cardBg,
                                        border = dividerColor,
                                        inkPrimary = inkPrimary,
                                        inkSecondary = inkSecondary,
                                        accentBg = accentBg,
                                        accentFg = accentFg,
                                        onClick = { onOpenSmileClaw(tool.action) },
                                    )
                                }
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

    if (showStorageDialog) {
        ExploreHubStorageDialog(
            onDismiss = { showStorageDialog = false },
        )
    }
}

@Composable
private fun ExploreHubSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    bg: Color,
    border: Color,
    inkPrimary: Color,
    inkSecondary: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search tools",
                tint = inkSecondary,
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
                        color = inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = inkPrimary),
                    cursorBrush = SolidColor(inkPrimary),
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
                        tint = inkSecondary,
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
    cardBg: Color,
    border: Color,
    inkPrimary: Color,
    inkSecondary: Color,
    accentBg: Color,
    accentFg: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .height(202.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("explore_hub_tool_${tool.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accentBg.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier.size(54.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (tool.id == "share_knowledge") {
                            AnimatedCosmeticImage(
                                source = tool.iconUrl,
                                contentDescription = "${tool.title} icon",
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
                        color = accentBg.copy(alpha = 0.1f),
                    ) {
                        Text(
                            text = tool.badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                            ),
                            color = inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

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
                    color = inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = tool.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                    color = inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Open",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
                Surface(
                    shape = CircleShape,
                    color = accentBg,
                    modifier = Modifier.size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = accentFg,
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer { rotationZ = 180f },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreHubStorageDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val dialogBg = if (smile.isNight) Color(0xFF141414) else Color.White
    val rowBg = if (smile.isNight) Color(0xFF1F1F1F) else Color(0xFFF5F5F5)
    val inkPrimary = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val inkSecondary = if (smile.isNight) Color(0xFFA3A3A3) else Color(0xFF606060)
    val dividerColor = if (smile.isNight) Color(0xFF2D2D2D) else Color(0xFFE5E5E5)
    val accentBg = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val accentFg = if (smile.isNight) Color(0xFF0F0F0F) else Color.White

    var refreshTick by remember { mutableIntStateOf(0) }
    val entries: List<ModuleStorageEntry> = remember(refreshTick) {
        ExploreModuleManager.getModuleStorageEntries(context)
    }
    val totalBytes = remember(entries) { entries.sumOf { it.cachedBytes } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = dialogBg,
            border = BorderStroke(1.dp, dividerColor),
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("explore_hub_storage_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Explore Hub Storage",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = inkPrimary,
                        )
                        Text(
                            text = "Total cached: ${ExploreModuleManager.formatBytes(totalBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = inkSecondary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close storage manager", tint = inkPrimary)
                    }
                }

                HorizontalDivider(color = dividerColor)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(entries, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(rowBg)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${entry.category} • ${ExploreModuleManager.formatBytes(entry.cachedBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (entry.cachedBytes > 0L) {
                                IconButton(
                                    onClick = {
                                        ExploreModuleManager.clearModuleCache(context, entry.id)
                                        refreshTick++
                                    },
                                    modifier = Modifier.testTag("clear_cache_${entry.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Clear cache for ${entry.title}",
                                        tint = inkPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            ExploreModuleManager.clearAllCache(context)
                            refreshTick++
                            Toast.makeText(context, "Cleared Explore Hub cached media.", Toast.LENGTH_SHORT).show()
                        },
                        enabled = totalBytes > 0L,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, dividerColor),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("explore_hub_clear_all_cache"),
                    ) {
                        Text("Clear All", color = inkPrimary, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = accentBg, contentColor = accentFg),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
                    color = if (smile.isNight) Color(0xFF222222) else Color(0xFFEDEDED),
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { retryKey++ },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = fallbackIcon,
                            contentDescription = contentDescription,
                            tint = if (smile.isNight) Color.White else Color(0xFF0F0F0F),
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
    val context = LocalContext.current
    var coverRetryKey by remember { mutableIntStateOf(0) }
    val dialogBg = if (smile.isNight) Color(0xFF141414) else Color.White
    val subtleBg = if (smile.isNight) Color(0xFF202020) else Color(0xFFF3F3F3)
    val inkPrimary = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val inkSecondary = if (smile.isNight) Color(0xFFB3B3B3) else Color(0xFF4F4F4F)
    val dividerColor = if (smile.isNight) Color(0xFF2B2B2B) else Color(0xFFE5E5E5)
    val accentBg = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val accentFg = if (smile.isNight) Color(0xFF0F0F0F) else Color.White

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = dialogBg,
            border = BorderStroke(1.dp, dividerColor),
            shadowElevation = 12.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("explore_hub_welcome_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)),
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
                                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                                )
                            },
                            error = {
                                Surface(color = subtleBg, modifier = Modifier.fillMaxSize()) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BrokenImage,
                                            contentDescription = "Cover image unavailable",
                                            tint = inkPrimary,
                                            modifier = Modifier.size(34.dp),
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Explore Hub Utilities",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = inkPrimary,
                                        )
                                        TextButton(onClick = { coverRetryKey++ }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Retry Image", color = inkPrimary)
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
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = inkPrimary,
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = subtleBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "The tools inside Explore Hub are independent smart utilities completely unrelated to sleep tracking, designed for everyday tasks and offline AI workflows.",
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                            color = inkSecondary,
                            modifier = Modifier.padding(14.dp),
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentBg,
                            contentColor = accentFg,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("explore_hub_notice_continue_button"),
                    ) {
                        Text(
                            text = "Understood / Continue",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
