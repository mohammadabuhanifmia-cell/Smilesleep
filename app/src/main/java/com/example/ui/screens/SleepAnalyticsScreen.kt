package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentNeutral
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaUserProfile
import com.example.data.DreamGuardStats
import com.example.data.HEALTHY_MIN_SLEEP_MINUTES
import com.example.data.SleepSessionLogEntity
import com.example.data.guardianRankTitle
import com.example.data.parseDailySleepMap
import com.example.data.parseSleepMoodMap
import com.example.data.todaySleepDateKey
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils
import com.example.util.SleepActivityMonitor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class AnalyticsMonoPalette(
    val isNight: Boolean,
    val bg: Color,
    val card: Color,
    val pill: Color,
    val ink: Color,
    val muted: Color,
    val divider: Color,
    val accentBg: Color,
    val accentFg: Color,
)

@Composable
private fun rememberAnalyticsPalette(): AnalyticsMonoPalette {
    val isNight = SmileTheme.colors.isNight
    return remember(isNight) {
        if (isNight) {
            AnalyticsMonoPalette(
                isNight = true,
                bg = Color(0xFF0B0B0D),
                card = Color(0xFF151518),
                pill = Color(0xFF222226),
                ink = Color(0xFFFFFFFF),
                muted = Color(0xFF94A3B8),
                divider = Color(0xFF27272E),
                accentBg = Color(0xFFFFFFFF),
                accentFg = Color(0xFF0B0B0D),
            )
        } else {
            AnalyticsMonoPalette(
                isNight = false,
                bg = Color(0xFFF8FAFC),
                card = Color(0xFFFFFFFF),
                pill = Color(0xFFF1F5F9),
                ink = Color(0xFF0F172A),
                muted = Color(0xFF64748B),
                divider = Color(0xFFE2E8F0),
                accentBg = Color(0xFF0F172A),
                accentFg = Color(0xFFFFFFFF),
            )
        }
    }
}

private data class DailySleepBarEntry(
    val dateKey: String,
    val shortLabel: String,
    val fullDateLabel: String,
    val minutes: Int,
    val isToday: Boolean,
)

private data class WakeMoodOption(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val color: Color,
)

private val WAKE_MOOD_OPTIONS = listOf(
    WakeMoodOption("refreshed", "Refreshed", Icons.Rounded.WbSunny, Color(0xFF10B981)),
    WakeMoodOption("rested", "Rested", Icons.Rounded.SentimentSatisfiedAlt, Color(0xFF3B82F6)),
    WakeMoodOption("okay", "Okay", Icons.Rounded.SentimentNeutral, Color(0xFFD97706)),
    WakeMoodOption("tired", "Tired", Icons.Rounded.SentimentDissatisfied, Color(0xFFE11D48)),
)

