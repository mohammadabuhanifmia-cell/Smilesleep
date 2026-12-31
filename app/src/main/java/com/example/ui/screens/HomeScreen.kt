package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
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
import com.example.ui.components.AnimatedBundledOrRemoteGif
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.AnimatedResourceGif
import com.example.ui.components.CachedLogoImage
import com.example.ui.components.CosmeticMediaSupport
import com.example.data.CountryInfoCatalog
import com.example.ui.components.CountryIllustrationBadge
import com.example.ui.components.CountryRulesContent
import com.example.ui.components.serverCountryName
import com.example.ui.components.MemberCountBadge
import com.example.ui.components.OneShotGifPlayer
import com.example.ui.components.PillSearchBar
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.components.SmilesleepTopBar
import com.example.ui.components.WeatherAtmosphereOverlay
import com.example.ui.components.ambientIconFor
import com.example.ui.components.rememberMonoPalette
import com.example.util.SubscriptionPricingHelper
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils
import com.example.util.LocalWeatherSnapshot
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

@OptIn(ExperimentalMaterial3Api::class)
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
    onOpenNightlyReads: () -> Unit = {},
    onOpenExploreTab: () -> Unit = {},
    onHomeBannerAction: (String) -> Unit = {},
    onPlayExploreTrack: (CloudExploreTrack) -> Unit = {},
    onOpenStory: (SleepStory) -> Unit = {},
    onOpenSubscription: () -> Unit = {},
    onSignInClick: () -> Unit = {},
    onOpenPrayerAdhan: () -> Unit = {},
    openNavMenuTrigger: Int = 0,
    onNavButtonBoundsChanged: ((Rect) -> Unit)? = null,
    onOpenNavDrawer: (() -> Unit)? = null,
    weather: LocalWeatherSnapshot? = null,
    onOpenSkyLanterns: () -> Unit = {},
    onOpenSleepMode: () -> Unit = {},
    onOpenExploreHub: () -> Unit = {},
    countryMemberCounts: Map<String, Int> = emptyMap(),
    effectiveHomeServerCode: String = "",
    homeCityName: String = "",
    activeCityJourney: com.example.data.ActiveCityJourney? = null,
    cityArrivalBanner: com.example.data.ActiveCityJourney? = null,
    onOpenChangeHomeServer: () -> Unit = {},
    onOpenCityTravel: () -> Unit = {},
    onOpenActiveJourney: () -> Unit = {},
    onDismissCityArrivalBanner: () -> Unit = {},
    onJourneyArrived: () -> Unit = {},
    onToggleAmbientAtmosphereMusic: (Boolean) -> Unit = {},
    advertisements: List<com.example.ads.AppAdvertisement> = emptyList(),
    onDismissAd: (String) -> Unit = {},
    onOpenAdRoute: (String) -> Unit = {},
    onPlayTrack: (TrackEntity) -> Unit,
    onQuickStartAmbient: (String, Float) -> Unit,
) {
    val smile = SmileTheme.colors
    var showServerInfoSheet by remember { mutableStateOf(false) }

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
    var currentHour by remember {
        mutableIntStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        }
    }

    val welcomeInfo = remember(currentHour, preferences.userDisplayName) {
        val rawName = preferences.userDisplayName.trim().ifBlank { "Sleeper" }
        val firstName = rawName.substringBefore(" ").take(20)
        when (currentHour) {
            in 0..3 -> Triple(
                "Good night, $firstName",
                "It's getting really late. Let's wind down and drift off peacefully.",
                "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq0o7GWydCnd5jorZ9esaYGluc4JEPVk8Btf0q",
            )
            in 4..5 -> Triple(
                "Good early morning, $firstName",
                "It's still very early — take a slow calm breath as dawn approaches.",
                "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq0o7GWydCnd5jorZ9esaYGluc4JEPVk8Btf0q",
            )
            in 6..11 -> Triple(
                "Good morning, $firstName",
                "Hope you woke up refreshed and smiling for a calm day ahead.",
                "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqWEeGpYNO6HV1q9eyCRfsWcgJpl0ZDu2QBoKN",
            )
            in 12..16 -> Triple(
                "Good afternoon, $firstName",
                "Take a peaceful pause whenever you need to recharge your mind.",
                "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqWEeGpYNO6HV1q9eyCRfsWcgJpl0ZDu2QBoKN",
            )
            in 17..19 -> Triple(
                "Good evening, $firstName",
                "The sun is setting — time to soften the noise and prepare for rest.",
                "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqHZdpzvqtvohC1dHYk3OMSRZzXDUPWric9gmV",
            )
            else -> Triple(
                "Good night, $firstName",
                "Quiet skies ahead. Put on soft sounds and sleep peacefully.",
                "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq0o7GWydCnd5jorZ9esaYGluc4JEPVk8Btf0q",
            )
        }
    }

    var easterEggTrigger by remember { mutableIntStateOf(0) }
    var showEasterEggGif by remember { mutableStateOf(false) }
    var showEasterEggQuote by remember { mutableStateOf(false) }
    val shakeX = remember { Animatable(0f) }

    LaunchedEffect(easterEggTrigger) {
        if (easterEggTrigger > 0) {
            showEasterEggQuote = false
            showEasterEggGif = true
            shakeX.snapTo(0f)
            shakeX.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 480
                    -14f at 60
                    14f at 120
                    -10f at 180
                    10f at 240
                    -6f at 320
                    6f at 400
                    0f at 480
                },
            )
        }
    }

    LaunchedEffect(showEasterEggQuote) {
        if (showEasterEggQuote) {
            delay(2800L)
            showEasterEggQuote = false
        }
    }

    var typedSuggestion by remember { mutableStateOf("rain sounds") }
    LaunchedEffect(searchQuery.isEmpty()) {
        if (!searchQuery.isEmpty()) return@LaunchedEffect
        val prompts = listOf(
            "rain sounds",
            "Fajr Adhan",
            "Call Reminder",
            "sleep stories",
            "Dream Guard",
            "wake-up alarm",
            "Chat Arena",
            "Smilesleep AI",
            "brown noise",
            "breathing calm",
        )
        var idx = 0
        while (true) {
            val word = prompts[idx % prompts.size]
            for (i in 1..word.length) {
                typedSuggestion = word.substring(0, i)
                delay(72L)
            }
            delay(1650L)
            for (i in word.length - 1 downTo 0) {
                typedSuggestion = word.substring(0, i)
                delay(38L)
            }
            delay(260L)
            idx++
        }
    }

    val mono = rememberMonoPalette()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg),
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
                val activeHomeCode = effectiveHomeServerCode
                    .ifBlank { preferences.homeServerCode }
                    .ifBlank { preferences.preferredCountryCode }
                    .ifBlank { java.util.Locale.getDefault().country }
                    .ifBlank { "US" }
                    .uppercase()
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
                    onNightlyClick = onOpenNightlyReads,
                    onPrayerClick = onOpenPrayerAdhan,
                    isProActive = isProActive,
                    openNavMenuTrigger = openNavMenuTrigger,
                    onNavButtonBoundsChanged = onNavButtonBoundsChanged,
                    onOpenNavDrawer = onOpenNavDrawer,
                    onBrandLogoClick = { easterEggTrigger++ },
                    onServerHomeClick = { showServerInfoSheet = true },
                    homeServerCode = activeHomeCode,
                    homeServerMemberCount = countryMemberCounts[activeHomeCode] ?: 0,
                    homeCityName = homeCityName,
                )
            }

            if (advertisements.isNotEmpty()) {
                item(key = "home_ad_banner") {
                    com.example.ui.components.TopAdTickerBanner(
                        ads = advertisements,
                        onDismissAd = onDismissAd,
                        onOpenRoute = onOpenAdRoute,
                    )
                }
            }

            item {
                val (greetingTitle, greetingSub, greetingGifUrl) = welcomeInfo
                val alreadyCached = remember(greetingGifUrl) {
                    CosmeticMediaSupport.peekCachedFile(context, greetingGifUrl) != null
                }
                var gifLoading by remember(greetingGifUrl) { mutableStateOf(!alreadyCached) }
                LaunchedEffect(greetingGifUrl) {
                    if (gifLoading) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            CosmeticMediaSupport.fetchRawFile(context, greetingGifUrl)
                        }
                        gifLoading = false
                    }
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("home_welcome_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = greetingTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 19.sp,
                                ),
                                color = mono.ink,
                                maxLines = 2,
                            )
                            Text(
                                text = greetingSub,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                color = mono.muted,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (gifLoading) {
                                ShimmerSkeletonBox(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(16.dp),
                                )
                            } else {
                                AnimatedCosmeticImage(
                                    source = greetingGifUrl,
                                    contentDescription = greetingTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }

            // Live City Travel Journey Card or Arrival Celebration
            if (activeCityJourney != null) {
                item(key = "home_live_city_journey") {
                    HomeLiveCityJourneyCard(
                        journey = activeCityJourney,
                        mono = mono,
                        onClick = onOpenActiveJourney,
                        onArrived = onJourneyArrived,
                    )
                }
            } else if (cityArrivalBanner != null) {
                item(key = "home_city_arrival_banner") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF16A34A).copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("home_city_arrival_banner"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Arrived",
                                    tint = Color(0xFF16A34A),
                                )
                                Text(
                                    text = "Arrived in ${cityArrivalBanner.toCity}!",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = mono.ink,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Text(
                                text = "${cityArrivalBanner.fromCity} → ${cityArrivalBanner.toCity} completed in ${cityArrivalBanner.carName}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onDismissCityArrivalBanner,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, mono.divider),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text("Dismiss", fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = {
                                        onDismissCityArrivalBanner()
                                        onOpenCityTravel()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = mono.accentBg,
                                        contentColor = mono.accentFg,
                                    ),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text("New Trip", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                PillSearchBar(
                    query = searchQuery,
                    placeholder = "Search Smilesleep for \"$typedSuggestion\"",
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
                                    CachedLogoImage(
                                        url = slide.imageUrl,
                                        contentDescription = slide.title,
                                        contentScale = ContentScale.Crop,
                                        shape = RoundedCornerShape(0.dp),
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
                                                    Color(0x18000000),
                                                    Color(0xB8000000),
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
                                                color = Color(0xFF0F0F12),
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

            // 0B. Explore Hub Shortcut Card (Standalone Utilities & Smile Claw Offline AI)
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenExploreHub() }
                        .testTag("home_explore_hub_shortcut"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CachedLogoImage(
                            url = com.example.claw.EXPLORE_HUB_DRAWER_ICON_URL,
                            contentDescription = "Explore Hub",
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(46.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Explore Hub",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = mono.ink,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = mono.pill,
                                ) {
                                    Text(
                                        text = "AI & Tools",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                        ),
                                        color = mono.ink,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Offline Assistant, WisdomHub & Smart Controls",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open Explore Hub",
                            tint = mono.muted,
                        )
                    }
                }
            }

            // 1. Explore Card — Latest Uploads
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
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
                                        .background(mono.pill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Explore,
                                        contentDescription = null,
                                        tint = mono.ink,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Explore • Latest Uploads",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                    )
                                    Text(
                                        text = if (exploreTracks.isNotEmpty()) "${exploreTracks.size} relaxing tracks ready" else "Fresh cloud audio for sleep",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mono.muted,
                                    )
                                }
                            }
                            Text(
                                text = "See all",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenExploreTab() }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }

                        if (!isSignedIn && exploreTracks.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = mono.pill,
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
                                        color = mono.ink,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = mono.ink)
                                }
                            }
                        } else if (exploreTracks.isEmpty()) {
                            Text(
                                text = "Open Explore to browse songs & community recommendations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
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
                                            color = mono.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${cloudTrack.artist} • ${cloudTrack.category}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = mono.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(mono.accentBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Play ${cloudTrack.title}",
                                            tint = mono.accentFg,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                if (idx < exploreTracks.take(3).lastIndex) {
                                    HorizontalDivider(color = mono.divider)
                                }
                            }
                        }
                    }
                }
            }

            // 1B. Illustrated Sleep & Gratitude Quotes Card
            item {
                Spacer(modifier = Modifier.height(14.dp))
                SleepGratitudeQuotesBannerCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // 1C. Sky Lanterns Ritual Card (Clean white / adaptive surface matching Home cards)
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenSkyLanterns() }
                        .testTag("home_sky_lanterns_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0F0F12)),
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedBundledOrRemoteGif(
                                drawableName = "anim_sky_lantern",
                                fallbackUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqMB67r840p6d9ErxLCBP8JWK5f1GiwAeRYqT4",
                                contentDescription = "Animated sky lantern",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(62.dp),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = mono.pill,
                            ) {
                                Text(
                                    text = "NIGHT RITUAL",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = mono.ink,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = "Sky Lanterns",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Release worries or save quiet gratitudes in your private night sky.",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mono.accentBg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Open",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = mono.accentFg,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open Sky Lanterns",
                                    tint = mono.accentFg,
                                    modifier = Modifier.size(16.dp),
                                )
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
                    shape = RoundedCornerShape(20.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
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
                                        .background(mono.pill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Alarm,
                                        contentDescription = null,
                                        tint = mono.ink,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Wake-Up Alarms",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                    )
                                    Text(
                                        text = if (nextAlarm != null) {
                                            val nextMs = AlarmScheduler.computeNextTriggerMillis(nextAlarm)
                                            "Next: ${FormatUtils.formatAlarmTime(nextAlarm.hour, nextAlarm.minute)} • ${FormatUtils.timeUntilMillisText(nextMs)}"
                                        } else {
                                            "No active wake-up alarm set"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mono.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isProActive) mono.accentBg else mono.pill,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onOpenSubscription() },
                            ) {
                                Text(
                                    text = if (isProActive) "Pro" else "$regularCount/$FREE_MAX_ALARMS Free",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isProActive) mono.accentFg else mono.ink,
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
                                color = mono.pill,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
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
                                        color = mono.ink,
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = mono.ink, modifier = Modifier.size(18.dp))
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = mono.pill,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenPrayerAdhan() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Mosque, contentDescription = null, tint = mono.ink, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Prayer Adhan",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = mono.ink,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = mono.ink, modifier = Modifier.size(18.dp))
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
                    shape = RoundedCornerShape(20.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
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
                                        .background(mono.pill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoStories,
                                        contentDescription = null,
                                        tint = mono.ink,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Nightly Reads",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                    )
                                    Text(
                                        text = if (stories.isNotEmpty()) "${stories.size} calm bedtime guides" else "Calm articles & bedtime rituals",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mono.muted,
                                    )
                                }
                            }
                            Text(
                                text = "Read all",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenNightlyReads() }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }

                        if (stories.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = mono.pill,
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
                                        color = mono.muted,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = mono.ink)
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
                                            color = mono.muted,
                                        )
                                        Text(
                                            text = story.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = mono.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (story.subtitle.isNotBlank()) {
                                            Text(
                                                text = story.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = mono.muted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Read ${story.title}",
                                        tint = mono.muted,
                                    )
                                }
                                if (idx < stories.take(3).lastIndex) {
                                    HorizontalDivider(color = mono.divider)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle, non-blocking local weather atmosphere overlay (user-toggleable in drawer)
        if (preferences.homeWeatherAnimationEnabled) {
            WeatherAtmosphereOverlay(
                weather = weather,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Transparent grass strip anchored cleanly along bottom up to the Sleep Mode button
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(end = 78.dp)
                .height(62.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            SubcomposeAsyncImage(
                model = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqE6nXMnzYukHbWZVflhsSUqc4Fv96GQPOt1M5",
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                alignment = Alignment.BottomStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp),
            )
        }

        // Bottom-right quick launcher for Sleep Mode ritual
        Surface(
            shape = CircleShape,
            color = smile.cardSurface,
            shadowElevation = 6.dp,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 14.dp)
                .size(56.dp)
                .clip(CircleShape)
                .clickable(onClick = onOpenSleepMode)
                .testTag("home_sleep_mode_fab"),
        ) {
            SubcomposeAsyncImage(
                model = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq5X68WOTRAUYQn3NjteXk5DLO9f7v6Icpihlz",
                contentDescription = "Open Sleep Mode",
                contentScale = ContentScale.Crop,
                loading = { ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = CircleShape) },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Single centered Easter Egg GIF when tapping top-left app icon
        AnimatedVisibility(
            visible = showEasterEggGif,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(280)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable {
                        showEasterEggGif = false
                        showEasterEggQuote = true
                    },
                contentAlignment = Alignment.Center,
            ) {
                OneShotGifPlayer(
                    url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqU0Vd2N8nQN0Wyb3qMXmkhlREw7iS4IH8FsZd",
                    onFinished = {
                        showEasterEggGif = false
                        showEasterEggQuote = true
                    },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(300.dp),
                )
            }
        }

        // Rainbow Pacifico reveal text after the GIF completes
        AnimatedVisibility(
            visible = showEasterEggQuote,
            enter = fadeIn(tween(380)) + slideInVertically(tween(420, easing = FastOutSlowInEasing)) { 28 },
            exit = fadeOut(tween(420)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            val pacifico = remember { FontFamily(Font(R.font.pacifico, FontWeight.Normal)) }
            val rainbowBrush = remember {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFF6B6B),
                        Color(0xFFFF9F43),
                        Color(0xFFFFD93D),
                        Color(0xFF6BCB77),
                        Color(0xFFE8B4B8),
                    ),
                )
            }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .clickable { showEasterEggQuote = false },
            ) {
                Text(
                    text = "Your right place to sleep peacefully",
                    style = TextStyle(
                        fontFamily = pacifico,
                        fontSize = 26.sp,
                        lineHeight = 36.sp,
                        brush = rainbowBrush,
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                )
            }
        }

        if (showServerInfoSheet) {
            val code = effectiveHomeServerCode
                .ifBlank { preferences.homeServerCode }
                .ifBlank { preferences.preferredCountryCode }
                .ifBlank { java.util.Locale.getDefault().country }
                .ifBlank { "US" }
                .uppercase()
            val serverName = remember(code, context) { com.example.util.CountryCatalog.nameForCode(code, context) }
            val landmarkInfo = remember(code, context) { CountryInfoCatalog.landmarkForCountry(context, code) }
            val countryRules = remember(code, context) { CountryInfoCatalog.rulesForCountry(context, code) }
            val members = countryMemberCounts[code] ?: 0
            val adsWatched = preferences.homeServerSwitchAdsWatched.coerceIn(0, 3)
            val weeklySwitchesUsed = remember(preferences.homeServerSwitchTimestampsJson) {
                val weekAgo = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
                runCatching {
                    val arr = org.json.JSONArray(preferences.homeServerSwitchTimestampsJson)
                    (0 until arr.length()).count { arr.optLong(it, 0L) >= weekAgo }
                }.getOrDefault(0)
            }
            val proRemaining = (5 - weeklySwitchesUsed).coerceAtLeast(0)
            var landmarkImageFailed by remember(code, landmarkInfo.imageUrl) { mutableStateOf(false) }

            Dialog(
                onDismissRequest = { showServerInfoSheet = false },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.52f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { showServerInfoSheet = false },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .fillMaxHeight(0.86f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { /* consume clicks so sheet body doesn't dismiss */ }
                            .testTag("home_server_info_sheet"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White)
                                .navigationBarsPadding(),
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                item(key = "landmark_hero") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(220.dp)
                                            .background(Color(0xFF111111)),
                                    ) {
                                        if (!landmarkInfo.imageUrl.isNullOrBlank() && !landmarkImageFailed) {
                                            AsyncImage(
                                                model = landmarkInfo.imageUrl,
                                                contentDescription = landmarkInfo.landmarkName.ifBlank { "$serverName landmark" },
                                                contentScale = ContentScale.Crop,
                                                onError = { landmarkImageFailed = true },
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = listOf(
                                                                Color.Black.copy(alpha = 0.28f),
                                                                Color.Transparent,
                                                                Color.Black.copy(alpha = 0.72f),
                                                            ),
                                                        ),
                                                    ),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.linearGradient(
                                                            colors = listOf(Color(0xFF0A0A0A), Color(0xFF262626)),
                                                        ),
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Public,
                                                        contentDescription = null,
                                                        tint = Color.White.copy(alpha = 0.85f),
                                                        modifier = Modifier.size(48.dp),
                                                    )
                                                    Text(
                                                        text = serverName.uppercase(),
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            letterSpacing = 1.6.sp,
                                                        ),
                                                        color = Color.White,
                                                    )
                                                }
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .padding(top = 10.dp)
                                                .width(42.dp)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(Color.White.copy(alpha = 0.78f)),
                                        )

                                        IconButton(
                                            onClick = { showServerInfoSheet = false },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .testTag("home_server_info_close_button"),
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.55f),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Close server details",
                                                    tint = Color.White,
                                                    modifier = Modifier
                                                        .padding(6.dp)
                                                        .size(18.dp),
                                                )
                                            }
                                        }

                                        if (landmarkInfo.landmarkName.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color.Black.copy(alpha = 0.65f),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(14.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.LocationOn,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        text = landmarkInfo.landmarkName,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                        ),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item(key = "country_identity") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFFF4F4F4),
                                            border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                                            modifier = Modifier.size(54.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                CountryIllustrationBadge(
                                                    countryCode = code,
                                                    size = 46.dp,
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "HOME SERVER",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.9.sp,
                                                ),
                                                color = Color(0xFF6B6B6B),
                                            )
                                            Text(
                                                text = serverName,
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 22.sp,
                                                ),
                                                color = Color(0xFF0F0F0F),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (homeCityName.isNotBlank()) {
                                                Text(
                                                    text = "Current City: $homeCityName",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color(0xFF525252),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0xFFF2F2F2),
                                            border = BorderStroke(1.dp, Color(0xFFE2E2E2)),
                                        ) {
                                            Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                MemberCountBadge(count = members, iconSize = 15.dp)
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = Color(0xFFEAEAEA), thickness = 1.dp)
                                }

                                item(key = "country_rules") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "Communication Rules & Etiquette",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp,
                                            ),
                                            color = Color(0xFF0F0F0F),
                                        )
                                        CountryRulesContent(rules = countryRules)
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0xFFEAEAEA), thickness = 1.dp)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White)
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = when {
                                        isProActive && proRemaining > 0 -> "Pro benefit: $proRemaining of 5 server switches remaining this week."
                                        isProActive -> "Pro weekly limit reached (5/5 switches used)."
                                        adsWatched >= 3 -> "Switch unlocked (3/3 ads watched). Tap Change Server below."
                                        else -> "Free accounts: watch 3 ads ($adsWatched/3 watched) or upgrade to Pro to switch."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = Color(0xFF525252),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        showServerInfoSheet = false
                                        onOpenChangeHomeServer()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF0F0F0F),
                                        contentColor = Color.White,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("home_change_server_button"),
                                ) {
                                    Text(
                                        text = "Change Server",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        showServerInfoSheet = false
                                        onOpenCityTravel()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFD4D4D4)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color(0xFF0F0F0F),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("home_change_city_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Change City",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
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
}

@Composable
private fun HomeLiveCityJourneyCard(
    journey: com.example.data.ActiveCityJourney,
    mono: com.example.ui.components.MonoPalette,
    onClick: () -> Unit,
    onArrived: () -> Unit,
) {
    val context = LocalContext.current
    var nowMs by remember(journey.id) { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    var triggeredEvent by remember(
        journey.id,
        journey.segmentStartTimeMs,
        journey.isStopped,
        journey.fuelAtSegmentStartPct,
    ) {
        mutableStateOf(false)
    }

    LaunchedEffect(
        journey.id,
        journey.segmentStartTimeMs,
        journey.isStopped,
        journey.fuelAtSegmentStartPct,
        journey.isReturning,
    ) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMs = current
            val s = journey.computeSnapshot(current)
            if ((s.hasArrived || (s.hasRunOutOfFuel && !journey.isStopped)) && !triggeredEvent) {
                triggeredEvent = true
                onArrived()
            }
            if (s.hasArrived || journey.isStopped) break
            delay(1_000L)
        }
    }

    val snap = remember(journey, nowMs) { journey.computeSnapshot(nowMs) }
    val isMoving = snap.status == com.example.data.JourneyStatus.TRAVELLING ||
        snap.status == com.example.data.JourneyStatus.RETURNING

    val infiniteTransition = rememberInfiniteTransition(label = "home_car_highway")
    val roadPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "road_phase",
    )
    val carBob by infiniteTransition.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "car_bob",
    )

    val statusLabel = when (snap.status) {
        com.example.data.JourneyStatus.TRAVELLING -> "Travelling"
        com.example.data.JourneyStatus.RETURNING -> "Returning"
        com.example.data.JourneyStatus.STOPPED -> "Stopped"
        com.example.data.JourneyStatus.OUT_OF_FUEL -> "Out of Fuel"
        com.example.data.JourneyStatus.ARRIVED -> "Arrived"
    }
    val statusBg = when (snap.status) {
        com.example.data.JourneyStatus.OUT_OF_FUEL -> Color(0xFFDC2626)
        com.example.data.JourneyStatus.ARRIVED -> Color(0xFF16A34A)
        com.example.data.JourneyStatus.STOPPED -> mono.pill
        else -> mono.accentBg
    }
    val statusFg = when (snap.status) {
        com.example.data.JourneyStatus.OUT_OF_FUEL -> Color.White
        com.example.data.JourneyStatus.ARRIVED -> Color.White
        com.example.data.JourneyStatus.STOPPED -> mono.ink
        else -> mono.accentFg
    }
    val remText = when (snap.status) {
        com.example.data.JourneyStatus.ARRIVED -> "Arriving..."
        com.example.data.JourneyStatus.OUT_OF_FUEL -> "Out of fuel • Tap to refuel"
        com.example.data.JourneyStatus.STOPPED -> "Paused • Tap to continue"
        else -> "${com.example.data.CityTravelCatalog.formatDurationHuman(snap.remainingMs)} left"
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = mono.card,
        border = BorderStroke(1.dp, if (snap.status == com.example.data.JourneyStatus.OUT_OF_FUEL) Color(0xFFDC2626).copy(alpha = 0.5f) else mono.divider),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClick() }
            .testTag("home_live_city_journey_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row: Route, Car name & Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${journey.fromCity} → ${journey.toCity}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${journey.carName} • ${journey.cruisingSpeedKmh} km/h",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(50), color = statusBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (snap.status == com.example.data.JourneyStatus.OUT_OF_FUEL) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = statusFg, modifier = Modifier.size(13.dp))
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = statusFg,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // Animated Highway Strip with Actual Car Image
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF141416),
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    // Animated road dashes
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cy = size.height * 0.72f
                        drawLine(
                            color = Color.White.copy(alpha = 0.14f),
                            start = Offset(0f, size.height * 0.42f),
                            end = Offset(size.width, size.height * 0.42f),
                            strokeWidth = 2f,
                        )
                        val activeOffset = if (isMoving) roadPhase * 44f else 0f
                        drawLine(
                            color = Color.White.copy(alpha = 0.55f),
                            start = Offset(0f, cy),
                            end = Offset(size.width, cy),
                            strokeWidth = 4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 20f), activeOffset),
                        )
                    }

                    // Actual car image gliding cleanly over the lane
                    val bobPx = if (isMoving) carBob * 2.2f else 0f
                    coil.compose.SubcomposeAsyncImage(
                        model = coil.request.ImageRequest.Builder(context)
                            .data(journey.carImageUrl)
                            .crossfade(true)
                            .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                            .build(),
                        contentDescription = journey.carName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(width = 136.dp, height = 62.dp)
                            .graphicsLayer {
                                translationY = bobPx
                                if (journey.isReturning) {
                                    scaleX = -1f
                                }
                            },
                    )

                    // Percentage pill on right & warning if stopped/out of fuel on left
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = "${(snap.fraction * 100f).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }

                    if (snap.status == com.example.data.JourneyStatus.OUT_OF_FUEL) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFDC2626),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Out of fuel warning",
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(14.dp),
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { snap.fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (snap.status == com.example.data.JourneyStatus.OUT_OF_FUEL) Color(0xFFDC2626) else mono.ink,
                trackColor = mono.pill,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${String.format(java.util.Locale.US, "%.1f", snap.distanceTravelledKm)} / ${String.format(java.util.Locale.US, "%.1f", journey.totalDistanceKm)} km • Fuel ${String.format(java.util.Locale.US, "%.0f", snap.fuelRemainingPct)}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = mono.ink,
                )
                Text(
                    text = remText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (snap.status == com.example.data.JourneyStatus.OUT_OF_FUEL) Color(0xFFDC2626) else mono.muted,
                )
            }
        }
    }
}

