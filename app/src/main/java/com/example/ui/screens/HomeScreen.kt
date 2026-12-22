package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mosque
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.alarm.AlarmScheduler
import com.example.audio.PlaybackSnapshot
import com.example.data.AlarmEntity
import com.example.data.AmbientTemplates
import com.example.data.CloudExploreTrack
import com.example.data.FREE_MAX_ALARMS
import com.example.data.HomeBanner
import com.example.data.SleepSessionLogEntity
import com.example.data.SleepStory
import com.example.data.TrackEntity
import com.example.data.UserPreferences
import com.example.ui.components.PillSearchBar
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.components.SmilesleepTopBar
import com.example.ui.components.ambientIconFor
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils
import com.example.util.PermissionStatusSummary
import kotlinx.coroutines.delay

private data class HeroSlide(
    val imageUrl: String? = null,
    val imageRes: Int = R.drawable.img_hero_rain,
    val title: String,
    val subtitle: String,
    val buttonText: String,
    val action: () -> Unit,
)

@Composable
fun HomeScreen(
    playback: PlaybackSnapshot,
    preferences: UserPreferences,
    permissions: PermissionStatusSummary,
    unreadNotificationCount: Int,
    nextAlarm: AlarmEntity?,
    alarms: List<AlarmEntity> = emptyList(),
    exploreTracks: List<CloudExploreTrack> = emptyList(),
    stories: List<SleepStory> = emptyList(),
    homeBanners: List<HomeBanner> = emptyList(),
    homeBannersLoaded: Boolean = true,
    isProActive: Boolean = false,
    isSignedIn: Boolean = false,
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
    onOpenNightlyReads: () -> Unit = {},
    onOpenExploreTab: () -> Unit = {},
    onHomeBannerAction: (String) -> Unit = {},
    onPlayExploreTrack: (CloudExploreTrack) -> Unit = {},
    onOpenStory: (SleepStory) -> Unit = {},
    onOpenSubscription: () -> Unit = {},
    onSignInClick: () -> Unit = {},
    onOpenPrayerAdhan: () -> Unit = {},
    circleMemberCount: Int = 0,
    myCircleRank: Int = 0,
    openNavMenuTrigger: Int = 0,
    onNavButtonBoundsChanged: ((Rect) -> Unit)? = null,
    onOpenNavDrawer: (() -> Unit)? = null,
    onPlayTrack: (TrackEntity) -> Unit,
    onQuickStartAmbient: (String, Float) -> Unit,
) {
    val smile = SmileTheme.colors

    val slides = remember(homeBanners) {
        if (homeBanners.isNotEmpty()) {
            homeBanners.map { b ->
                HeroSlide(
                    imageUrl = b.imageUrl.takeIf { it.isNotBlank() },
                    imageRes = R.drawable.img_hero_rain,
                    title = b.title,
                    subtitle = b.content,
                    buttonText = b.buttonText.ifBlank { "Explore" },
                    action = { onHomeBannerAction(b.actionRoute) },
                )
            }
        } else {
            listOf(
                HeroSlide(
                    imageRes = R.drawable.img_hero_rain,
                    title = "Deep Rain & Warm Noise",
                    subtitle = "Peaceful offline sleep mixes ready for tonight",
                    buttonText = "Play Rain",
                    action = { onQuickStartAmbient("rain", 0.68f) },
                ),
            )
        }
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    LaunchedEffect(slides.size) {
        if (slides.size > 1) {
            while (true) {
                delay(5500L)
                val next = (pagerState.currentPage + 1) % slides.size
                pagerState.animateScrollToPage(next)
            }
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
    val context = LocalContext.current
    val waterfallResId = remember(context) {
        @Suppress("DiscouragedApi")
        context.resources.getIdentifier("anim_waterfall", "drawable", context.packageName)
    }
    val fireFlamesResId = remember(context) {
        @Suppress("DiscouragedApi")
        context.resources.getIdentifier("anim_fire_flames", "drawable", context.packageName)
    }
    var easterEggTrigger by remember { mutableIntStateOf(0) }
    var showEasterEgg by remember { mutableStateOf(false) }
    val shakeX = remember { Animatable(0f) }

    LaunchedEffect(easterEggTrigger) {
        if (easterEggTrigger > 0) {
            showEasterEgg = true
            shakeX.snapTo(0f)
            shakeX.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 520
                    -16f at 65
                    16f at 130
                    -12f at 200
                    12f at 270
                    -8f at 340
                    8f at 410
                    0f at 520
                },
            )
            delay(3100L)
            showEasterEgg = false
        }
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
                .widthIn(max = 600.dp)
                .graphicsLayer { translationX = shakeX.value },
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
                    onNightlyClick = onOpenNightlyReads,
                    onPrayerClick = onOpenPrayerAdhan,
                    circleMemberCount = circleMemberCount,
                    myCircleRank = myCircleRank,
                    isProActive = isProActive,
                    openNavMenuTrigger = openNavMenuTrigger,
                    onNavButtonBoundsChanged = onNavButtonBoundsChanged,
                    onOpenNavDrawer = onOpenNavDrawer,
                    onBrandLogoClick = { easterEggTrigger++ },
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

            // Dynamic Admin-Driven Hero Carousel Banner with shimmer skeleton
            item {
                Spacer(modifier = Modifier.height(10.dp))
                if (!homeBannersLoaded) {
                    ShimmerSkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(192.dp),
                        shape = RoundedCornerShape(20.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(192.dp)
                            .clip(RoundedCornerShape(20.dp)),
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
                                if (!slide.imageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = slide.imageUrl,
                                        contentDescription = slide.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = slide.imageRes),
                                        contentDescription = slide.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0x18091A2E),
                                                    Color(0xB8091A2E),
                                                ),
                                            ),
                                        ),
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 18.dp, end = 88.dp, bottom = 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = slide.title,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = slide.subtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color.White.copy(alpha = 0.92f),
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White,
                                        modifier = Modifier
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { slide.action() },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                        ) {
                                            Text(
                                                text = slide.buttonText,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                ),
                                                color = Color(0xFF0E4A8A),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (slides.size > 1) {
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
                                            .width(if (selected) 22.dp else 7.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (selected) Color.White else Color.White.copy(alpha = 0.55f),
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1. Explore Card — Latest Uploads
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_explore_card"),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(smile.blueSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Explore,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Explore • Latest Uploads",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (exploreTracks.isNotEmpty()) "${exploreTracks.size} relaxing tracks ready" else "Fresh cloud audio for sleep",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = "See all",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = primaryColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenExploreTab() }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }

                        if (!isSignedIn && exploreTracks.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = smile.blueSoft.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSignInClick() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Sign in with Google to stream latest Explore uploads",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = primaryColor)
                                }
                            }
                        } else if (exploreTracks.isEmpty()) {
                            Text(
                                text = "Open Explore to browse songs & community recommendations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            exploreTracks.take(3).forEachIndexed { idx, cloudTrack ->
                                val playable = remember(cloudTrack) { cloudTrack.toPlayableTrackEntity() }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onPlayExploreTrack(cloudTrack) }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    com.example.ui.components.TrackArtworkThumb(
                                        track = playable,
                                        size = 46.dp,
                                        cornerRadius = 12.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cloudTrack.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${cloudTrack.artist} • ${cloudTrack.category}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(smile.blueSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Play ${cloudTrack.title}",
                                            tint = primaryColor,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                if (idx < exploreTracks.take(3).lastIndex) {
                                    HorizontalDivider(color = smile.divider)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Wake-Up Alarms Card
            item {
                Spacer(modifier = Modifier.height(14.dp))
                val regularCount = remember(alarms) { alarms.count { !it.isOneShotSleepWake } }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onGoToAlarms() }
                        .testTag("home_alarms_card"),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(smile.coralSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Alarm,
                                        contentDescription = null,
                                        tint = smile.coralIcon,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Wake-Up Alarms",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (nextAlarm != null) {
                                            val nextMs = AlarmScheduler.computeNextTriggerMillis(nextAlarm)
                                            "Next: ${FormatUtils.formatAlarmTime(nextAlarm.hour, nextAlarm.minute)} • ${FormatUtils.timeUntilMillisText(nextMs)}"
                                        } else {
                                            "No active wake-up alarm set"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isProActive) smile.blueSoft else smile.amberSoft,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onOpenSubscription() },
                            ) {
                                Text(
                                    text = if (isProActive) "Pro" else "$regularCount/$FREE_MAX_ALARMS Free",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isProActive) primaryColor else smile.amberIcon,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = smile.infoBg,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onGoToAlarms() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Manage Alarms",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = smile.infoText,
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp))
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = smile.successSoft,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenPrayerAdhan() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Mosque, contentDescription = null, tint = smile.successIcon, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Prayer Adhan",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = smile.successIcon,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = smile.successIcon, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 3. Nightly Reads Card
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_nightly_card"),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(smile.amberSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoStories,
                                        contentDescription = null,
                                        tint = smile.amberIcon,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Nightly Reads",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (stories.isNotEmpty()) "${stories.size} calm bedtime guides" else "Calm articles & bedtime rituals",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = "Read all",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = primaryColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenNightlyReads() }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }

                        if (stories.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = smile.mutedPill.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenNightlyReads() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Explore soothing evening articles & sleep science",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = primaryColor)
                                }
                            }
                        } else {
                            stories.take(3).forEachIndexed { idx, story ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenStory(story) }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${story.category} • ${story.readMinutes} min read",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = primaryColor,
                                        )
                                        Text(
                                            text = story.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (story.subtitle.isNotBlank()) {
                                            Text(
                                                text = story.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Read ${story.title}",
                                        tint = primaryColor,
                                    )
                                }
                                if (idx < stories.take(3).lastIndex) {
                                    HorizontalDivider(color = smile.divider)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Waterfall from top + fire flames from bottom Easter Egg overlay (non-blocking)
        AnimatedVisibility(
            visible = showEasterEgg,
            enter = fadeIn(tween(240)) + slideInVertically(tween(420, easing = FastOutSlowInEasing)) { -it / 2 },
            exit = fadeOut(tween(420)) + slideOutVertically(tween(420)) { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            if (waterfallResId != 0) {
                AsyncImage(
                    model = waterfallResId,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .graphicsLayer { alpha = 0.88f },
                )
            } else {
                WaterfallEasterEggCanvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = showEasterEgg,
            enter = fadeIn(tween(240)) + slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 2 },
            exit = fadeOut(tween(420)) + slideOutVertically(tween(420)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            if (fireFlamesResId != 0) {
                AsyncImage(
                    model = fireFlamesResId,
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .graphicsLayer { alpha = 0.9f },
                )
            } else {
                FireFlamesEasterEggCanvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                )
            }
        }
    }
}

@Composable
private fun WaterfallEasterEggCanvas(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "waterfall")
    val flowPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "flow",
    )
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color(0xD00284C7),
                    Color(0x9938BDF8),
                    Color.Transparent,
                ),
            ),
        )
        val streams = 14
        for (i in 0 until streams) {
            val baseX = size.width * (i + 0.5f) / streams
            val offset = (flowPhase + (i * 0.17f)) % 1f
            val yStart = offset * size.height * 0.45f
            val streamLen = size.height * (0.45f + (i % 3) * 0.12f)
            drawLine(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFE0F2FE), Color(0xAA7DD3FC), Color.Transparent),
                    startY = yStart,
                    endY = yStart + streamLen,
                ),
                start = Offset(baseX, yStart),
                end = Offset(baseX, (yStart + streamLen).coerceAtMost(size.height)),
                strokeWidth = (6f + (i % 3) * 3f),
                cap = StrokeCap.Round,
            )
            val dropY = ((flowPhase * 1.4f + i * 0.23f) % 1f) * size.height * 0.88f
            drawCircle(
                color = Color(0xCCBAE6FD),
                radius = 5f + (i % 3) * 2.5f,
                center = Offset(baseX + sin((flowPhase + i) * 2f * PI.toFloat()) * 8f, dropY),
            )
        }
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0x88FFFFFF), Color.Transparent),
                startY = 0f,
                endY = size.height * 0.28f,
            ),
            size = Size(size.width, size.height * 0.28f),
        )
    }
}

