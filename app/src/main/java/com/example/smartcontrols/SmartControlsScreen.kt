package com.example.smartcontrols

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.claw.ExploreToolRemoteIcon
import com.example.claw.SMART_CONTROLS_ICON_URL
import com.example.data.ai.GroqAiAgentService
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SmartControlsScreen(
    isSignedIn: Boolean,
    onSignInClick: () -> Unit,
    onSubmitUtilityRecommendation: (
        title: String,
        description: String,
        imageUrl: String?,
        imageBase64: String?,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val smile = SmileTheme.colors

    // Official clean all-white YouTube-inspired aesthetic in light mode; adaptive dark surface in night mode.
    val pageBg = if (smile.isNight) MaterialTheme.colorScheme.background else Color.White
    val inkPrimary = if (smile.isNight) MaterialTheme.colorScheme.onBackground else Color(0xFF0F0F0F)
    val inkSecondary = if (smile.isNight) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF606060)
    val subtleBg = if (smile.isNight) smile.cardSurface else Color(0xFFF2F2F2)
    val dividerColor = if (smile.isNight) smile.divider else Color(0xFFEAEAEA)
    val accentDark = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val accentOnDark = if (smile.isNight) Color(0xFF0F0F0F) else Color.White

    val aiService = remember { GroqAiAgentService() }
    val doubleTapConfig by SmartScreenOffPrefs.config.collectAsStateWithLifecycle()
    val focusConfig by FocusModePrefs.config.collectAsStateWithLifecycle()
    val appLockConfig by AppLockPrefs.config.collectAsStateWithLifecycle()
    val vaultConfig by SmartVaultPrefs.config.collectAsStateWithLifecycle()
    val moduleStates by ExploreModuleManager.states.collectAsStateWithLifecycle()
    val serviceRunning by SmartControlsService.serviceRunning.collectAsStateWithLifecycle()
    var hasUsageAccess by remember { mutableStateOf(SmartControlsPermissions.hasUsageStatsAccess(context)) }
    var hasOverlayAccess by remember { mutableStateOf(SmartControlsPermissions.hasOverlayPermission(context)) }
    var hasDeviceAdmin by remember { mutableStateOf(SmartControlsPermissions.isDeviceAdminActive(context)) }

    DisposableEffect(context, lifecycleOwner) {
        SmartScreenOffPrefs.load(context)
        FocusModePrefs.load(context)
        AppLockPrefs.load(context)
        SmartVaultPrefs.load(context)
        ExploreModuleManager.load(context)
        SmartControlsService.syncFromPrefs(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = SmartControlsPermissions.hasUsageStatsAccess(context)
                hasOverlayAccess = SmartControlsPermissions.hasOverlayPermission(context)
                hasDeviceAdmin = SmartControlsPermissions.isDeviceAdminActive(context)
                FocusModePrefs.load(context)
                AppLockPrefs.load(context)
                SmartVaultPrefs.load(context)
                SmartControlsService.syncFromPrefs(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var aiModeExpanded by rememberSaveable { mutableStateOf(false) }
    var aiLoading by remember { mutableStateOf(false) }
    var aiExplanation by remember { mutableStateOf<String?>(null) }
    var aiMatchedControlId by remember { mutableStateOf<String?>(null) }
    var aiError by remember { mutableStateOf<String?>(null) }

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showRecommendSheet by remember { mutableStateOf(false) }
    var showDoubleTapSheet by remember { mutableStateOf(false) }
    var showFocusModeSheet by remember { mutableStateOf(false) }
    var showAppLockSheet by remember { mutableStateOf(false) }
    var showFilesHiderSheet by remember { mutableStateOf(false) }
    var pendingModuleItem by remember { mutableStateOf<SmartControlItem?>(null) }

    val catalog = SMART_CONTROLS_CATALOG
    val filteredControls = remember(catalog, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) {
            catalog
        } else {
            catalog.filter { item ->
                item.title.lowercase(Locale.US).contains(q) ||
                    item.subtitle.lowercase(Locale.US).contains(q) ||
                    item.category.lowercase(Locale.US).contains(q) ||
                    item.keywords.any { it.contains(q) }
            }
        }
    }

    fun openInstalledControl(item: SmartControlItem) {
        when (item.id) {
            "double_tap_screen_off" -> showDoubleTapSheet = true
            "focus_mode" -> showFocusModeSheet = true
            "app_lock" -> showAppLockSheet = true
            "smart_files_hider" -> showFilesHiderSheet = true
            else -> if (item.settingsIntentAction != null) {
                runCatching {
                    context.startActivity(buildSafeSettingsIntent(item.settingsIntentAction))
                }.onFailure {
                    Toast.makeText(context, "Could not open ${item.title} on this device.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchControl(item: SmartControlItem) {
        val modState = moduleStates[item.id] ?: ModuleInstallState.NotInstalled
        if (ExploreModuleManager.specFor(item.id) != null && modState !is ModuleInstallState.Installed) {
            pendingModuleItem = item
        } else {
            openInstalledControl(item)
        }
    }

    fun runAiSearch() {
        val q = searchQuery.trim()
        if (q.isEmpty()) return
        keyboard?.hide()
        if (!aiService.isConfigured) {
            aiExplanation = null
            aiMatchedControlId = null
            aiError = "Smilesleep AI is not configured (missing GROQ_API_KEY). Keyword matches are still shown below."
            return
        }
        aiLoading = true
        aiError = null
        aiExplanation = null
        aiMatchedControlId = null
        val catalogText = catalog.joinToString("\n") {
            "- id: ${it.id} | title: ${it.title} | desc: ${it.subtitle}"
        }
        scope.launch {
            val res = aiService.recommendSmartControl(q, catalogText)
            aiLoading = false
            res.onSuccess { (matchedId, explanation) ->
                aiMatchedControlId = matchedId.takeIf { id -> catalog.any { it.id == id } }
                aiExplanation = explanation
            }.onFailure { err ->
                aiError = err.message ?: "Could not reach Smilesleep AI right now."
            }
        }
    }

    val searchHorizontalPad by animateDpAsState(
        targetValue = if (aiModeExpanded) 10.dp else 16.dp,
        animationSpec = tween(durationMillis = 260),
        label = "smart_search_pad",
    )
    val searchHeight by animateDpAsState(
        targetValue = if (aiModeExpanded) 56.dp else 48.dp,
        animationSpec = tween(durationMillis = 260),
        label = "smart_search_height",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("smart_controls_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top bar: Back, icon, title & short info, 3-dot overflow menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("smart_controls_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back from Smart Controls",
                        tint = inkPrimary,
                    )
                }

                ExploreToolRemoteIcon(
                    url = SMART_CONTROLS_ICON_URL,
                    fallbackIcon = Icons.Rounded.Tune,
                    contentDescription = "Smart Controls icon",
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(36.dp),
                )

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Smart Controls",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        ),
                        color = inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "System customization & smart utilities",
                        style = MaterialTheme.typography.bodySmall,
                        color = inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.testTag("smart_controls_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = inkPrimary,
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        containerColor = if (smile.isNight) smile.cardSurface else Color.White,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Recommend a Utility", color = inkPrimary, fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = inkPrimary)
                            },
                            onClick = {
                                showOverflowMenu = false
                                if (isSignedIn) {
                                    showRecommendSheet = true
                                } else {
                                    Toast.makeText(context, "Sign in with Google to recommend a utility.", Toast.LENGTH_SHORT).show()
                                    onSignInClick()
                                }
                            },
                            modifier = Modifier.testTag("smart_controls_recommend_menu_item"),
                        )
                    }
                }
            }

            // Expandable Smart Search Bar with AI toggle button
            Surface(
                shape = RoundedCornerShape(50),
                color = subtleBg,
                border = BorderStroke(
                    width = if (aiModeExpanded) 1.5.dp else 1.dp,
                    color = if (aiModeExpanded) accentDark else Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = searchHorizontalPad, vertical = 8.dp)
                    .height(searchHeight),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (aiModeExpanded) Icons.Rounded.AutoAwesome else Icons.Rounded.Search,
                        contentDescription = null,
                        tint = if (aiModeExpanded) inkPrimary else inkSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = if (aiModeExpanded) "Ask AI which setting you need..." else "Search controls...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                if (it.isBlank()) {
                                    aiExplanation = null
                                    aiMatchedControlId = null
                                    aiError = null
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = inkPrimary),
                            cursorBrush = SolidColor(inkPrimary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (aiModeExpanded) runAiSearch() else keyboard?.hide()
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("smart_controls_search_input"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                searchQuery = ""
                                aiExplanation = null
                                aiMatchedControlId = null
                                aiError = null
                            },
                            modifier = Modifier.testTag("smart_controls_search_clear"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = inkSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    AnimatedContent(
                        targetState = aiModeExpanded,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "smart_ai_btn",
                    ) { expanded ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (expanded) accentDark else if (smile.isNight) Color(0xFF2B2B2B) else Color.White,
                            border = if (expanded) null else BorderStroke(1.dp, dividerColor),
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    if (!expanded) {
                                        aiModeExpanded = true
                                    } else if (searchQuery.isNotBlank()) {
                                        runAiSearch()
                                    } else {
                                        aiModeExpanded = false
                                    }
                                }
                                .testTag("smart_controls_ai_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (aiLoading) {
                                    CircularProgressIndicator(
                                        color = accentOnDark,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(14.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Ask AI",
                                        tint = if (expanded) accentOnDark else inkPrimary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = if (expanded && searchQuery.isNotBlank()) "Ask" else "AI",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (expanded) accentOnDark else inkPrimary,
                                )
                            }
                        }
                    }
                }
            }

            // AI Search Result Banner
            AnimatedVisibility(
                visible = aiModeExpanded && (aiLoading || !aiExplanation.isNullOrBlank() || !aiError.isNullOrBlank()),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                val matchedItem = remember(aiMatchedControlId) {
                    catalog.firstOrNull { it.id == aiMatchedControlId }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = subtleBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("smart_controls_ai_result_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = inkPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (aiLoading) "Finding best control..." else "Smart Controls AI",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = inkPrimary,
                            )
                        }
                        if (!aiError.isNullOrBlank()) {
                            Text(
                                text = aiError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = inkSecondary,
                            )
                        } else if (!aiExplanation.isNullOrBlank()) {
                            Text(
                                text = aiExplanation.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = inkPrimary,
                            )
                            if (matchedItem != null) {
                                Button(
                                    onClick = { launchControl(matchedItem) },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentDark,
                                        contentColor = accentOnDark,
                                    ),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("smart_controls_ai_open_button"),
                                ) {
                                    Text(
                                        text = "Open ${matchedItem.title}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            // Clean official YouTube-inspired settings list
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                if (filteredControls.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = inkSecondary,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = "No matching controls",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = inkPrimary,
                            )
                            Text(
                                text = "Try asking AI or suggest a new utility from the 3-dot menu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = inkSecondary,
                            )
                        }
                    }
                } else {
                    items(filteredControls, key = { it.id }) { item ->
                        val statusBadge: Pair<String, Boolean>? = when (item.id) {
                            "double_tap_screen_off" -> when {
                                (doubleTapConfig.enabled && hasOverlayAccess && hasDeviceAdmin) ||
                                    doubleTapConfig.doubleTapTurnOnEnabled -> "Active" to true
                                doubleTapConfig.enabled -> "Setup" to false
                                else -> "Off" to false
                            }
                            "focus_mode" -> if (focusConfig.isEffectivelyActive()) {
                                if (hasUsageAccess || !focusConfig.showWarningOverlay) "Active" to true else "Setup" to false
                            } else {
                                "Off" to false
                            }
                            "app_lock" -> when {
                                appLockConfig.isReadyToLock && hasUsageAccess && hasOverlayAccess ->
                                    if (serviceRunning) "Active" to true else "Ready" to true
                                appLockConfig.isReadyToLock -> "Setup" to false
                                appLockConfig.hasSecret -> "Off" to false
                                else -> "Setup" to false
                            }
                            "smart_files_hider" -> when {
                                vaultConfig.totalCount > 0 -> "${vaultConfig.totalCount} Hidden" to true
                                vaultConfig.hasBackupFolder -> "Protected" to true
                                appLockConfig.hasSecret -> "Ready" to false
                                else -> "Setup" to false
                            }
                            else -> null
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { launchControl(item) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("smart_control_row_${item.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(subtleBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = inkPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.5.sp,
                                        ),
                                        color = inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (statusBadge != null) {
                                        val (label, active) = statusBadge
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (active) Color(0xFFE6F4EA) else subtleBg,
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                ),
                                                color = if (active) Color(0xFF0F7B3F) else inkSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    if (item.id == "app_lock" && appLockConfig.unreadIntruderCount > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFFDC2626),
                                            modifier = Modifier.testTag("smart_control_app_lock_intruder_badge"),
                                        ) {
                                            Text(
                                                text = "${appLockConfig.unreadIntruderCount.coerceAtMost(99)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 10.sp,
                                                ),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                    color = inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            val modState = moduleStates[item.id] ?: ModuleInstallState.NotInstalled
                            when (modState) {
                                is ModuleInstallState.Installing -> {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = subtleBg,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                color = inkPrimary,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "${modState.percent}%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = inkPrimary,
                                            )
                                        }
                                    }
                                }
                                ModuleInstallState.NotInstalled -> {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = accentDark,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { pendingModuleItem = item }
                                            .testTag("smart_control_install_${item.id}"),
                                    ) {
                                        Text(
                                            text = "Install",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accentOnDark,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                                is ModuleInstallState.Installed -> {
                                    IconButton(
                                        onClick = { pendingModuleItem = item },
                                        modifier = Modifier.testTag("smart_control_manage_${item.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Manage ${item.title}",
                                            tint = inkSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Open ${item.title}",
                                        tint = inkSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            color = dividerColor,
                            thickness = 0.8.dp,
                            modifier = Modifier.padding(start = 72.dp),
                        )
                    }
                }
            }
        }
    }

    if (showRecommendSheet) {
        UtilityRecommendationSheet(
            onSubmit = onSubmitUtilityRecommendation,
            onDismiss = { showRecommendSheet = false },
        )
    }

    if (showDoubleTapSheet) {
        DoubleTapScreenOffSheet(
            onDismiss = {
                showDoubleTapSheet = false
                hasOverlayAccess = SmartControlsPermissions.hasOverlayPermission(context)
                hasDeviceAdmin = SmartControlsPermissions.isDeviceAdminActive(context)
                hasUsageAccess = SmartControlsPermissions.hasUsageStatsAccess(context)
            },
        )
    }

    if (showFocusModeSheet) {
        FocusModeSheet(
            onDismiss = {
                showFocusModeSheet = false
                FocusModePrefs.load(context)
                hasUsageAccess = SmartControlsPermissions.hasUsageStatsAccess(context)
                hasOverlayAccess = SmartControlsPermissions.hasOverlayPermission(context)
            },
        )
    }

    if (showAppLockSheet) {
        AppLockSheet(
            onDismiss = {
                showAppLockSheet = false
                AppLockPrefs.load(context)
                hasUsageAccess = SmartControlsPermissions.hasUsageStatsAccess(context)
                hasOverlayAccess = SmartControlsPermissions.hasOverlayPermission(context)
            },
        )
    }

    if (showFilesHiderSheet) {
        SmartFilesHiderSheet(
            onDismiss = {
                showFilesHiderSheet = false
                SmartVaultPrefs.load(context)
                AppLockPrefs.load(context)
                hasUsageAccess = SmartControlsPermissions.hasUsageStatsAccess(context)
                hasOverlayAccess = SmartControlsPermissions.hasOverlayPermission(context)
            },
        )
    }

    pendingModuleItem?.let { item ->
        val spec = ExploreModuleManager.specFor(item.id)
        if (spec != null) {
            ExploreModuleInstallDialog(
                spec = spec,
                icon = item.icon,
                state = moduleStates[item.id] ?: ModuleInstallState.NotInstalled,
                onDismiss = { pendingModuleItem = null },
                onOpen = { openInstalledControl(item) },
            )
        }
    }
}