private data class CalmQuoteItem(
    val category: String,
    val quote: String,
    val author: String,
)

private val SLEEP_GRATITUDE_QUOTES = listOf(
    CalmQuoteItem("GRATITUDE", "Gratitude turns the quiet end of today into tomorrow's gentlest strength.", "Evening Reflection"),
    CalmQuoteItem("SLEEP PEACE", "Rest is not falling behind; it is how your heart repairs for dawn.", "Smilesleep Journal"),
    CalmQuoteItem("NIGHT DUA", "In the stillness of the night, a whispered thank-you carries farther than any worry.", "Peaceful Heart"),
    CalmQuoteItem("MINDFULNESS", "Set down what you could not finish today. The night asks only for your breath.", "Calm Reminder"),
    CalmQuoteItem("GRATITUDE", "Count three soft blessings before closing your eyes—light for every dream.", "Bedtime Habit"),
    CalmQuoteItem("SLEEP SCIENCE", "A calm breathing rhythm invites your nervous system to unlock deep restorative rest.", "Rest Wisdom"),
    CalmQuoteItem("INNER CALM", "Peace comes the moment you trust the night to hold you.", "Midnight Thought"),
    CalmQuoteItem("GRATITUDE", "Thank your body for every step it carried you through today.", "Evening Ritual"),
    CalmQuoteItem("SPIRITUAL", "With every breath out, release fear; with every dawn, welcome mercy.", "Dawn Reflection"),
    CalmQuoteItem("SLEEP PEACE", "Silence is not empty—it is full of gentle answers waiting in stillness.", "Quiet Sanctuary"),
    CalmQuoteItem("MINDFULNESS", "Let softness replace hurry tonight. You deserve unhurried rest.", "Smilesleep Note"),
    CalmQuoteItem("GRATITUDE", "Even a rainy evening becomes warm when met with a thankful heart.", "Night Rain"),
    CalmQuoteItem("REST", "Sleep is the golden chain that ties health and peaceful clarity together.", "Thomas Dekker"),
    CalmQuoteItem("INNER CALM", "Leave tomorrow's questions for tomorrow's daylight.", "Bedtime Rule"),
    CalmQuoteItem("GRATITUDE", "A grateful heart sleeps lighter and wakes kinder.", "Calm Saying"),
    CalmQuoteItem("SLEEP PEACE", "Soften your shoulders, unclench your jaw, and let the night cradle your thoughts.", "Body Scan"),
    CalmQuoteItem("SPIRITUAL", "Before sleeping, forgive yourself and others so the heart enters night free.", "Heart Hygiene"),
    CalmQuoteItem("MINDFULNESS", "Notice the quiet rhythm of raindrops and match your breath to its peace.", "Rain Mantra"),
    CalmQuoteItem("GRATITUDE", "Small joys remembered at midnight become bright mornings.", "Daily Grace"),
    CalmQuoteItem("SLEEP PEACE", "The stars do not rush across the sky; move through tonight at their pace.", "Night Sky"),
    CalmQuoteItem("REST", "Deep rest is a gift you give to every person you will meet tomorrow.", "Gentle Wisdom"),
    CalmQuoteItem("GRATITUDE", "Say Alhamdulillah for safe shelter, quiet air, and another breath of life.", "Nightly Shukr"),
    CalmQuoteItem("MINDFULNESS", "Thoughts are passing clouds; your peace is the clear sky behind them.", "Calm Mind"),
    CalmQuoteItem("SLEEP PEACE", "Dim the noise, welcome the dark, and trust the sunrise to arrive on time.", "Fajr Hope"),
    CalmQuoteItem("GRATITUDE", "Celebrate even the tiniest victory you made today before drifting off.", "Evening Check-in"),
    CalmQuoteItem("INNER CALM", "Your value is never measured by how exhausted you are. Rest well.", "Kindness Note"),
    CalmQuoteItem("REST", "A peaceful night begins twenty minutes before your head meets the pillow.", "Sleep Craft"),
    CalmQuoteItem("GRATITUDE", "Water the garden of your soul with gratitude before sleep.", "Calm Harvest"),
    CalmQuoteItem("SPIRITUAL", "Guard your last five minutes awake with prayer, calm breath, and peace.", "Sacred Night"),
    CalmQuoteItem("SLEEP PEACE", "May tonight wash away heaviness and return you to dawn renewed.", "Sweet Dreams"),
)

