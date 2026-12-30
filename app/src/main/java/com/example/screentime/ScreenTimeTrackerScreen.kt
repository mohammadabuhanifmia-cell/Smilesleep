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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val calendarKeys = remember { (0..13).map { ScreenTimeRepository.dayKeyForOffset(it) } }
    var selectedDayKey by remember { mutableStateOf(todayKey) }

    var isLoading by remember { mutableStateOf(true) }
    var todayRecord by remember { mutableStateOf(ScreenTimeDayRecord(todayKey, 0L)) }
    var selectedRecord by remember { mutableStateOf(ScreenTimeDayRecord(todayKey, 0L)) }
    var cloudSummaries by remember { mutableStateOf<List<ScreenTimeCloudDaySummary>>(emptyList()) }
    var cloudSynced by remember { mutableStateOf(false) }

    var limitTargetApp by remember { mutableStateOf<AppUsageEntry?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    // Re-check usage access when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = ScreenTimeRepository.hasUsageStatsAccess(context)
                if (nowGranted != hasAccess) {
                    hasAccess = nowGranted
                    refreshTick++
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasAccess, refreshTick) {
        isLoading = true
        if (hasAccess) {
            val today = ScreenTimeRepository.loadDayUsage(context, todayKey)
            todayRecord = today
            if (selectedDayKey == todayKey) {
                selectedRecord = today
            }
            if (isSignedIn && today.totalMillis > 0L) {
                ScreenTimeRepository.syncDayToFirestore(today)
                cloudSynced = true
            }
        }
        cloudSummaries = ScreenTimeRepository.fetchCloudDayHistory(context)
        isLoading = false
    }

    LaunchedEffect(selectedDayKey, hasAccess, refreshTick) {
        if (selectedDayKey == todayKey) {
            if (hasAccess) {
                selectedRecord = todayRecord
            }
            return@LaunchedEffect
        }
        isLoading = true
        val local = if (hasAccess) ScreenTimeRepository.loadDayUsage(context, selectedDayKey) else null
        if (local != null && local.totalMillis > 0L) {
            selectedRecord = local
            if (isSignedIn) {
                ScreenTimeRepository.syncDayToFirestore(local)
            }
        } else {
            val cloud = ScreenTimeRepository.fetchCloudDayDetail(context, selectedDayKey)
            selectedRecord = cloud ?: local ?: ScreenTimeDayRecord(selectedDayKey, 0L)
        }
        isLoading = false
    }

    val summaryByDay = remember(cloudSummaries, todayRecord) {
        buildMap {
            cloudSummaries.forEach { put(it.dayKey, it.totalMillis) }
            if (todayRecord.totalMillis > 0L) put(todayKey, todayRecord.totalMillis)
        }
    }
    val allTimeAvgMs = remember(summaryByDay) {
        val values = summaryByDay.values.filter { it > 0L }
        if (values.isEmpty()) 0L else values.sum() / values.size
    }

    val resolvedName = displayName.ifBlank { myProfile?.displayName?.ifBlank { "Friend" } ?: "Friend" }
    val cardSurface = if (mono.isNight) Color(0xFF101319).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.90f)
    val cardBorder = if (mono.isNight) Color.White.copy(alpha = 0.14f) else Color(0xFF111827).copy(alpha = 0.08f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_time_tracker_screen"),
    ) {
        // Cloud-sky wallpaper with clean full-bleed framing + soft scrim for legibility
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
                        colors = if (mono.isNight) {
                            listOf(
                                Color(0xFF0A1220).copy(alpha = 0.62f),
                                Color(0xFF090D16).copy(alpha = 0.82f),
                                Color(0xFF090B10).copy(alpha = 0.92f),
                            )
                        } else {
                            listOf(
                                Color(0xFFEFF8FF).copy(alpha = 0.25f),
                                Color(0xFFF6FAFF).copy(alpha = 0.55f),
                                Color(0xFFF8FAFC).copy(alpha = 0.82f),
                            )
                        },
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(cardSurface)
                            .testTag("screen_time_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = mono.ink,
                        )
                    }
                    Column {
                        Text(
                            text = "Screen Time",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (cloudSynced && isSignedIn) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = "Synced to cloud",
                                    tint = mono.ink.copy(alpha = 0.7f),
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Text(
                                text = if (isSignedIn) "Cloud synced daily tracker" else "Device usage tracker",
                                style = MaterialTheme.typography.labelSmall,
                                color = mono.ink.copy(alpha = 0.72f),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { refreshTick++ },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(cardSurface)
                        .testTag("screen_time_refresh_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh screen time",
                        tint = mono.ink,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero card: Profile + Today's screen time + All-time average + Boy-looking-at-phone illustration
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardSurface,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    ArenaAvatar(
                                        displayName = resolvedName,
                                        avatarBase64 = myProfile?.avatarBase64,
                                        isPro = isProActive,
                                        size = 44.dp,
                                    )
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = resolvedName,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = mono.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (isProActive) {
                                                ProSvgBadge(height = 16.dp)
                                            }
                                        }
                                        Text(
                                            text = ScreenTimeRepository.formatDayLabelLong(selectedDayKey),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mono.muted,
                                        )
                                    }
                                }

                                // User-requested illustration: boy looking at phone
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(SubscriptionPricingHelper.SCREEN_TIME_ILLUSTRATION_URL)
                                        .decoderFactory(SvgDecoder.Factory())
                                        .crossfade(true)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .build(),
                                    contentDescription = "Screen time illustration",
                                    contentScale = ContentScale.Fit,
                                    loading = {
                                        ShimmerSkeletonBox(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(16.dp)),
                                        )
                                    },
                                    modifier = Modifier
                                        .size(78.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ScreenTimeStatTile(
                                    label = "Today",
                                    value = ScreenTimeRepository.formatDurationCompact(todayRecord.totalMillis),
                                    sub = if (todayRecord.topApps.isNotEmpty()) "${todayRecord.topApps.size} apps used" else "No data yet",
                                    highlighted = true,
                                    modifier = Modifier.weight(1f),
                                )
                                ScreenTimeStatTile(
                                    label = "All-Time Avg",
                                    value = ScreenTimeRepository.formatDurationCompact(allTimeAvgMs),
                                    sub = "${summaryByDay.count { it.value > 0L }} tracked days",
                                    highlighted = false,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Permission prompt if Usage Stats Access not granted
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
                                        text = "Enable Usage Access",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (mono.isNight) Color(0xFF111318) else Color.White,
                                    )
                                }
                                Text(
                                    text = "Grant Usage Access so Smilesleep can read your real screen time, show app icons, sync daily history, and enforce your app limits.",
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

                // Calendar strip: Today & previous 13 days
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Daily Calendar",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                        ) {
                            items(calendarKeys, key = { it }) { key ->
                                val (dow, dayNum) = remember(key) { ScreenTimeRepository.formatDayLabelShort(key) }
                                val isSelected = key == selectedDayKey
                                val dayMs = summaryByDay[key] ?: 0L
                                val hasData = dayMs > 0L
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = when {
                                        isSelected -> mono.accentBg
                                        else -> cardSurface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) mono.accentBg else cardBorder,
                                    ),
                                    modifier = Modifier
                                        .width(62.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { selectedDayKey = key }
                                        .testTag("screen_time_day_$key"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = if (key == todayKey) "NOW" else dow.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                            ),
                                            color = if (isSelected) mono.accentFg.copy(alpha = 0.8f) else mono.muted,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = dayNum,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = if (isSelected) mono.accentFg else mono.ink,
                                        )
                                        Text(
                                            text = if (hasData) ScreenTimeRepository.formatDurationCompact(dayMs) else "—",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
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

                // Selected Day App Usage Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "${ScreenTimeRepository.formatDayLabelLong(selectedDayKey)} Breakdown",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                            )
                            Text(
                                text = "Most used apps first • Tap Limit to restrict",
                                style = MaterialTheme.typography.labelSmall,
                                color = mono.muted,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = cardSurface,
                            border = BorderStroke(1.dp, cardBorder),
                        ) {
                            Text(
                                text = ScreenTimeRepository.formatDurationCompact(selectedRecord.totalMillis),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = mono.ink,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Loading / Empty / Sorted App List
                if (isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = mono.ink, strokeWidth = 2.5.dp)
                        }
                    }
                } else if (selectedRecord.topApps.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardSurface,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HourglassBottom,
                                    contentDescription = null,
                                    tint = mono.muted,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = if (hasAccess) "No app usage recorded for this day" else "Waiting for usage access",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = if (hasAccess) "As you use apps, they'll appear here sorted by duration." else "Enable Usage Access above to load real app statistics.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mono.muted,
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
                            cardSurface = cardSurface,
                            cardBorder = cardBorder,
                            onClickLimit = { limitTargetApp = entry },
                        )
                    }
                }

                // Digital Wellbeing Advice Section
                item {
                    DigitalWellbeingAdviceSection(
                        todayTotalMs = todayRecord.totalMillis,
                        cardSurface = cardSurface,
                        cardBorder = cardBorder,
                    )
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    // Per-App Screen Time Limit Dialog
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
private fun ScreenTimeStatTile(
    label: String,
    value: String,
    sub: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val mono = rememberMonoPalette()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) mono.accentBg else mono.pill,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                color = if (highlighted) mono.accentFg.copy(alpha = 0.78f) else mono.muted,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (highlighted) mono.accentFg else mono.ink,
                maxLines = 1,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) mono.accentFg.copy(alpha = 0.72f) else mono.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AppUsageRowCard(
    entry: AppUsageEntry,
    maxUsageMs: Long,
    cardSurface: Color,
    cardBorder: Color,
    onClickLimit: () -> Unit,
) {
    val context = LocalContext.current
    val mono = rememberMonoPalette()
    val iconBitmap = remember(entry.packageName) {
        runCatching {
            ScreenTimeRepository.resolveAppIcon(context, entry.packageName)?.toBitmap(96, 96)?.asImageBitmap()
        }.getOrNull()
    }
    val fraction = (entry.usageMillis.toFloat() / maxUsageMs.toFloat()).coerceIn(0.03f, 1f)
    val overLimit = entry.isOverLimit

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardSurface,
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
                    color = mono.pill,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = entry.appName,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Android,
                                contentDescription = null,
                                tint = mono.ink,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.appName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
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
                            color = if (overLimit) Color(0xFFDC2626) else mono.ink,
                        )
                        if (entry.limitMinutes > 0) {
                            Text(
                                text = "• Limit ${ScreenTimeRepository.formatDurationCompact(entry.limitMinutes * 60_000L)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (overLimit) Color(0xFFDC2626) else mono.muted,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (entry.limitMinutes > 0) mono.accentBg else mono.pill,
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
                        Icon(
                            imageVector = if (entry.limitMinutes > 0) Icons.Rounded.Block else Icons.Rounded.AccessTime,
                            contentDescription = "Set limit for ${entry.appName}",
                            tint = if (entry.limitMinutes > 0) mono.accentFg else mono.ink,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (entry.limitMinutes > 0) "${entry.limitMinutes}m" else "Limit",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (entry.limitMinutes > 0) mono.accentFg else mono.ink,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // Proportional usage bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(mono.divider),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (overLimit) Color(0xFFDC2626) else mono.accentBg),
                )
            }
        }
    }
}

