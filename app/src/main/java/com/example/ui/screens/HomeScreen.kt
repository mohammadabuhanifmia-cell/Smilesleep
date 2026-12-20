package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.alarm.AlarmScheduler
import com.example.audio.PlaybackSnapshot
import com.example.data.AlarmEntity
import com.example.data.AmbientTemplates
import com.example.data.SleepSessionLogEntity
import com.example.data.TrackEntity
import com.example.data.UserPreferences
import com.example.ui.components.PillSearchBar
import com.example.ui.components.SmilesleepTopBar
import com.example.ui.components.ambientIconFor
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils
import com.example.util.PermissionStatusSummary
import kotlinx.coroutines.delay

private data class HeroSlide(
    val imageRes: Int,
    val badge: String,
    val title: String,
    val subtitle: String,
    val action: () -> Unit,
)

private data class QuickCardItem(
    val label: String,
    val sub: String,
    val icon: ImageVector,
    val tintBg: Color,
    val tintFg: Color,
    val onClick: () -> Unit,
)

@Composable
fun HomeScreen(
    playback: PlaybackSnapshot,
    preferences: UserPreferences,
    permissions: PermissionStatusSummary,
    unreadNotificationCount: Int,
    nextAlarm: AlarmEntity?,
    tracks: List<TrackEntity>,
    recentLogs: List<SleepSessionLogEntity>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onOpenPermissions: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenTimerSheet: () -> Unit,
    onGoToLibrary: () -> Unit,
    onGoToSounds: () -> Unit,
    onGoToAlarms: () -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenBedsideClock: () -> Unit,
    onOpenCredits: () -> Unit,
    onOpenAiAssistant: () -> Unit = {},
    onOpenCommunity: () -> Unit = {},
    circleMemberCount: Int = 0,
    myCircleRank: Int = 0,
    onPlayTrack: (TrackEntity) -> Unit,
    onQuickStartAmbient: (String, Float) -> Unit,
) {
    val smile = SmileTheme.colors

    val slides = remember(smile.isNight) {
        listOf(
            HeroSlide(
                imageRes = R.drawable.img_hero_rain,
                badge = "OFFLINE SLEEP MIX",
                title = "Deep Rain & Warm Noise",
                subtitle = "Zero loops seams • Plays with screen off",
                action = { onQuickStartAmbient("rain", 0.68f) },
            ),
            HeroSlide(
                imageRes = R.drawable.img_hero_waves,
                badge = "AUTO-FADE TIMER",
                title = "Drift Off Gently Tonight",
                subtitle = "Smooth fade-out when you fall asleep",
                action = onOpenTimerSheet,
            ),
            HeroSlide(
                imageRes = R.drawable.img_hero_wake,
                badge = "GENTLE ALARM",
                title = "Wake Up Refreshed",
                subtitle = "Escalating chimes over lock screen",
                action = onGoToAlarms,
            ),
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000L)
            val next = (pagerState.currentPage + 1) % slides.size
            pagerState.animateScrollToPage(next)
        }
    }

    val filteredTracks = remember(tracks, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else tracks.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.artist.contains(searchQuery, ignoreCase = true)
        }.take(5)
    }
    val filteredTemplates = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else AmbientTemplates.all.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subtitle.contains(searchQuery, ignoreCase = true)
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val quickCards = remember(smile.isNight, preferences.themeMode, primaryColor) {
        listOf(
            QuickCardItem(
                label = "Breathing",
                sub = "4-7-8 calm",
                icon = Icons.Rounded.Bedtime,
                tintBg = smile.successSoft,
                tintFg = smile.successIcon,
                onClick = onOpenBreathing,
            ),
            QuickCardItem(
                label = "Dim Clock",
                sub = "Nightstand",
                icon = Icons.Rounded.DarkMode,
                tintBg = smile.infoBg,
                tintFg = smile.infoBadge,
                onClick = onOpenBedsideClock,
            ),
            QuickCardItem(
                label = "Soft Rain",
                sub = "Start offline",
                icon = Icons.Rounded.Water,
                tintBg = smile.blueSoft,
                tintFg = primaryColor,
                onClick = { onQuickStartAmbient("rain", 0.68f) },
            ),
            QuickCardItem(
                label = "Brown Noise",
                sub = "Deep blanket",
                icon = Icons.Rounded.CloudQueue,
                tintBg = smile.amberSoft,
                tintFg = smile.amberIcon,
                onClick = { onQuickStartAmbient("brown", 0.68f) },
            ),
            QuickCardItem(
                label = "Import Audio",
                sub = "From phone",
                icon = Icons.Rounded.FileUpload,
                tintBg = smile.blueSoft,
                tintFg = primaryColor,
                onClick = onGoToLibrary,
            ),
            QuickCardItem(
                label = "YouTube Link",
                sub = "Title & art",
                icon = Icons.Rounded.Link,
                tintBg = smile.coralSoft,
                tintFg = smile.coralIcon,
                onClick = onGoToLibrary,
            ),
            QuickCardItem(
                label = if (smile.isNight) "Day Mode" else "Dim Night",
                sub = "Switch look",
                icon = Icons.Rounded.DarkMode,
                tintBg = smile.infoBg,
                tintFg = smile.infoBadge,
                onClick = {
                    onSelectTheme(if (smile.isNight) ThemeMode.LIGHT else ThemeMode.DIM_NIGHT)
                },
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(bottom = 110.dp),
        ) {
            item {
                SmilesleepTopBar(
                    displayTitle = "Smilesleep",
                    subtitle = when {
                        playback.isPlaying -> "Playing • ${playback.displayTitle}"
                        nextAlarm != null -> "Alarm ${FormatUtils.formatAlarmTime(nextAlarm.hour, nextAlarm.minute)}"
                        else -> "Ready for deep sleep"
                    },
                    themeMode = preferences.themeMode,
                    missingPermissionCount = unreadNotificationCount,
                    onSelectTheme = onSelectTheme,
                    onBellClick = onOpenPermissions,
                    onOpenCredits = onOpenCredits,
                    onAiClick = onOpenAiAssistant,
                    onCommunityClick = onOpenCommunity,
                )
            }

            item {
                PillSearchBar(
                    query = searchQuery,
                    placeholder = "Search Smilesleep “Rain”, songs, alarms",
                    onQueryChange = onSearchQueryChange,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }

            // Sleek Smilesleep AI Agent Card
            if (searchQuery.isBlank()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f)),
                        shadowElevation = if (smile.isNight) 0.dp else 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenAiAssistant() }
                            .testTag("home_ai_assistant_card"),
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
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = smile.blueSoft,
                                    border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.4f)),
                                    modifier = Modifier.size(46.dp),
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_ai_logo),
                                        contentDescription = "Smilesleep AI",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .padding(2.dp)
                                            .clip(CircleShape),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Smilesleep AI",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = primaryColor.copy(alpha = 0.14f),
                                        ) {
                                            Text(
                                                text = "AGENT",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.sp,
                                                ),
                                                color = primaryColor,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Play sounds, set alarms & schedule tasks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open Smilesleep AI",
                                    tint = primaryColor,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Compact Sleep Circle Community Spotlight Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.30f)),
                        shadowElevation = if (smile.isNight) 0.dp else 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenCommunity() }
                            .testTag("home_sleep_circle_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(smile.amberSoft, smile.cardSurface),
                                    ),
                                )
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(smile.amberIcon.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = "Sleep Circle",
                                    tint = smile.amberIcon,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Sleep Circle",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = smile.amberIcon.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = if (myCircleRank > 0) "RANK #$myCircleRank" else "LIVE XP",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp,
                                            ),
                                            color = smile.amberIcon,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = if (circleMemberCount > 0) {
                                        "$circleMemberCount real sleeper${if (circleMemberCount == 1) "" else "s"} • Streaks & cheers"
                                    } else {
                                        "Join real sleepers • Leaderboard & XP"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open Sleep Circle",
                                tint = smile.amberIcon,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            // Inline live search results when typing on Home
            if (searchQuery.isNotBlank()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Matches for \"$searchQuery\"",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (filteredTemplates.isEmpty() && filteredTracks.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = smile.cardSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "No matching sounds or songs found. Try scanning your phone in Library.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                        filteredTemplates.forEach { tpl ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = smile.cardSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onQuickStartAmbient(tpl.id, tpl.defaultLevel) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (smile.isNight) tpl.softBgColorNight else tpl.softBgColor),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = ambientIconFor(tpl.id),
                                            contentDescription = null,
                                            tint = if (smile.isNight) tpl.accentColorNight else tpl.accentColor,
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(tpl.title, style = MaterialTheme.typography.titleSmall)
                                        Text("Template • ${tpl.subtitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        filteredTracks.forEach { track ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = smile.cardSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlayTrack(track) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    com.example.ui.components.TrackArtworkThumb(
                                        track = track,
                                        size = 42.dp,
                                        cornerRadius = 11.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            // Hero Carousel Banner matching screenshot's exact proportions & pill pagination dots
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(188.dp)
                        .clip(RoundedCornerShape(18.dp)),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val slide = slides[page]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { slide.action() },
                        ) {
                            Image(
                                painter = painterResource(id = slide.imageRes),
                                contentDescription = slide.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x280D2338),
                                                Color(0x780D2338),
                                            ),
                                        ),
                                    ),
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 18.dp, end = 90.dp, bottom = 20.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.88f),
                                ) {
                                    Text(
                                        text = slide.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp,
                                        ),
                                        color = Color(0xFF145CA8),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = slide.title,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = slide.subtitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = Color.White.copy(alpha = 0.92f),
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Bottom-right pill indicator dots (exact signature from uploaded screenshot)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(slides.size) { index ->
                            val selected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(if (selected) 24.dp else 7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) Color.White else Color.White.copy(alpha = 0.55f),
                                    ),
                            )
                        }
                    }
                }
            }

            // Signature Elevated White Main Card (mirroring screenshot's Balance / Recharge Now card)
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .shadow(
                            elevation = if (smile.isNight) 0.dp else 10.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = Color(0x140E2A47),
                            spotColor = Color(0x180E2A47),
                        ),
                    shape = RoundedCornerShape(22.dp),
                    color = smile.cardSurface,
                    border = if (smile.isNight) BorderStroke(1.dp, smile.divider) else null,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                    ) {
                        // Top Row: Sleep Timer / Active Audio metric on left + Royal-Blue Pill CTA on right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenTimerSheet() }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(smile.blueSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (playback.isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.Bedtime,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (playback.isTimerActive) "Timer Left" else "Sleep Session",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = when {
                                            playback.isTimerActive -> FormatUtils.formatTimerCountdown(playback.sleepTimerRemainingMs)
                                            playback.isPlaying -> "Looping ∞"
                                            else -> "${preferences.defaultTimerMinutes} min"
                                        },
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Button(
                                    onClick = onTogglePlayPause,
                                    shape = RoundedCornerShape(30.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("home_primary_play_button"),
                                ) {
                                    Icon(
                                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (playback.isPlaying) "Pause" else "Play Now",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                // Compact mode icon strip directly underneath CTA (mirrors screenshot payment badges strip)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = smile.blueStrip,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Repeat, contentDescription = "Loop", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                        Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = smile.amberIcon, modifier = Modifier.size(14.dp))
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = "Ambient Mix", tint = smile.successIcon, modifier = Modifier.size(14.dp))
                                        Icon(Icons.Rounded.Alarm, contentDescription = "Alarm", tint = smile.coralIcon, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = smile.divider, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(14.dp))

                        // Two-Column Mini Metric Row (mirrors screenshot's "0 MB >" and "0 Min >")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onGoToAlarms() }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("home_alarm_metric"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(smile.coralSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Alarm,
                                        contentDescription = null,
                                        tint = smile.coralIcon,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = nextAlarm?.let { FormatUtils.formatAlarmTime(it.hour, it.minute) } ?: "No Alarm",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open alarms",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenTimerSheet() }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("home_loop_metric"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(smile.blueSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Repeat,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = playback.loopMode.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Configure timer and loop",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Signature Pastel Callout Banner inside card (mirrors screenshot's rose "Your account has expired" alert strip)
                        val showPermissionAlert = !permissions.allCriticalReady
                        val bannerBg = if (showPermissionAlert) smile.alertBg else smile.infoBg
                        val badgeBg = if (showPermissionAlert) smile.alertBadge else smile.infoBadge
                        val textColor = if (showPermissionAlert) smile.alertText else smile.infoText
                        val badgeLabel = when {
                            showPermissionAlert -> "Permissions Needed"
                            nextAlarm != null -> "Wake Alarm Armed"
                            playback.isPlaying -> "Playing in Background"
                            else -> "All Systems Ready"
                        }
                        val headline = when {
                            showPermissionAlert -> "Keep audio & alarm reliable"
                            nextAlarm != null -> "Wake up at ${FormatUtils.formatAlarmTime(nextAlarm.hour, nextAlarm.minute)}"
                            playback.isPlaying -> playback.displayTitle
                            else -> "Set a sleep timer for tonight"
                        }
                        val subline = when {
                            showPermissionAlert -> permissions.headlineIssue ?: "Tap to grant required permissions"
                            nextAlarm != null -> {
                                val nextMs = AlarmScheduler.computeNextTriggerMillis(nextAlarm)
                                "${FormatUtils.timeUntilMillisText(nextMs)} • ${nextAlarm.ringtoneTitle}"
                            }
                            playback.isPlaying -> "Safe to lock your phone screen now"
                            else -> "Fade out gently • Auto-wake option included"
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    when {
                                        showPermissionAlert -> onOpenPermissions()
                                        nextAlarm != null -> onGoToAlarms()
                                        else -> onOpenTimerSheet()
                                    }
                                }
                                .testTag("home_status_banner"),
                            shape = RoundedCornerShape(14.dp),
                            color = bannerBg,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = badgeBg,
                                    ) {
                                        Text(
                                            text = badgeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = headline,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = subline,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = textColor.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Peeking Horizontal Quick-Cards Row (mirrors screenshot's "Not a Star Yet?" / "GP Points" row)
            item {
                Spacer(modifier = Modifier.height(16.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(quickCards) { item ->
                        Surface(
                            modifier = Modifier
                                .shadow(
                                    elevation = if (smile.isNight) 0.dp else 4.dp,
                                    shape = RoundedCornerShape(18.dp),
                                    ambientColor = Color(0x100E2A47),
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { item.onClick() },
                            shape = RoundedCornerShape(18.dp),
                            color = smile.cardSurface,
                            border = if (smile.isNight) BorderStroke(1.dp, smile.divider) else null,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(item.tintBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(item.icon, contentDescription = null, tint = item.tintFg, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = item.sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact Recent Sleep Sessions & Built-in Templates Preview
            item {
                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Built-in Sleep Sounds",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Mix all",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onGoToSounds() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(AmbientTemplates.all) { tpl ->
                        val active = playback.activeAmbientLevels.containsKey(tpl.id) && playback.isAmbientPlaying
                        Surface(
                            modifier = Modifier
                                .width(142.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onQuickStartAmbient(tpl.id, tpl.defaultLevel) },
                            shape = RoundedCornerShape(18.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else smile.divider,
                            ),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (smile.isNight) tpl.softBgColorNight else tpl.softBgColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = ambientIconFor(tpl.id),
                                        contentDescription = null,
                                        tint = if (smile.isNight) tpl.accentColorNight else tpl.accentColor,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                Text(
                                    text = if (active) "Playing now" else tpl.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (recentLogs.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = "Recent Sleep Sessions",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column {
                            recentLogs.take(3).forEachIndexed { index, log ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Text(log.sourceSummary, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${log.durationMinutes} min", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (index < recentLogs.take(3).lastIndex) {
                                    HorizontalDivider(color = smile.divider)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