@Composable
private fun SleepGratitudeQuotesBannerCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val mono = rememberMonoPalette()
    val dayIndex = remember {
        ((System.currentTimeMillis() / 86_400_000L) % SLEEP_GRATITUDE_QUOTES.size).toInt().coerceAtLeast(0)
    }
    var quoteIndex by remember { mutableIntStateOf(dayIndex) }
    val current = SLEEP_GRATITUDE_QUOTES[quoteIndex % SLEEP_GRATITUDE_QUOTES.size]

    val bgGradient = if (mono.isNight) {
        listOf(Color(0xFF151518), Color(0xFF1B1B20), Color(0xFF121215))
    } else {
        listOf(Color(0xFFF6F6F8), Color(0xFFF1F1F4), Color(0xFFFAFAFC))
    }
    val borderColor = mono.divider
    val quoteTextColor = mono.ink
    val authorTextColor = mono.muted
    val chipBg = if (mono.isNight) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
    val chipText = mono.ink
    val controlBg = mono.card
    val controlBorder = mono.divider
    val moonColor = mono.ink.copy(alpha = 0.10f)
    val cloudColor = mono.ink.copy(alpha = 0.04f)
    val starColor = mono.ink.copy(alpha = 0.18f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_quotes_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = bgGradient)),
        ) {
            // Soft illustrated Canvas sky backdrop (crescent moon, twinkling dots, gentle clouds)
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                // Soft decorative cloud hills at the bottom right
                drawCircle(
                    color = cloudColor,
                    radius = h * 0.42f,
                    center = Offset(w * 0.86f, h * 0.98f),
                )
                drawCircle(
                    color = cloudColor,
                    radius = h * 0.30f,
                    center = Offset(w * 0.72f, h * 1.02f),
                )
                drawCircle(
                    color = cloudColor,
                    radius = h * 0.26f,
                    center = Offset(w * 0.98f, h * 0.86f),
                )

                // Soft crescent moon upper right
                val moonRadius = (h * 0.20f).coerceIn(22f, 44f)
                val moonCenter = Offset(w - moonRadius * 1.75f, moonRadius * 1.45f)
                drawCircle(
                    color = moonColor,
                    radius = moonRadius,
                    center = moonCenter,
                )
                drawCircle(
                    color = bgGradient[1],
                    radius = moonRadius * 0.80f,
                    center = Offset(moonCenter.x + moonRadius * 0.36f, moonCenter.y - moonRadius * 0.22f),
                )

                // Subtle stars
                val starPoints = listOf(
                    Offset(w * 0.68f, h * 0.18f) to 4.5f,
                    Offset(w * 0.78f, h * 0.36f) to 3.2f,
                    Offset(w * 0.61f, h * 0.28f) to 2.6f,
                    Offset(w * 0.90f, h * 0.44f) to 3.6f,
                    Offset(w * 0.14f, h * 0.80f) to 2.5f,
                )
                starPoints.forEach { (pt, r) ->
                    drawCircle(color = starColor, radius = r, center = pt)
                }

                // Gentle horizon accent arc (monochrome — zero blue)
                drawArc(
                    color = mono.ink.copy(alpha = if (mono.isNight) 0.12f else 0.06f),
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(-w * 0.15f, h * 0.68f),
                    size = Size(w * 1.3f, h * 0.9f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = chipBg,
                        border = BorderStroke(1.dp, chipText.copy(alpha = 0.18f)),
                    ) {
                        Text(
                            text = current.category,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = chipText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = chipBg,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FormatQuote,
                                contentDescription = null,
                                tint = chipText,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = current,
                    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                    label = "quote_crossfade",
                ) { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "“${item.quote}”",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 24.sp,
                            ),
                            color = quoteTextColor,
                        )
                        Text(
                            text = "— ${item.author}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = authorTextColor,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = {
                                quoteIndex = (quoteIndex - 1 + SLEEP_GRATITUDE_QUOTES.size) % SLEEP_GRATITUDE_QUOTES.size
                            },
                            shape = CircleShape,
                            color = controlBg,
                            border = BorderStroke(1.dp, controlBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("quotes_prev_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous quote",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                quoteIndex = (quoteIndex + 1) % SLEEP_GRATITUDE_QUOTES.size
                            },
                            shape = CircleShape,
                            color = controlBg,
                            border = BorderStroke(1.dp, controlBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("quotes_next_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next quote",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "“${current.quote}” — ${current.author}\n\nShared from Smilesleep",
                                )
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(shareIntent, "Share quote")
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = mono.accentBg,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quotes_share_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share quote",
                                tint = mono.accentFg,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Share",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = mono.accentFg,
                            )
                        }
                    }
                }
            }
        }
    }
}