@Composable
fun SleepAnalyticsScreen(
    displayName: String,
    myUid: String?,
    myProfile: ArenaUserProfile?,
    isProActive: Boolean,
    cosmetics: List<ArenaCosmeticItem>,
    dreamGuardStats: DreamGuardStats,
    dailySleepJson: String,
    sleepMoodJson: String = "{}",
    onSetSleepMood: (dateKey: String, moodId: String) -> Unit = { _, _ -> },
    todaySleepMinutes: Int,
    avgSleepMinutes: Int,
    streakDays: Int,
    sleepLogs: List<SleepSessionLogEntity>,
    arenaDirectory: List<ArenaDirectoryMember>,
    onOpenMemberProfile: ((ArenaDirectoryMember) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val mono = rememberAnalyticsPalette()
    val smile = SmileTheme.colors
    var activeTab by remember { mutableIntStateOf(0) } // 0 = My Analytics, 1 = Community Sleep
    var chartWindowDays by remember { mutableIntStateOf(7) } // 7 or 14
    var communitySortMode by remember { mutableIntStateOf(0) } // 0 = Today, 1 = Average

    val todayKey = remember { todaySleepDateKey() }

    // Merge local DataStore + cloud profile dailySleepJson + Room sleepLogs + live todaySleepMinutes
    // so Daily Sleep History and Sleep Trend NEVER fall out of sync across days or reinstalls.
    val dailyMap = remember(dailySleepJson, myProfile?.dailySleepJson, sleepLogs, todayKey, todaySleepMinutes) {
        val localParsed = parseDailySleepMap(dailySleepJson)
        val cloudParsed = parseDailySleepMap(myProfile?.dailySleepJson.orEmpty())
        val logsByDay = sleepLogs
            .groupBy { todaySleepDateKey(it.endedAt) }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes }.coerceIn(0, 1440) }
        val merged = linkedMapOf<String, Int>()
        (localParsed.keys + cloudParsed.keys + logsByDay.keys).forEach { k ->
            val v = maxOf(localParsed[k] ?: 0, cloudParsed[k] ?: 0, logsByDay[k] ?: 0).coerceIn(0, 1440)
            if (v > 0) merged[k] = v
        }
        val todayMerged = maxOf(merged[todayKey] ?: 0, todaySleepMinutes).coerceIn(0, 1440)
        if (todayMerged > 0) {
            merged[todayKey] = todayMerged
        }
        merged.toMap()
    }

    val moodMap = remember(sleepMoodJson, myProfile?.sleepMoodJson) {
        val cloudMoods = parseSleepMoodMap(myProfile?.sleepMoodJson.orEmpty())
        val localMoods = parseSleepMoodMap(sleepMoodJson)
        cloudMoods + localMoods
    }

    val sortedHistory = remember(dailyMap) {
        dailyMap.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.key }
    }
    val todayMoodId = moodMap[todayKey]
    val inTrackingWindow = remember { SleepActivityMonitor.isInsideSleepWindow() }

    val chartEntries = remember(dailyMap, chartWindowDays, todayKey) {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val shortDateFmt = SimpleDateFormat("d MMM", Locale.getDefault())
        val fullFmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
        val cal = Calendar.getInstance()
        val list = mutableListOf<DailySleepBarEntry>()
        for (daysAgo in (chartWindowDays - 1) downTo 0) {
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            val key = todaySleepDateKey(cal.timeInMillis)
            val parsedDate = runCatching { parser.parse(key) }.getOrNull() ?: Date(cal.timeInMillis)
            val mins = dailyMap[key] ?: 0
            list.add(
                DailySleepBarEntry(
                    dateKey = key,
                    shortLabel = if (chartWindowDays == 7) dayFmt.format(parsedDate) else shortDateFmt.format(parsedDate),
                    fullDateLabel = fullFmt.format(parsedDate),
                    minutes = mins.coerceAtLeast(0),
                    isToday = key == todayKey,
                ),
            )
        }
        list
    }

    var selectedBarIndex by remember(chartWindowDays) { mutableIntStateOf(chartWindowDays - 1) }
    val selectedBar = chartEntries.getOrNull(selectedBarIndex.coerceIn(0, (chartEntries.size - 1).coerceAtLeast(0)))

    val effectiveToday = dailyMap[todayKey] ?: 0
    val effectiveAvg = remember(avgSleepMinutes, sortedHistory) {
        if (sortedHistory.isNotEmpty()) {
            val computed = (sortedHistory.sumOf { it.value }.toDouble() / sortedHistory.size.toDouble()).toInt()
            maxOf(avgSleepMinutes, computed).coerceIn(0, 1440)
        } else {
            avgSleepMinutes.coerceIn(0, 1440)
        }
    }
    val goalProgress = (effectiveToday.toFloat() / HEALTHY_MIN_SLEEP_MINUTES.toFloat()).coerceIn(0f, 1f)
    val avgGoalProgress = (effectiveAvg.toFloat() / HEALTHY_MIN_SLEEP_MINUTES.toFloat()).coerceIn(0f, 1f)
    val totalTrackedMinutes = remember(sortedHistory) { sortedHistory.sumOf { it.value } }
    val bestDayEntry = remember(sortedHistory) { sortedHistory.maxByOrNull { it.value } }
    val trackedDaysCount = sortedHistory.size

    // Circular Diagram Metrics (computed 100% from merged logged data)
    val goalRate = remember(sortedHistory) {
        if (sortedHistory.isEmpty()) 0f
        else sortedHistory.count { it.value >= HEALTHY_MIN_SLEEP_MINUTES }.toFloat() / sortedHistory.size.toFloat()
    }
    val consistency7d = remember(dailyMap) {
        val cal = Calendar.getInstance()
        var logged = 0
        for (daysAgo in 6 downTo 0) {
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            val key = todaySleepDateKey(cal.timeInMillis)
            if ((dailyMap[key] ?: 0) > 0) logged++
        }
        logged.toFloat() / 7f
    }
    val restScore = remember(effectiveAvg, streakDays, goalRate) {
        if (effectiveAvg <= 0) 0f
        else {
            val durPart = (effectiveAvg.toFloat() / 420f).coerceIn(0f, 1f) * 0.60f
            val goalPart = goalRate * 0.25f
            val streakPart = (streakDays.coerceAtMost(7).toFloat() / 7f) * 0.15f
            (durPart + goalPart + streakPart).coerceIn(0f, 1f)
        }
    }

    val sweetSpotResult = remember(dailyMap, moodMap) {
        val goodDurations = moodMap.entries
            .filter { it.value == "refreshed" || it.value == "rested" }
            .mapNotNull { entry -> dailyMap[entry.key]?.takeIf { it > 0 } }
        val totalPaired = moodMap.entries.count { (dailyMap[it.key] ?: 0) > 0 }
        Pair(if (goodDurations.isNotEmpty()) goodDurations.average().toInt() else 0, totalPaired)
    }

    val communityList = remember(arenaDirectory, communitySortMode) {
        arenaDirectory
            .filter { it.todaySleepMinutes > 0 || it.avgSleepMinutes > 0 || it.pureSleepMinutes > 0 }
            .sortedByDescending {
                if (communitySortMode == 0) it.todaySleepMinutes else it.avgSleepMinutes
            }
    }

    val resolvedDesign = remember(myProfile, cosmetics) {
        CosmeticMediaSupport.resolveCosmeticSource(
            myProfile?.profileDesignId,
            myProfile?.profileDesignUrl,
            cosmetics,
        )
    }
    val resolvedDeco = remember(myProfile, cosmetics) {
        CosmeticMediaSupport.resolveCosmeticSource(
            myProfile?.avatarDecorationId,
            myProfile?.avatarDecorationUrl,
            cosmetics,
        )
    }
    val heroName = myProfile?.displayName?.ifBlank { displayName } ?: displayName

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("sleep_analytics_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Standard AlarmsScreen-style Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .testTag("sleep_analytics_back_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = mono.ink,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sleep Analytics",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp,
                        ),
                        color = mono.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Overnight window 9:00 PM – 3:00 PM",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val metGoal = effectiveToday >= HEALTHY_MIN_SLEEP_MINUTES
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (metGoal) smile.successSoft else mono.card,
                    border = BorderStroke(
                        1.dp,
                        if (metGoal) smile.successIcon.copy(alpha = 0.35f) else mono.divider,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (metGoal) Icons.Rounded.CheckCircle else Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = if (metGoal) smile.successIcon else mono.ink,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (metGoal) "Goal Met" else "6h Goal",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (metGoal) smile.successIcon else mono.ink,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // Unified Monochrome Segmented Switch: My Analytics / Community Sleep
            Surface(
                shape = RoundedCornerShape(50),
                color = mono.pill,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        "My Analytics" to Icons.Rounded.AutoGraph,
                        "Community Sleep" to Icons.Rounded.Groups,
                    ).forEachIndexed { idx, (label, icon) ->
                        val selected = activeTab == idx
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) mono.accentBg else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { activeTab = idx }
                                .testTag(if (idx == 0) "sleep_analytics_tab_mine" else "sleep_analytics_tab_community"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) mono.accentFg else mono.muted,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) mono.accentFg else mono.muted,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (activeTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Profile Hero with Dual-Ring Circular Gauge
                    item(key = "analytics_hero") {
                        SleepAnalyticsProfileHero(
                            displayName = heroName,
                            avatarBase64 = myProfile?.avatarBase64,
                            isPro = isProActive || myProfile?.isPro == true,
                            ringStyleId = myProfile?.proRingStyle ?: "classic",
                            animStyleId = myProfile?.proAnimStyle ?: "none",
                            decorationUrl = resolvedDeco,
                            designUrl = resolvedDesign,
                            guardianLevel = dreamGuardStats.guardianLevel,
                            todayMinutes = effectiveToday,
                            avgMinutes = effectiveAvg,
                            goalProgress = goalProgress,
                            avgGoalProgress = avgGoalProgress,
                            inTrackingWindow = inTrackingWindow,
                        )
                    }

                    // Rest Overview Rings Card
                    item(key = "circular_overview_card") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = mono.card,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sleep_analytics_rings_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Rest Overview Rings",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = mono.ink,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = mono.pill,
                                        border = BorderStroke(1.dp, mono.divider),
                                    ) {
                                        Text(
                                            text = "$trackedDaysCount night${if (trackedDaysCount == 1) "" else "s"}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = mono.muted,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularMetricGauge(
                                        label = "Goal Rate",
                                        sublabel = "Days >= 6h",
                                        progress = goalRate,
                                        accentColor = Color(0xFF10B981),
                                        accentEndColor = Color(0xFF059669),
                                        mono = mono,
                                        modifier = Modifier.weight(1f),
                                    )
                                    CircularMetricGauge(
                                        label = "Consistency",
                                        sublabel = "Last 7 days",
                                        progress = consistency7d,
                                        accentColor = Color(0xFF3B82F6),
                                        accentEndColor = Color(0xFF4F46E5),
                                        mono = mono,
                                        modifier = Modifier.weight(1f),
                                    )
                                    CircularMetricGauge(
                                        label = "Rest Score",
                                        sublabel = "Duration & streak",
                                        progress = restScore,
                                        accentColor = Color(0xFF8B5CF6),
                                        accentEndColor = Color(0xFF6D28D9),
                                        mono = mono,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    // Morning Wake Check-In Card
                    item(key = "wake_checkin_strip") {
                        WakeCheckInCard(
                            selectedMoodId = todayMoodId,
                            sweetSpotMinutes = sweetSpotResult.first,
                            pairedCount = sweetSpotResult.second,
                            mono = mono,
                            onSelectMood = { moodId -> onSetSleepMood(todayKey, moodId) },
                        )
                    }

                    // Healthy sleep notice when today is below 6h
                    if (effectiveToday in 1 until HEALTHY_MIN_SLEEP_MINUTES) {
                        item(key = "low_sleep_card") {
                            val needed = HEALTHY_MIN_SLEEP_MINUTES - effectiveToday
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = smile.amberSoft,
                                border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(smile.amberIcon.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = "Low sleep notice",
                                            tint = smile.amberIcon,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Below 6-hour rest target",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = mono.ink,
                                        )
                                        Text(
                                            text = "${FormatUtils.formatMinutesReadable(needed)} more sleep tonight keeps your rhythm balanced.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = mono.muted,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Clean Monochrome Metric Tiles Grid
                    item(key = "metrics_row") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AnalyticsMetricTile(
                                icon = Icons.Rounded.TrendingUp,
                                label = "Average / Day",
                                value = if (effectiveAvg > 0) FormatUtils.formatMinutesReadable(effectiveAvg) else "No data",
                                mono = mono,
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsMetricTile(
                                icon = Icons.Rounded.LocalFireDepartment,
                                label = "Sleep Streak",
                                value = if (streakDays > 0) "$streakDays day${if (streakDays == 1) "" else "s"}" else "0 days",
                                mono = mono,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item(key = "metrics_row_2") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AnalyticsMetricTile(
                                icon = Icons.Rounded.CalendarMonth,
                                label = "Tracked Days",
                                value = "$trackedDaysCount",
                                mono = mono,
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsMetricTile(
                                icon = Icons.Rounded.Schedule,
                                label = "Best Night",
                                value = bestDayEntry?.let { FormatUtils.formatMinutesReadable(it.value) } ?: "No data",
                                mono = mono,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Sleep Trend Chart Card
                    item(key = "sleep_bar_chart") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = mono.card,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(mono.pill),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Timeline,
                                                contentDescription = null,
                                                tint = mono.ink,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Text(
                                            text = "Sleep Trend",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = mono.ink,
                                        )
                                    }
                                    // Unified Single-Container Segmented Pill Toggle (7d / 14d)
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = mono.pill,
                                        border = BorderStroke(1.dp, mono.divider),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            listOf(7, 14).forEach { days ->
                                                val chosen = chartWindowDays == days
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (chosen) mono.accentBg else Color.Transparent,
                                                    modifier = Modifier
                                                        .height(34.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .clickable { chartWindowDays = days },
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(horizontal = 14.dp),
                                                    ) {
                                                        Text(
                                                            text = "${days}d",
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = if (chosen) mono.accentFg else mono.muted,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Selected Day Summary Pill
                                selectedBar?.let { bar ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = mono.pill,
                                        border = BorderStroke(1.dp, mono.divider),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = if (bar.isToday) "Today (${bar.fullDateLabel})" else bar.fullDateLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = mono.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (bar.minutes > 0) FormatUtils.formatMinutesReadable(bar.minutes) else "No sleep logged",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color(0xFF3B82F6),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }

                                SleepBarChartCanvas(
                                    entries = chartEntries,
                                    selectedIndex = selectedBarIndex.coerceIn(0, (chartEntries.size - 1).coerceAtLeast(0)),
                                    mono = mono,
                                    onSelectBar = { selectedBarIndex = it },
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "9:00 PM – 3:00 PM window • Tap any bar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mono.muted,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (totalTrackedMinutes > 0) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Total ${FormatUtils.formatMinutesReadable(totalTrackedMinutes)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = mono.ink,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Daily History Breakdown
                    item(key = "daily_history_header") {
                        Text(
                            text = "DAILY SLEEP HISTORY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = mono.muted,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                        )
                    }

                    if (sortedHistory.isEmpty()) {
                        item(key = "empty_history") {
                            EmptySleepIllustrationCard(
                                title = "No recorded nights yet",
                                subtitle = "Your overnight sleep logs (9 PM – 3 PM) will show up here automatically.",
                                mono = mono,
                            )
                        }
                    } else {
                        items(sortedHistory.take(30), key = { "day_${it.key}" }) { (dateKey, mins) ->
                            val metGoal = mins >= HEALTHY_MIN_SLEEP_MINUTES
                            val formattedDate = remember(dateKey) { formatHistoryDate(dateKey) }
                            val barFraction = (mins.toFloat() / 540f).coerceIn(0.06f, 1f)
                            val dayMood = WAKE_MOOD_OPTIONS.firstOrNull { it.id == moodMap[dateKey] }
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = mono.card,
                                border = BorderStroke(1.dp, mono.divider),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(
                                                imageVector = if (metGoal) Icons.Rounded.CheckCircle else Icons.Rounded.Bedtime,
                                                contentDescription = null,
                                                tint = if (metGoal) Color(0xFF10B981) else Color(0xFF3B82F6),
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = if (dateKey == todayKey) "$formattedDate (Today)" else formattedDate,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = mono.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            dayMood?.let { mood ->
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = mood.color.copy(alpha = if (mono.isNight) 0.22f else 0.12f),
                                                ) {
                                                    Text(
                                                        text = mood.label,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                        ),
                                                        color = mood.color,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = FormatUtils.formatMinutesReadable(mins),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (metGoal) Color(0xFF10B981) else Color(0xFF3B82F6),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(mono.pill),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(barFraction)
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    if (metGoal) {
                                                        Brush.horizontalGradient(listOf(Color(0xFF10B981), Color(0xFF059669)))
                                                    } else {
                                                        Brush.horizontalGradient(listOf(Color(0xFF3B82F6), Color(0xFF4F46E5)))
                                                    },
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Recent Logged Sessions (Room sleep_logs)
                    if (sleepLogs.isNotEmpty()) {
                        item(key = "recent_sessions_header") {
                            Text(
                                text = "RECENT SESSIONS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = mono.muted,
                                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                            )
                        }
                        items(sleepLogs.take(15), key = { "sess_${it.id}" }) { log ->
                            val timeFmt = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }
                            val endFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = mono.card,
                                border = BorderStroke(1.dp, mono.divider),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(mono.pill),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NightsStay,
                                            contentDescription = null,
                                            tint = mono.ink,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = log.sourceSummary.ifBlank { "Sleep Session" },
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = mono.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${timeFmt.format(Date(log.startedAt))} – ${endFmt.format(Date(log.endedAt))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mono.muted,
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        text = FormatUtils.formatMinutesReadable(log.durationMinutes),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(28.dp)) }
                }
            } else {
                // Community Sleep Comparison Tab (monochrome styled, 100% real directory data)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "community_sort_row") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = mono.card,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Sort by",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = mono.muted,
                                    modifier = Modifier.padding(start = 4.dp),
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = mono.pill,
                                    border = BorderStroke(1.dp, mono.divider),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        listOf("Today Sleep", "Daily Avg").forEachIndexed { idx, label ->
                                            val chosen = communitySortMode == idx
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (chosen) mono.accentBg else Color.Transparent,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { communitySortMode = idx },
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = if (chosen) mono.accentFg else mono.muted,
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

                    if (communityList.isEmpty()) {
                        item(key = "empty_community") {
                            EmptySleepIllustrationCard(
                                title = "No community sleep logs yet",
                                subtitle = "Signed-in members who sync their sleep activity appear here automatically.",
                                mono = mono,
                            )
                        }
                    } else {
                        itemsIndexed(communityList, key = { _, m -> m.userId }) { idx, member ->
                            val isMe = !myUid.isNullOrBlank() && member.userId == myUid
                            val rankColor = when (idx) {
                                0 -> Color(0xFFD97706)
                                1 -> Color(0xFF64748B)
                                2 -> Color(0xFFB45309)
                                else -> mono.muted
                            }
                            val decoUrl = remember(member, cosmetics) {
                                CosmeticMediaSupport.resolveCosmeticSource(
                                    member.avatarDecorationId,
                                    member.avatarDecorationUrl,
                                    cosmetics,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = mono.card,
                                border = BorderStroke(
                                    if (isMe) 1.6.dp else 1.dp,
                                    if (isMe) mono.ink else mono.divider,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .let { mod ->
                                        if (onOpenMemberProfile != null) mod.clickable { onOpenMemberProfile(member) } else mod
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = rankColor,
                                        modifier = Modifier.width(30.dp),
                                    )
                                    ArenaAvatar(
                                        displayName = member.displayName,
                                        avatarBase64 = member.avatarBase64,
                                        isPro = member.isPro,
                                        decorationUrl = decoUrl,
                                        size = 44.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMe) "${member.displayName} (You)" else member.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = mono.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = buildString {
                                                if (member.handle.isNotBlank()) append("@${member.handle}")
                                                if (member.guardianLevel > 0) {
                                                    if (isNotEmpty()) append(" • ")
                                                    append("Lv.${member.guardianLevel}")
                                                }
                                            }.ifBlank { "Smilesleep Member" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mono.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        val primaryMins = if (communitySortMode == 0) member.todaySleepMinutes else member.avgSleepMinutes
                                        val secondaryMins = if (communitySortMode == 0) member.avgSleepMinutes else member.todaySleepMinutes
                                        Text(
                                            text = if (primaryMins > 0) FormatUtils.formatMinutesReadable(primaryMins) else "—",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = mono.ink,
                                        )
                                        Text(
                                            text = if (communitySortMode == 0) {
                                                if (secondaryMins > 0) "Avg ${FormatUtils.formatMinutesReadable(secondaryMins)}" else "Today"
                                            } else {
                                                if (secondaryMins > 0) "Today ${FormatUtils.formatMinutesReadable(secondaryMins)}" else "Daily avg"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mono.muted,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(28.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SleepAnalyticsProfileHero(
    displayName: String,
    avatarBase64: String?,
    isPro: Boolean,
    ringStyleId: String,
    animStyleId: String,
    decorationUrl: String?,
    designUrl: String?,
    guardianLevel: Int,
    todayMinutes: Int,
    avgMinutes: Int,
    goalProgress: Float,
    avgGoalProgress: Float,
    inTrackingWindow: Boolean,
) {
    val zzzAnim by rememberInfiniteTransition(label = "sa_zzz").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "sa_zzz_prog",
    )
    val animTodayRing by animateFloatAsState(
        targetValue = goalProgress.coerceIn(0f, 1f),
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "sa_today_ring",
    )
    val animAvgRing by animateFloatAsState(
        targetValue = avgGoalProgress.coerceIn(0f, 1f),
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "sa_avg_ring",
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF0B0F19), Color(0xFF141824), Color(0xFF1E293B)),
                    ),
                ),
        ) {
            if (CosmeticMediaSupport.isValidCosmeticSource(designUrl)) {
                AnimatedCosmeticImage(
                    source = designUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.34f,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Canvas(modifier = Modifier.matchParentSize()) {
                val stars = listOf(
                    0.18f to 0.22f, 0.34f to 0.16f, 0.56f to 0.24f,
                    0.72f to 0.14f, 0.88f to 0.28f, 0.64f to 0.72f,
                    0.46f to 0.82f, 0.92f to 0.78f,
                )
                stars.forEachIndexed { idx, (fx, fy) ->
                    val r = if (idx % 3 == 0) 2.2.dp.toPx() else 1.3.dp.toPx()
                    drawCircle(
                        color = Color(0xFFFEF08A).copy(alpha = 0.40f + (idx % 3) * 0.10f),
                        radius = r,
                        center = Offset(size.width * fx, size.height * fy),
                    )
                }
                val wave = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, size.height * 0.82f)
                    quadraticTo(size.width * 0.3f, size.height * 0.70f, size.width * 0.62f, size.height * 0.85f)
                    quadraticTo(size.width * 0.85f, size.height * 0.94f, size.width, size.height * 0.78f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(wave, color = Color.White.copy(alpha = 0.06f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier.size(72.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ArenaAvatar(
                            displayName = displayName,
                            avatarBase64 = avatarBase64,
                            isPro = isPro,
                            ringStyleId = ringStyleId,
                            animStyleId = animStyleId,
                            decorationUrl = decorationUrl,
                            size = 58.dp,
                        )
                        listOf(0f, 0.36f, 0.72f).forEachIndexed { i, offset ->
                            val p = (zzzAnim + offset) % 1f
                            Text(
                                text = if (i == 0) "Z" else "z",
                                fontSize = (10 + i * 3).sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFEF08A),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2 + p * 10f).dp, y = (6 - p * 24f).dp)
                                    .alpha(1f - p),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Lv.$guardianLevel • ${guardianRankTitle(guardianLevel)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                        Text(
                            text = if (todayMinutes > 0) "Today: ${FormatUtils.formatMinutesReadable(todayMinutes)}" else "Today: No rest logged",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFEF08A),
                            maxLines = 1,
                        )
                        Text(
                            text = if (avgMinutes > 0) "Daily avg ${FormatUtils.formatMinutesReadable(avgMinutes)}" else "Sleep inside 9 PM–3 PM to track",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Dual-Ring Circular Goal Gauge
                    Box(
                        modifier = Modifier.size(84.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                            val outerStroke = 7.dp.toPx()
                            val innerStroke = 5.dp.toPx()
                            drawArc(
                                color = Color.White.copy(alpha = 0.14f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = outerStroke, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = if (animTodayRing >= 1f) Color(0xFF34D399) else Color(0xFFFDE047),
                                startAngle = -90f,
                                sweepAngle = 360f * animTodayRing,
                                useCenter = false,
                                style = Stroke(width = outerStroke, cap = StrokeCap.Round),
                            )
                            val inset = outerStroke + 4.dp.toPx()
                            val innerSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            drawArc(
                                color = Color.White.copy(alpha = 0.10f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = innerSize,
                                style = Stroke(width = innerStroke, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = Color(0xFF60A5FA),
                                startAngle = -90f,
                                sweepAngle = 360f * animAvgRing,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = innerSize,
                                style = Stroke(width = innerStroke, cap = StrokeCap.Round),
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(goalProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1,
                            )
                            Text(
                                text = "6h goal",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Window Status Strip + Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.12f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (inTrackingWindow) Color(0xFF34D399) else Color(0xFF94A3B8)),
                            )
                            Text(
                                text = if (inTrackingWindow) "Tracking active (9 PM–3 PM)" else "Paused until 9:00 PM",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFFDE047)))
                            Text("Today", fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF60A5FA)))
                            Text("Avg", fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularMetricGauge(
    label: String,
    sublabel: String,
    progress: Float,
    accentColor: Color,
    accentEndColor: Color,
    mono: AnalyticsMonoPalette,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animProg by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "gauge_$label",
    )
    val subCardBg = accentColor.copy(alpha = if (mono.isNight) 0.11f else 0.06f)
    val subCardBorder = accentColor.copy(alpha = if (mono.isNight) 0.25f else 0.18f)
    val ringTrackColor = if (mono.isNight) Color.White.copy(alpha = 0.10f) else accentColor.copy(alpha = 0.13f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = subCardBg,
        border = BorderStroke(1.dp, subCardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier.size(84.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                    val strokeW = 9.dp.toPx()
                    val pad = strokeW / 2f
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    val arcTopLeft = Offset(pad, pad)

                    // Smooth full track
                    drawArc(
                        color = ringTrackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )

                    if (animProg > 0.005f) {
                        // Subtle outer ambient glow shadow matching the ring accent color
                        drawArc(
                            color = accentColor.copy(alpha = 0.20f),
                            startAngle = -90f,
                            sweepAngle = 360f * animProg,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW + 4.dp.toPx(), cap = StrokeCap.Round),
                        )
                        // Primary rounded-cap gradient progress arc
                        drawArc(
                            brush = Brush.linearGradient(
                                colors = listOf(accentColor, accentEndColor),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height),
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * animProg,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    } else {
                        // 0% empty-state accent dot cleanly anchored at 12 o'clock
                        val topCenter = Offset(size.width / 2f, pad)
                        drawCircle(
                            color = accentColor.copy(alpha = 0.22f),
                            radius = strokeW * 0.72f,
                            center = topCenter,
                        )
                        drawCircle(
                            color = accentColor,
                            radius = strokeW * 0.42f,
                            center = topCenter,
                        )
                    }
                }
                Text(
                    text = "${(clamped * 100).toInt()}%",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = mono.ink,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = mono.ink,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = mono.muted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WakeCheckInCard(
    selectedMoodId: String?,
    sweetSpotMinutes: Int,
    pairedCount: Int,
    mono: AnalyticsMonoPalette,
    onSelectMood: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wake_checkin_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(mono.pill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = mono.ink,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Morning Wake Check-In",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    Text(
                        text = "How did you feel waking up today?",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WAKE_MOOD_OPTIONS.forEach { option ->
                    val chosen = selectedMoodId == option.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (chosen) option.color.copy(alpha = if (mono.isNight) 0.24f else 0.12f) else mono.pill,
                        border = BorderStroke(
                            if (chosen) 1.5.dp else 1.dp,
                            if (chosen) option.color else mono.divider,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectMood(option.id) }
                            .testTag("wake_mood_${option.id}"),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = if (chosen) option.color else mono.muted,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (chosen) FontWeight.ExtraBold else FontWeight.SemiBold,
                                ),
                                color = if (chosen) option.color else mono.muted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = mono.pill,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = when {
                        sweetSpotMinutes > 0 -> "Personal sweet spot: you wake up feeling best around ${FormatUtils.formatMinutesReadable(sweetSpotMinutes)} of overnight rest."
                        pairedCount > 0 -> "Keep checking in after sleeping so we can uncover your personal sweet-spot duration."
                        else -> "Log your morning mood to learn which sleep duration leaves you most refreshed."
                    },
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                    color = mono.muted,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
        }
    }
}

@Composable
private fun AnalyticsMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    mono: AnalyticsMonoPalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(mono.pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = mono.ink,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SleepBarChartCanvas(
    entries: List<DailySleepBarEntry>,
    selectedIndex: Int,
    mono: AnalyticsMonoPalette,
    onSelectBar: (Int) -> Unit,
) {
    if (entries.isEmpty()) return
    val maxMinutes = remember(entries) {
        maxOf(480, entries.maxOf { it.minutes } + 60)
    }
    val goalFraction = (HEALTHY_MIN_SLEEP_MINUTES.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
    val goalColor = Color(0xFF10B981)
    val activeTopColor = Color(0xFF3B82F6)
    val activeBottomColor = Color(0xFF4F46E5)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Subtle Y-Axis Labels (8h, 6h, 0h)
            Column(
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight()
                    .padding(bottom = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = "${maxMinutes / 60}h",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = mono.muted,
                )
                Text(
                    text = "6h",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = goalColor,
                )
                Text(
                    text = "0h",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = mono.muted,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = entries.size.coerceAtLeast(1)
                    val slotW = size.width / count
                    val barW = if (count <= 7) {
                        (slotW * 0.36f).coerceIn(10.dp.toPx(), 14.dp.toPx())
                    } else {
                        (slotW * 0.50f).coerceIn(7.dp.toPx(), 11.dp.toPx())
                    }
                    val chartH = size.height - 6.dp.toPx()

                    // Subtle baseline & top guide line
                    drawLine(
                        color = mono.divider.copy(alpha = 0.65f),
                        start = Offset(0f, chartH),
                        end = Offset(size.width, chartH),
                        strokeWidth = 1.dp.toPx(),
                    )

                    // Dashed 6h Goal Line
                    val goalY = chartH * (1f - goalFraction)
                    drawLine(
                        color = goalColor.copy(alpha = 0.72f),
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f),
                    )

                    entries.forEachIndexed { idx, entry ->
                        val left = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = mono.pill.copy(alpha = 0.75f),
                            topLeft = Offset(left, 0f),
                            size = Size(barW, chartH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                        )
                        if (entry.minutes > 0) {
                            val h = (chartH * (entry.minutes.toFloat() / maxMinutes.toFloat()))
                                .coerceAtLeast(barW.coerceAtMost(chartH))
                            val barTop = chartH - h
                            when {
                                idx == selectedIndex -> {
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(activeTopColor, activeBottomColor),
                                            startY = barTop,
                                            endY = chartH,
                                        ),
                                        topLeft = Offset(left, barTop),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                                    )
                                }
                                entry.minutes >= HEALTHY_MIN_SLEEP_MINUTES -> {
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color(0xFF10B981), Color(0xFF059669)),
                                            startY = barTop,
                                            endY = chartH,
                                        ),
                                        topLeft = Offset(left, barTop),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                                    )
                                }
                                else -> {
                                    drawRoundRect(
                                        color = activeTopColor.copy(alpha = 0.45f),
                                        topLeft = Offset(left, barTop),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                                    )
                                }
                            }
                        }
                    }
                }

                // Clean Green "6h Goal" pill badge anchored at top-right of the goal line
                val goalTopOffsetDp = (150f * (1f - goalFraction) - 11f).coerceIn(0f, 125f).dp
                Surface(
                    shape = RoundedCornerShape(50),
                    color = goalColor.copy(alpha = if (mono.isNight) 0.24f else 0.14f),
                    border = BorderStroke(1.dp, goalColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(y = goalTopOffsetDp),
                ) {
                    Text(
                        text = "6h Goal",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = goalColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    entries.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable { onSelectBar(idx) },
                        )
                    }
                }
            }
        }

        // X-Axis Labels aligned under bars with highlighted selected pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 36.dp),
        ) {
            entries.forEachIndexed { idx, entry ->
                val showLabel = entries.size <= 7 || idx % 3 == 0 || idx == entries.lastIndex || idx == selectedIndex
                val isSelected = idx == selectedIndex
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    if (showLabel) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) Color(0xFF3B82F6).copy(alpha = if (mono.isNight) 0.24f else 0.14f) else Color.Transparent,
                        ) {
                            Text(
                                text = entry.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) Color(0xFF2563EB) else mono.muted,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = if (isSelected) 6.dp else 1.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySleepIllustrationCard(
    title: String,
    subtitle: String,
    mono: AnalyticsMonoPalette,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Minimal Moon & Stars line-art Canvas illustration
            Canvas(modifier = Modifier.size(84.dp)) {
                val stroke = 2.4.dp.toPx()
                val moonColor = mono.ink.copy(alpha = 0.85f)
                val starColor = Color(0xFFF59E0B)
                val haloColor = mono.pill

                drawCircle(
                    color = haloColor,
                    radius = size.minDimension * 0.44f,
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                )

                val moonPath = Path().apply {
                    val cx = size.width * 0.48f
                    val cy = size.height * 0.52f
                    val r = size.minDimension * 0.24f
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = cx - r,
                            top = cy - r,
                            right = cx + r,
                            bottom = cy + r,
                        ),
                    )
                }
                val cutPath = Path().apply {
                    val cx = size.width * 0.59f
                    val cy = size.height * 0.43f
                    val r = size.minDimension * 0.21f
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = cx - r,
                            top = cy - r,
                            right = cx + r,
                            bottom = cy + r,
                        ),
                    )
                }
                val crescent = Path().apply {
                    op(moonPath, cutPath, androidx.compose.ui.graphics.PathOperation.Difference)
                }
                drawPath(
                    path = crescent,
                    color = moonColor,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )

                // Three crisp minimal stars around the moon
                fun drawSparkle(cx: Float, cy: Float, arm: Float) {
                    drawLine(starColor, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(starColor, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                }
                drawSparkle(size.width * 0.72f, size.height * 0.27f, 4.5.dp.toPx())
                drawSparkle(size.width * 0.24f, size.height * 0.34f, 3.dp.toPx())
                drawCircle(
                    color = starColor.copy(alpha = 0.75f),
                    radius = 2.dp.toPx(),
                    center = Offset(size.width * 0.75f, size.height * 0.65f),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = mono.ink,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = mono.muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun formatHistoryDate(dateKey: String): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(dateKey) ?: return dateKey
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(date)
    }.getOrDefault(dateKey)
}