@Composable
private fun FireFlamesEasterEggCanvas(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "flames")
    val flicker by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Restart),
        label = "flicker",
    )
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color.Transparent,
                    Color(0x66EA580C),
                    Color(0xCCDC2626),
                ),
            ),
        )
        val tongues = 10
        val step = size.width / tongues
        for (i in 0 until tongues) {
            val centerX = step * (i + 0.5f)
            val wave = sin((flicker + i * 0.22f) * 2f * PI.toFloat())
            val flameH = size.height * (0.62f + 0.22f * wave)
            val path = Path().apply {
                moveTo(centerX - step * 0.62f, size.height)
                quadraticTo(
                    centerX - step * 0.28f + wave * 12f,
                    size.height - flameH * 0.62f,
                    centerX + wave * 10f,
                    size.height - flameH,
                )
                quadraticTo(
                    centerX + step * 0.28f - wave * 10f,
                    size.height - flameH * 0.58f,
                    centerX + step * 0.62f,
                    size.height,
                )
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFDE047), Color(0xFFF97316), Color(0xFFDC2626)),
                    startY = size.height - flameH,
                    endY = size.height,
                ),
                alpha = 0.85f,
            )
            val emberY = size.height - (((flicker + i * 0.31f) % 1f) * size.height * 0.92f)
            drawCircle(
                color = Color(0xFFFACC15),
                radius = 4.5f + (i % 2) * 2f,
                center = Offset(centerX + wave * 14f, emberY),
            )
        }
    }
}
