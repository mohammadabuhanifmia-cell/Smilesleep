package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.todaySleepDateKey
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class DailySleepBarEntry(
    val dateKey: String,
    val shortLabel: String,
    val fullDateLabel: String,
    val minutes: Int,
    val isToday: Boolean,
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
    todaySleepMinutes: Int,
    avgSleepMinutes: Int,
    streakDays: Int,
    sleepLogs: List<SleepSessionLogEntity>,
    arenaDirectory: List<ArenaDirectoryMember>,
    onOpenMemberProfile: ((ArenaDirectoryMember) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var activeTab by remember { mutableIntStateOf(0) } // 0 = My Sleep, 1 = Community
    var chartWindowDays by remember { mutableIntStateOf(7) } // 7 or 14
    var communitySortMode by remember { mutableIntStateOf(0) } // 0 = Today, 1 = Average

    val dailyMap = remember(dailySleepJson) { parseDailySleepMap(dailySleepJson) }
    val sortedHistory = remember(dailyMap) {
        dailyMap.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.key }
    }
    val todayKey = remember { todaySleepDateKey() }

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
            val mins = dailyMap[key] ?: if (key == todayKey) todaySleepMinutes else 0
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

    val effectiveToday = maxOf(todaySleepMinutes, dailyMap[todayKey] ?: 0)
    val goalProgress = (effectiveToday.toFloat() / HEALTHY_MIN_SLEEP_MINUTES.toFloat()).coerceIn(0f, 1f)
    val totalTrackedMinutes = remember(sortedHistory) { sortedHistory.sumOf { it.value } }
    val bestDayEntry = remember(sortedHistory) { sortedHistory.maxByOrNull { it.value } }
    val trackedDaysCount = sortedHistory.size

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
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("sleep_analytics_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = smile.mutedPill,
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
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sleep Analytics",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Live rest insights & community sleep board",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = smile.blueSoft,
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (effectiveToday >= HEALTHY_MIN_SLEEP_MINUTES) "Goal Met" else "6h Goal",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // Segmented Switch: My Sleep / Community
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "My Analytics" to Icons.Rounded.AutoGraph,
                    "Community Sleep" to Icons.Rounded.Groups,
                ).forEachIndexed { idx, (label, icon) ->
                    val selected = activeTab == idx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) primary else smile.mutedPill,
                        border = if (selected) null else BorderStroke(1.dp, smile.divider),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { activeTab = idx }
                            .testTag(if (idx == 0) "sleep_analytics_tab_mine" else "sleep_analytics_tab_community"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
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
                    // Animated Sleeping Profile Hero matching Dream Guard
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
                            avgMinutes = avgSleepMinutes,
                            goalProgress = goalProgress,
                        )
                    }

                    // Healthy sleep alert banner when today is below 6h (real data only)
                    if (effectiveToday in 1 until HEALTHY_MIN_SLEEP_MINUTES) {
                        item(key = "low_sleep_card") {
                            val needed = HEALTHY_MIN_SLEEP_MINUTES - effectiveToday
                            Surface(
                                shape = RoundedCornerShape(18.dp),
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
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "${FormatUtils.formatMinutesReadable(needed)} more sleep tonight keeps your rhythm balanced.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Real Key Metric Grid
                    item(key = "metrics_row") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AnalyticsMetricTile(
                                icon = Icons.Rounded.TrendingUp,
                                label = "Average / Day",
                                value = if (avgSleepMinutes > 0) FormatUtils.formatMinutesReadable(avgSleepMinutes) else "No data",
                                tint = primary,
                                bg = smile.blueSoft,
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsMetricTile(
                                icon = Icons.Rounded.LocalFireDepartment,
                                label = "Sleep Streak",
                                value = if (streakDays > 0) "$streakDays day${if (streakDays == 1) "" else "s"}" else "0 days",
                                tint = smile.amberIcon,
                                bg = smile.amberSoft,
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
                                tint = smile.successIcon,
                                bg = smile.successSoft,
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsMetricTile(
                                icon = Icons.Rounded.Schedule,
                                label = "Best Night",
                                value = bestDayEntry?.let { FormatUtils.formatMinutesReadable(it.value) } ?: "No data",
                                tint = Color(0xFF7C3AED),
                                bg = Color(0xFF7C3AED).copy(alpha = if (smile.isNight) 0.22f else 0.11f),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Interactive Canvas Chart
                    item(key = "sleep_bar_chart") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(1.dp, smile.divider),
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
                                        Icon(
                                            imageVector = Icons.Rounded.Timeline,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "Sleep Trend",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(7, 14).forEach { days ->
                                            val chosen = chartWindowDays == days
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (chosen) primary else smile.mutedPill,
                                                modifier = Modifier
                                                    .height(36.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { chartWindowDays = days },
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 12.dp),
                                                ) {
                                                    Text(
                                                        text = "${days}d",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Selected Day Pill
                                selectedBar?.let { bar ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = smile.blueSoft,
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
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (bar.minutes > 0) FormatUtils.formatMinutesReadable(bar.minutes) else "No sleep logged",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = primary,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }

                                SleepBarChartCanvas(
                                    entries = chartEntries,
                                    selectedIndex = selectedBarIndex.coerceIn(0, (chartEntries.size - 1).coerceAtLeast(0)),
                                    primaryColor = primary,
                                    goalLineColor = smile.successIcon,
                                    trackColor = smile.mutedPill,
                                    onSelectBar = { selectedBarIndex = it },
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Dashed line marks 6h healthy rest target",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (totalTrackedMinutes > 0) {
                                        Text(
                                            text = "Total ${FormatUtils.formatMinutesReadable(totalTrackedMinutes)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = primary,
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                        )
                    }

                    if (sortedHistory.isEmpty()) {
                        item(key = "empty_history") {
                            EmptySleepIllustrationCard(
                                title = "No recorded nights yet",
                                subtitle = "Your real sleep sessions will appear here automatically after resting with Smilesleep.",
                            )
                        }
                    } else {
                        items(sortedHistory.take(30), key = { "day_${it.key}" }) { (dateKey, mins) ->
                            val metGoal = mins >= HEALTHY_MIN_SLEEP_MINUTES
                            val formattedDate = remember(dateKey) { formatHistoryDate(dateKey) }
                            val barFraction = (mins.toFloat() / 540f).coerceIn(0.06f, 1f)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = smile.cardSurface,
                                border = BorderStroke(1.dp, smile.divider),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                            Icon(
                                                imageVector = if (metGoal) Icons.Rounded.CheckCircle else Icons.Rounded.Bedtime,
                                                contentDescription = null,
                                                tint = if (metGoal) smile.successIcon else primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = if (dateKey == todayKey) "$formattedDate (Today)" else formattedDate,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        Text(
                                            text = FormatUtils.formatMinutesReadable(mins),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (metGoal) smile.successIcon else primary,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(smile.mutedPill),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(barFraction)
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(if (metGoal) smile.successIcon else primary),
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                            )
                        }
                        items(sleepLogs.take(12), key = { "log_${it.id}" }) { log ->
                            val timeFmt = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = smile.mutedPill.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, smile.divider),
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
                                            .background(smile.blueSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NightsStay,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = log.sourceSummary.ifBlank { "Sleep Session" },
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${timeFmt.format(Date(log.startedAt))} -> ${SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(log.endedAt))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        text = FormatUtils.formatMinutesReadable(log.durationMinutes),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = primary,
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(28.dp)) }
                }
            } else {
                // Community Sleep Comparison Tab (100% real Arena directory members)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "community_sort_row") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(1.dp, smile.divider),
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp),
                                )
                                listOf("Today Sleep", "Daily Avg").forEachIndexed { idx, label ->
                                    val chosen = communitySortMode == idx
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (chosen) primary else smile.mutedPill,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { communitySortMode = idx },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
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
                            )
                        }
                    } else {
                        itemsIndexed(communityList, key = { _, m -> m.userId }) { idx, member ->
                            val isMe = !myUid.isNullOrBlank() && member.userId == myUid
                            val rankColor = when (idx) {
                                0 -> Color(0xFFD97706)
                                1 -> Color(0xFF64748B)
                                2 -> Color(0xFFB45309)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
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
                                color = if (isMe) smile.blueSoft else smile.cardSurface,
                                border = BorderStroke(
                                    if (isMe) 1.4.dp else 1.dp,
                                    if (isMe) primary.copy(alpha = 0.5f) else smile.divider,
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
                                            color = MaterialTheme.colorScheme.onSurface,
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
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                            color = primary,
                                        )
                                        Text(
                                            text = if (communitySortMode == 0) {
                                                if (secondaryMins > 0) "Avg ${FormatUtils.formatMinutesReadable(secondaryMins)}" else "Today"
                                            } else {
                                                if (secondaryMins > 0) "Today ${FormatUtils.formatMinutesReadable(secondaryMins)}" else "Daily avg"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
) {
    val zzzAnim by rememberInfiniteTransition(label = "sa_zzz").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "sa_zzz_prog",
    )

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF312E81)),
                    ),
                ),
        ) {
            if (CosmeticMediaSupport.isValidCosmeticSource(designUrl)) {
                AnimatedCosmeticImage(
                    source = designUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.36f,
                    modifier = Modifier.matchParentSize(),
                )
            }
            // Subtle illustrated celestial sky drawn on Canvas (zero emojis)
            Canvas(modifier = Modifier.matchParentSize()) {
                val stars = listOf(
                    0.18f to 0.22f, 0.34f to 0.16f, 0.56f to 0.24f,
                    0.72f to 0.14f, 0.88f to 0.28f, 0.64f to 0.72f,
                    0.46f to 0.82f, 0.92f to 0.78f,
                )
                stars.forEachIndexed { idx, (fx, fy) ->
                    val r = if (idx % 3 == 0) 2.5.dp.toPx() else 1.5.dp.toPx()
                    drawCircle(
                        color = Color(0xFFFEF08A).copy(alpha = 0.45f + (idx % 3) * 0.12f),
                        radius = r,
                        center = Offset(size.width * fx, size.height * fy),
                    )
                }
                // Soft wave silhouette along bottom
                val wave = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, size.height * 0.82f)
                    quadraticTo(size.width * 0.3f, size.height * 0.70f, size.width * 0.62f, size.height * 0.85f)
                    quadraticTo(size.width * 0.85f, size.height * 0.94f, size.width, size.height * 0.78f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(wave, color = Color.White.copy(alpha = 0.08f))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Avatar with rising Zzz animation matching Dream Guard
                Box(
                    modifier = Modifier.size(76.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ArenaAvatar(
                        displayName = displayName,
                        avatarBase64 = avatarBase64,
                        isPro = isPro,
                        ringStyleId = ringStyleId,
                        animStyleId = animStyleId,
                        decorationUrl = decorationUrl,
                        size = 60.dp,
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
                    verticalArrangement = Arrangement.spacedBy(4.dp),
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
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (todayMinutes > 0) "Today: ${FormatUtils.formatMinutesReadable(todayMinutes)}" else "Today: No rest logged",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFEF08A),
                        maxLines = 1,
                    )
                    Text(
                        text = if (avgMinutes > 0) "Daily avg ${FormatUtils.formatMinutesReadable(avgMinutes)}" else "Start sleeping to track your trend",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                    )
                }

                // Canvas 6h Goal Progress Ring
                Box(
                    modifier = Modifier.size(68.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 7.dp.toPx()
                        drawArc(
                            color = Color.White.copy(alpha = 0.18f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = if (goalProgress >= 1f) Color(0xFF34D399) else Color(0xFFFDE047),
                            startAngle = -90f,
                            sweepAngle = 360f * goalProgress,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(goalProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Text(
                            text = "6h goal",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = Color.White.copy(alpha = 0.75f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsMetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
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
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    primaryColor: Color,
    goalLineColor: Color,
    trackColor: Color,
    onSelectBar: (Int) -> Unit,
) {
    if (entries.isEmpty()) return
    val maxMinutes = remember(entries) {
        maxOf(HEALTHY_MIN_SLEEP_MINUTES + 120, entries.maxOf { it.minutes } + 60)
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = entries.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = (slotW * 0.56f).coerceIn(6.dp.toPx(), 26.dp.toPx())
                val chartH = size.height - 6.dp.toPx()

                // 6-hour goal dashed guideline
                val goalY = chartH * (1f - (HEALTHY_MIN_SLEEP_MINUTES.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f))
                drawLine(
                    color = goalLineColor.copy(alpha = 0.55f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )

                entries.forEachIndexed { idx, entry ->
                    val left = idx * slotW + (slotW - barW) / 2f
                    // Track slot background
                    drawRoundRect(
                        color = trackColor.copy(alpha = 0.6f),
                        topLeft = Offset(left, 0f),
                        size = Size(barW, chartH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                    if (entry.minutes > 0) {
                        val h = (chartH * (entry.minutes.toFloat() / maxMinutes.toFloat())).coerceAtLeast(barW.coerceAtMost(chartH))
                        val barColor = when {
                            idx == selectedIndex -> primaryColor
                            entry.minutes >= HEALTHY_MIN_SLEEP_MINUTES -> goalLineColor.copy(alpha = 0.85f)
                            else -> primaryColor.copy(alpha = 0.55f)
                        }
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, chartH - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                        )
                    }
                }
            }
            // Accessible tap hit targets for each bar
            Row(modifier = Modifier.fillMaxSize()) {
                entries.forEachIndexed { idx, entry ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable { onSelectBar(idx) },
                    )
                }
            }
        }

        // Day labels (compact for 14d mode)
        Row(modifier = Modifier.fillMaxWidth()) {
            entries.forEachIndexed { idx, entry ->
                val showLabel = entries.size <= 7 || idx % 3 == 0 || idx == entries.lastIndex
                Text(
                    text = if (showLabel) entry.shortLabel else "",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (idx == selectedIndex) FontWeight.ExtraBold else FontWeight.Medium,
                    ),
                    color = if (idx == selectedIndex) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun EmptySleepIllustrationCard(
    title: String,
    subtitle: String,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Canvas(modifier = Modifier.size(92.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = primary.copy(alpha = 0.12f), radius = size.minDimension * 0.48f, center = c)
                drawCircle(color = primary.copy(alpha = 0.20f), radius = size.minDimension * 0.34f, center = c)
                // Crescent moon drawn cleanly
                drawCircle(color = primary, radius = size.minDimension * 0.21f, center = c)
                drawCircle(
                    color = primary.copy(alpha = 0.20f),
                    radius = size.minDimension * 0.18f,
                    center = Offset(c.x + size.minDimension * 0.10f, c.y - size.minDimension * 0.06f),
                )
                drawCircle(
                    color = Color(0xFFFDE047),
                    radius = 4.dp.toPx(),
                    center = Offset(size.width * 0.78f, size.height * 0.26f),
                )
                drawCircle(
                    color = Color(0xFFFDE047),
                    radius = 2.5.dp.toPx(),
                    center = Offset(size.width * 0.22f, size.height * 0.30f),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
