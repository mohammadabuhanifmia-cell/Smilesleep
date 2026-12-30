package com.example.screentime

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.SubcomposeAsyncImage
import coil.decode.SvgDecoder
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.ArenaUserProfile
import com.example.smartcontrols.SmartControlsService
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.ProSvgBadge
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.components.rememberMonoPalette
import com.example.util.SubscriptionPricingHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ScreenTimeTrackerScreen(
    displayName: String,
    myProfile: ArenaUserProfile?,
    isProActive: Boolean,
    isSignedIn: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mono = rememberMonoPalette()
    val scope = rememberCoroutineScope()

    BackHandler(onBack = onDismiss)

    var hasAccess by remember { mutableStateOf(ScreenTimeRepository.hasUsageStatsAccess(context)) }
    val todayKey = remember { ScreenTimeRepository.todayKey() }
    var selectedDayKey by remember { mutableStateOf(todayKey) }

    var isLoadingApps by remember { mutableStateOf(hasAccess) }
    var todayRecord by remember { mutableStateOf(ScreenTimeDayRecord(todayKey, 0L)) }
    var selectedRecord by remember { mutableStateOf(ScreenTimeDayRecord(todayKey, 0L)) }
    var cloudSummaries by remember { mutableStateOf(ScreenTimeRepository.loadLocalHistorySummaries(context)) }
    var cloudSynced by remember { mutableStateOf(false) }

    var showCalendarDialog by remember { mutableStateOf(false) }
    var limitTargetApp by remember { mutableStateOf<AppUsageEntry?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    // Re-check permission & immediately reload live usage whenever returning from other apps
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAccess = ScreenTimeRepository.hasUsageStatsAccess(context)
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Live local ticker when viewing Today so actively used apps update in real time
    LaunchedEffect(hasAccess, selectedDayKey) {
        if (!hasAccess || selectedDayKey != todayKey) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(3_000L)
            val live = ScreenTimeRepository.loadDayUsage(context, todayKey)
            todayRecord = live
            if (selectedDayKey == todayKey) {
                selectedRecord = live
            }
        }
    }

    // 1) Load local UsageStats IMMEDIATELY so apps appear right away — never wait on Firestore!
    LaunchedEffect(hasAccess, selectedDayKey, refreshTick) {
        if (!hasAccess) {
            isLoadingApps = false
            return@LaunchedEffect
        }
        isLoadingApps = selectedRecord.dayKey != selectedDayKey || selectedRecord.topApps.isEmpty()
        val localRecord = ScreenTimeRepository.loadDayUsage(context, selectedDayKey)
        if (selectedDayKey == todayKey) {
            todayRecord = localRecord
        }
        selectedRecord = localRecord
        isLoadingApps = false

        // 2) Sync to Firestore (throttled internally) & refresh history silently in the background
        if (isSignedIn && localRecord.totalMillis > 0L) {
            launch {
                ScreenTimeRepository.syncDayToFirestore(context, localRecord)
                cloudSynced = true
            }
        }
        if (selectedDayKey != todayKey && localRecord.topApps.isEmpty()) {
            launch {
                val cloudDetail = ScreenTimeRepository.fetchCloudDayDetail(context, selectedDayKey)
                if (cloudDetail != null && cloudDetail.topApps.isNotEmpty() && selectedDayKey == cloudDetail.dayKey) {
                    selectedRecord = cloudDetail
                }
            }
        }
    }

    // Ensure todayRecord is also populated if user switched days
    LaunchedEffect(hasAccess, refreshTick) {
        if (hasAccess && selectedDayKey != todayKey) {
            todayRecord = ScreenTimeRepository.loadDayUsage(context, todayKey)
        }
        if (isSignedIn) {
            cloudSummaries = ScreenTimeRepository.fetchCloudDayHistory(context)
        } else {
            cloudSummaries = ScreenTimeRepository.loadLocalHistorySummaries(context)
        }
    }

    val summaryByDay = remember(cloudSummaries, todayRecord, selectedRecord) {
        buildMap {
            cloudSummaries.forEach { put(it.dayKey, it.totalMillis) }
            if (todayRecord.totalMillis > 0L) put(todayKey, todayRecord.totalMillis)
            if (selectedRecord.totalMillis > 0L) put(selectedRecord.dayKey, selectedRecord.totalMillis)
        }
    }
    val allTimeAvgMs = remember(summaryByDay) {
        val values = summaryByDay.values.filter { it > 0L }
        if (values.isEmpty()) 0L else values.sum() / values.size
    }

    val resolvedName = displayName.ifBlank { myProfile?.displayName?.ifBlank { "Friend" } ?: "Friend" }

    val pageBg = if (mono.isNight) Color(0xFF0B0D11) else Color(0xFFF6F7F9)
    val cardBg = if (mono.isNight) Color(0xFF141820) else Color.White
    val cardBorder = if (mono.isNight) Color.White.copy(alpha = 0.08f) else Color(0xFFE7EAF0)
    val ink = if (mono.isNight) Color.White else Color(0xFF111318)
    val muted = if (mono.isNight) Color.White.copy(alpha = 0.58f) else Color(0xFF6B7280)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("screen_time_tracker_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean solid top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBg)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("screen_time_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = ink,
                        )
                    }
                    Column {
                        Text(
                            text = "Screen Time",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ink,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (cloudSynced && isSignedIn) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = "Synced",
                                    tint = Color(0xFF16A34A),
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Text(
                                text = if (isSignedIn) "Synced with your account" else "Local device usage",
                                style = MaterialTheme.typography.labelSmall,
                                color = muted,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { refreshTick++ },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("screen_time_refresh_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh screen time",
                        tint = ink,
                    )
                }
            }
            HorizontalDivider(color = cardBorder)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Framed sky hero card (crisp, natural, zero text clashing with clouds)
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Top scenic header band with clean clouds wallpaper + avatar + boy illustration
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.bg_screen_time_clouds),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0xFF0B1F3A).copy(alpha = 0.08f),
                                                    Color(0xFF0B1F3A).copy(alpha = 0.36f),
                                                ),
                                            ),
                                        ),
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            ArenaAvatar(
                                                displayName = resolvedName,
                                                avatarBase64 = myProfile?.avatarBase64,
                                                isPro = isProActive,
                                                size = 42.dp,
                                            )
                                            Column {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = resolvedName,
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    if (isProActive) {
                                                        ProSvgBadge(height = 15.dp)
                                                    }
                                                }
                                                Text(
                                                    text = ScreenTimeRepository.formatDayLabelLong(selectedDayKey),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.9f),
                                                )
                                            }
                                        }
                                        Text(
                                            text = ScreenTimeRepository.formatDurationCompact(selectedRecord.totalMillis),
                                            style = MaterialTheme.typography.displaySmall.copy(
                                                fontSize = 30.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            color = Color.White,
                                        )
                                    }

                                    SubcomposeAsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(SubscriptionPricingHelper.SCREEN_TIME_ILLUSTRATION_URL)
                                            .decoderFactory(SvgDecoder.Factory())
                                            .crossfade(true)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .memoryCachePolicy(CachePolicy.ENABLED)
                                            .build(),
                                        contentDescription = "Boy checking phone screen time",
                                        contentScale = ContentScale.Fit,
                                        loading = {
                                            ShimmerSkeletonBox(
                                                modifier = Modifier
                                                    .size(92.dp)
                                                    .clip(RoundedCornerShape(16.dp)),
                                            )
                                        },
                                        modifier = Modifier.size(102.dp),
                                    )
                                }
                            }

                            // Clean white/dark metric footer bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (selectedDayKey == todayKey) "TODAY" else "SELECTED DAY",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                        ),
                                        color = muted,
                                    )
                                    Text(
                                        text = ScreenTimeRepository.formatDurationCompact(selectedRecord.totalMillis),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = ink,
                                    )
                                    Text(
                                        text = "${selectedRecord.topApps.size} apps used",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = muted,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(48.dp)
                                        .background(cardBorder),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ALL-TIME AVG",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                        ),
                                        color = muted,
                                    )
                                    Text(
                                        text = ScreenTimeRepository.formatDurationCompact(allTimeAvgMs),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = ink,
                                    )
                                    Text(
                                        text = "${summaryByDay.count { it.value > 0L }} tracked days",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = muted,
                                    )
                                }
                            }
                        }
                    }
                }

                // Usage Access permission card (when not yet granted)
                if (!hasAccess) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (mono.isNight) Color.White else Color(0xFF111318),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Security,
                                        contentDescription = null,
                                        tint = if (mono.isNight) Color(0xFF111318) else Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(
                                        text = "Allow Usage Access",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (mono.isNight) Color(0xFF111318) else Color.White,
                                    )
                                }
                                Text(
                                    text = "Smilesleep needs Usage Access to read accurate daily app times, save your history, and enforce your app limits.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = (if (mono.isNight) Color(0xFF111318) else Color.White).copy(alpha = 0.78f),
                                )
                                Button(
                                    onClick = { ScreenTimeRepository.openUsageAccessSettings(context) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (mono.isNight) Color(0xFF111318) else Color.White,
                                        contentColor = if (mono.isNight) Color.White else Color(0xFF111318),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("screen_time_grant_access_btn"),
                                ) {
                                    Text("Open Usage Access Settings", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Full Calendar Picker Button Row
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showCalendarDialog = true }
                            .testTag("screen_time_open_calendar_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (mono.isNight) Color.White.copy(alpha = 0.1f) else Color(0xFFF3F4F6),
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = "Open full calendar",
                                            tint = ink,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Daily Calendar",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ink,
                                    )
                                    Text(
                                        text = ScreenTimeRepository.formatDayLabelLong(selectedDayKey),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = muted,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Browse",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ink,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = ink,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                // Selected Day Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Most Used Apps",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ink,
                            )
                            Text(
                                text = "${ScreenTimeRepository.formatDayLabelLong(selectedDayKey)} • Tap Limit to set daily cap",
                                style = MaterialTheme.typography.labelSmall,
                                color = muted,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (mono.isNight) Color.White else Color(0xFF111318),
                        ) {
                            Text(
                                text = ScreenTimeRepository.formatDurationCompact(selectedRecord.totalMillis),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (mono.isNight) Color(0xFF111318) else Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Sorted App List (instant — never blocked by cloud sync!)
                if (isLoadingApps) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = ink, strokeWidth = 2.5.dp)
                        }
                    }
                } else if (selectedRecord.topApps.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HourglassBottom,
                                    contentDescription = null,
                                    tint = muted,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = if (hasAccess) "No app usage for this day" else "Waiting for Usage Access",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ink,
                                )
                                Text(
                                    text = if (hasAccess) {
                                        "Pick another day from the calendar or refresh after using apps."
                                    } else {
                                        "Grant Usage Access above to load real screen time."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = muted,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    val maxUsage = selectedRecord.topApps.maxOf { it.usageMillis }.coerceAtLeast(1L)
                    items(selectedRecord.topApps, key = { it.packageName }) { entry ->
                        AppUsageRowCard(
                            entry = entry,
                            maxUsageMs = maxUsage,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            ink = ink,
                            muted = muted,
                            isNight = mono.isNight,
                            onClickLimit = { limitTargetApp = entry },
                        )
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    // Full Interactive Monthly Calendar Dialog
    if (showCalendarDialog) {
        FullScreenTimeCalendarDialog(
            selectedDayKey = selectedDayKey,
            todayKey = todayKey,
            summaryByDay = summaryByDay,
            onSelectDay = { key ->
                selectedDayKey = key
                showCalendarDialog = false
            },
            onDismiss = { showCalendarDialog = false },
        )
    }

    // Per-App Daily Screen Time Limit Dialog
    limitTargetApp?.let { target ->
        AppLimitDialog(
            entry = target,
            onDismiss = { limitTargetApp = null },
            onSaveLimit = { newMinutes ->
                ScreenTimeRepository.setAppLimitMinutes(context, target.packageName, newMinutes)
                SmartControlsService.syncFromPrefs(context)
                scope.launch {
                    todayRecord = todayRecord.copy(
                        topApps = todayRecord.topApps.map {
                            if (it.packageName == target.packageName) it.copy(limitMinutes = newMinutes) else it
                        },
                    )
                    selectedRecord = selectedRecord.copy(
                        topApps = selectedRecord.topApps.map {
                            if (it.packageName == target.packageName) it.copy(limitMinutes = newMinutes) else it
                        },
                    )
                }
                limitTargetApp = null
            },
        )
    }
}

@Composable
private fun FullScreenTimeCalendarDialog(
    selectedDayKey: String,
    todayKey: String,
    summaryByDay: Map<String, Long>,
    onSelectDay: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val mono = rememberMonoPalette()
    val initCal = remember(selectedDayKey) { ScreenTimeRepository.parseDayKeyToCal(selectedDayKey) }
    var displayYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }

    val monthTitle = remember(displayYear, displayMonth) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.US).format(c.time)
    }
    val firstDayOffset = remember(displayYear, displayMonth) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        (c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
    }
    val daysInMonth = remember(displayYear, displayMonth) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
    val weeks = totalCells / 7
    val dowLabels = remember { listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("screen_time_full_calendar_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Select Date",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close calendar", tint = mono.ink)
                    }
                }

                // Month switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            if (displayMonth == 0) {
                                displayMonth = 11
                                displayYear--
                            } else {
                                displayMonth--
                            }
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = mono.ink)
                    }
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    IconButton(
                        onClick = {
                            val nowCal = Calendar.getInstance()
                            val isCurrentOrFuture = displayYear > nowCal.get(Calendar.YEAR) ||
                                (displayYear == nowCal.get(Calendar.YEAR) && displayMonth >= nowCal.get(Calendar.MONTH))
                            if (!isCurrentOrFuture) {
                                if (displayMonth == 11) {
                                    displayMonth = 0
                                    displayYear++
                                } else {
                                    displayMonth++
                                }
                            }
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = mono.ink)
                    }
                }

                // Day of week header
                Row(modifier = Modifier.fillMaxWidth()) {
                    dowLabels.forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = mono.muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Full month grid
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (week in 0 until weeks) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (dow in 0 until 7) {
                                val cellIndex = week * 7 + dow
                                val dayNum = cellIndex - firstDayOffset + 1
                                if (dayNum !in 1..daysInMonth) {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(0.92f))
                                } else {
                                    val key = ScreenTimeRepository.dayKeyForDate(displayYear, displayMonth, dayNum)
                                    val isFuture = key > todayKey
                                    val isSelected = key == selectedDayKey
                                    val isToday = key == todayKey
                                    val usageMs = summaryByDay[key] ?: 0L
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = when {
                                            isSelected -> mono.accentBg
                                            usageMs > 0L -> mono.pill
                                            else -> Color.Transparent
                                        },
                                        border = if (isToday && !isSelected) BorderStroke(1.5.dp, mono.ink) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.92f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(enabled = !isFuture) { onSelectDay(key) },
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = when {
                                                    isSelected -> mono.accentFg
                                                    isFuture -> mono.muted.copy(alpha = 0.35f)
                                                    else -> mono.ink
                                                },
                                            )
                                            if (usageMs > 0L) {
                                                Text(
                                                    text = ScreenTimeRepository.formatDurationCompact(usageMs)
                                                        .replace(" ", ""),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                    color = if (isSelected) mono.accentFg.copy(alpha = 0.85f) else mono.muted,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Jump to Today
                Button(
                    onClick = { onSelectDay(todayKey) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = mono.pill,
                        contentColor = mono.ink,
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Jump to Today", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AppUsageRowCard(
    entry: AppUsageEntry,
    maxUsageMs: Long,
    cardBg: Color,
    cardBorder: Color,
    ink: Color,
    muted: Color,
    isNight: Boolean,
    onClickLimit: () -> Unit,
) {
    val context = LocalContext.current
    val iconBitmap = remember(entry.packageName) {
        runCatching {
            ScreenTimeRepository.resolveAppIcon(context, entry.packageName)?.toBitmap(96, 96)?.asImageBitmap()
        }.getOrNull()
    }
    val fraction = (entry.usageMillis.toFloat() / maxUsageMs.toFloat()).coerceIn(0.03f, 1f)
    val overLimit = entry.isOverLimit
    val barColor = when {
        overLimit -> Color(0xFFDC2626)
        isNight -> Color.White
        else -> Color(0xFF111318)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, if (overLimit) Color(0xFFDC2626).copy(alpha = 0.55f) else cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("screen_time_app_${entry.packageName}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isNight) Color.White.copy(alpha = 0.08f) else Color(0xFFF3F4F6),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = entry.appName,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Android,
                                contentDescription = null,
                                tint = ink,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.appName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = ScreenTimeRepository.formatDurationCompact(entry.usageMillis),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (overLimit) Color(0xFFDC2626) else ink,
                        )
                        if (entry.limitMinutes > 0) {
                            Text(
                                text = "• Cap ${ScreenTimeRepository.formatDurationCompact(entry.limitMinutes * 60_000L)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (overLimit) Color(0xFFDC2626) else muted,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (entry.limitMinutes > 0) barColor else (if (isNight) Color.White.copy(alpha = 0.08f) else Color(0xFFF3F4F6)),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClickLimit)
                        .testTag("screen_time_limit_btn_${entry.packageName}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        val fg = if (entry.limitMinutes > 0) {
                            if (overLimit || !isNight) Color.White else Color(0xFF111318)
                        } else ink
                        Icon(
                            imageVector = if (entry.limitMinutes > 0) Icons.Rounded.Block else Icons.Rounded.AccessTime,
                            contentDescription = "Set limit for ${entry.appName}",
                            tint = fg,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (entry.limitMinutes > 0) "${entry.limitMinutes}m" else "Limit",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = fg,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(cardBorder),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(barColor),
                )
            }
        }
    }
}

@Composable
private fun AppLimitDialog(
    entry: AppUsageEntry,
    onDismiss: () -> Unit,
    onSaveLimit: (Int) -> Unit,
) {
    val context = LocalContext.current
    val mono = rememberMonoPalette()
    var sliderMinutes by remember(entry.packageName) {
        mutableIntStateOf(if (entry.limitMinutes > 0) entry.limitMinutes else 30)
    }
    var graceEnabled by remember {
        mutableStateOf(ScreenTimeRepository.isGraceExtendEnabled(context))
    }
    var graceMinutes by remember {
        mutableIntStateOf(ScreenTimeRepository.getGraceExtendMinutes(context))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = mono.card,
        title = {
            Text(
                text = "Daily Limit • ${entry.appName}",
                fontWeight = FontWeight.ExtraBold,
                color = mono.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "When you hit this daily cap, Smilesleep pauses ${entry.appName} with a reminder screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )
                Text(
                    text = ScreenTimeRepository.formatDurationCompact(sliderMinutes * 60_000L),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = mono.ink,
                )
                Slider(
                    value = sliderMinutes.toFloat(),
                    onValueChange = { sliderMinutes = it.toInt().coerceIn(5, 240) },
                    valueRange = 5f..240f,
                    colors = SliderDefaults.colors(
                        thumbColor = mono.accentBg,
                        activeTrackColor = mono.accentBg,
                        inactiveTrackColor = mono.divider,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(15, 30, 60, 120).forEach { preset ->
                        val active = sliderMinutes == preset
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) mono.accentBg else mono.pill,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { sliderMinutes = preset },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (preset >= 60) "${preset / 60}h" else "${preset}m",
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) mono.accentFg else mono.ink,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = mono.divider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Extra Grace Option",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                        Text(
                            text = if (graceEnabled) {
                                "Allow ${graceMinutes}m extension after limit hits"
                            } else {
                                "Strict lock — no extra minutes button"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                    Switch(
                        checked = graceEnabled,
                        onCheckedChange = { graceEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = mono.accentFg,
                            checkedTrackColor = mono.accentBg,
                        ),
                        modifier = Modifier.testTag("screen_time_grace_toggle"),
                    )
                }
                AnimatedVisibility(visible = graceEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(1, 3, 5, 10, 15).forEach { mins ->
                            val picked = graceMinutes == mins
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (picked) mono.accentBg else mono.pill,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { graceMinutes = mins },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${mins}m",
                                        fontWeight = FontWeight.Bold,
                                        color = if (picked) mono.accentFg else mono.ink,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = entry.limitMinutes > 0) {
                    OutlinedButton(
                        onClick = {
                            ScreenTimeRepository.setGraceExtendEnabled(context, graceEnabled)
                            ScreenTimeRepository.setGraceExtendMinutes(context, graceMinutes)
                            onSaveLimit(0)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text("Remove Limit", color = mono.ink, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    ScreenTimeRepository.setGraceExtendEnabled(context, graceEnabled)
                    ScreenTimeRepository.setGraceExtendMinutes(context, graceMinutes)
                    onSaveLimit(sliderMinutes)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = mono.accentBg,
                    contentColor = mono.accentFg,
                ),
            ) {
                Text("Save Limit", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = mono.muted)
            }
        },
    )
}