@Composable
private fun DigitalWellbeingAdviceSection(
    todayTotalMs: Long,
    cardSurface: Color,
    cardBorder: Color,
) {
    val mono = rememberMonoPalette()
    val hoursToday = todayTotalMs / 3_600_000.0
    val tips = remember(hoursToday > 3.5) {
        buildList {
            if (hoursToday > 4.0) {
                add(Triple(Icons.Rounded.HourglassBottom, "High usage today", "You've passed 4 hours on screen today. Try setting a 30–45 minute limit on your top social app."))
            }
            add(Triple(Icons.Rounded.Bedtime, "Wind down before sleep", "Put the phone away 45 minutes before bed so melatonin rises naturally for deeper sleep."))
            add(Triple(Icons.Rounded.Visibility, "Follow the 20-20-20 rule", "Every 20 minutes, look at something 20 feet away for 20 seconds to relax your eyes."))
            add(Triple(Icons.Rounded.Lightbulb, "Keep mornings screen-free", "Wait at least 15 minutes after waking before checking notifications to protect your focus."))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Digital Wellbeing Advice",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = mono.ink,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        tips.forEach { (icon, title, desc) ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardSurface,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = mono.pill,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = mono.ink, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                }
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
    val mono = rememberMonoPalette()
    var sliderMinutes by remember(entry.packageName) {
        mutableIntStateOf(if (entry.limitMinutes > 0) entry.limitMinutes else 30)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = mono.bg,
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "When you reach this daily limit, Smilesleep blocks ${entry.appName} with a reminder screen.",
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
                AnimatedVisibility(visible = entry.limitMinutes > 0) {
                    OutlinedButton(
                        onClick = { onSaveLimit(0) },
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
                onClick = { onSaveLimit(sliderMinutes) },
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
