package com.example.ui.components

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.ads.RewardedAdManager
import com.example.ui.theme.SmileTheme
import com.example.util.CountryCatalog
import com.example.util.CountryEntry
import kotlinx.coroutines.delay
import java.util.Locale

private const val URL_SERVER_WALLPAPER =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqx0oXNYChDGXkdZWhfYC5gvsIyuQJOteT7SFj"
private const val URL_SERVER_HEADER_ICON =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqURIpSF68nQN0Wyb3qMXmkhlREw7iS4IH8FsZ"
private const val URL_SERVER_STATUS_CLUSTER_GIF =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq0xgGFlCnd5jorZ9esaYGluc4JEPVk8Btf0q6"
private const val URL_SERVER_CELEBRATION_GIF =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqLiSPJ2ogT7Me34H1vPOVAjoqmRfywcDtCdNI"
private const val URL_SERVER_PLACE_FOUND_GIF =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqonaNTnyDI9gpPCKZY2vnb3oVdhOiW7LmEeGQ"
private const val URL_SERVER_PLANE_GIF =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq8I9DpMMX3JHnGuyUwQ91lBfoW5vit0a2eYRm"

private val FEATURED_OPEN_COUNTRIES = listOf(
    "EG" to "Egypt",
    "DE" to "Germany",
    "RU" to "Russia",
    "FR" to "France",
    "IT" to "Italy",
)

@Composable
fun HomeServerOnboardingModal(
    isMandatory: Boolean,
    currentHomeCode: String,
    preferredCountryCode: String,
    countryMemberCounts: Map<String, Int>,
    isProActive: Boolean,
    adsWatchedCount: Int = 0,
    weeklySwitchesUsed: Int = 0,
    onWatchAdForSwitch: (onUpdated: (Int) -> Unit) -> Unit = {},
    onOpenProUpgrade: () -> Unit = {},
    onConfirmServer: (countryCode: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onCompleted: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    // Non-skippable during mandatory onboarding (new AND existing accounts without a server)
    BackHandler(enabled = true) {
        if (!isMandatory) onDismiss()
    }

    val allCountries = remember(context) { CountryCatalog.all(context) }
    val defaultLocalCode = remember(currentHomeCode, preferredCountryCode, allCountries) {
        val candidates = listOf(
            currentHomeCode.uppercase(Locale.US),
            preferredCountryCode.uppercase(Locale.US),
            Locale.getDefault().country.uppercase(Locale.US),
        ).map { if (it == "UK") "GB" else it }
        candidates.firstOrNull { code ->
            code.isNotBlank() && allCountries.any { it.code.equals(code, ignoreCase = true) }
        } ?: allCountries.firstOrNull()?.code ?: "BD"
    }

    var selectedCode by remember(defaultLocalCode) { mutableStateOf(defaultLocalCode) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf("All") }
    var stage by remember { mutableIntStateOf(0) } // 0=Picker, 1=Celebration, 2=PlaceFound, 3=Plane, 4=EyeOpenReveal
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isLoadingAd by remember { mutableStateOf(false) }
    var localAdsWatched by remember(adsWatchedCount) { mutableIntStateOf(adsWatchedCount.coerceIn(0, 3)) }

    val selectedEntry = remember(selectedCode, allCountries) {
        allCountries.firstOrNull { it.code.equals(selectedCode, ignoreCase = true) }
    }
    val selectedDisplayName = remember(selectedCode, selectedEntry, context) {
        selectedEntry?.name ?: CountryCatalog.nameForCode(selectedCode, context)
    }
    val selectedMemberCount = countryMemberCounts[selectedCode.uppercase(Locale.US)] ?: 0

    val pendingComingSoon = remember(allCountries) {
        FEATURED_OPEN_COUNTRIES.filter { (code, _) ->
            allCountries.none { it.code.equals(code, ignoreCase = true) }
        }.map { it.second }
    }

    val filteredCountries: List<CountryEntry> = remember(
        allCountries,
        searchQuery,
        selectedRegion,
        selectedCode,
        defaultLocalCode,
        countryMemberCounts,
    ) {
        CountryCatalog.smartSearch(
            countries = allCountries,
            query = searchQuery,
            regionFilter = selectedRegion,
            priorityCodes = listOf(selectedCode, defaultLocalCode).distinct(),
            memberCounts = countryMemberCounts,
        )
    }

    val isSameAsCurrent = !isMandatory &&
        currentHomeCode.isNotBlank() &&
        currentHomeCode.equals(selectedCode, ignoreCase = true)
    val isSwitchingDifferent = !isMandatory &&
        currentHomeCode.isNotBlank() &&
        !currentHomeCode.equals(selectedCode, ignoreCase = true)
    val needsAdsForSwitch = isSwitchingDifferent && !isProActive && localAdsWatched < 3
    val proWeeklyLimitReached = isSwitchingDifferent && isProActive && weeklySwitchesUsed >= 5
    val proNeedsAds = proWeeklyLimitReached && localAdsWatched < 3

    // Gentle pulse animation for default local selected country flag badge
    val pulseTransition = rememberInfiniteTransition(label = "local_country_pulse")
    val flagPulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "flag_pulse_scale",
    )

    // Prefetch confirmation GIFs & wallpaper so every step plays smoothly without delay
    LaunchedEffect(Unit) {
        CountryCatalog.ensureLoaded(context)
        CosmeticMediaSupport.fetchRawFile(context, URL_SERVER_STATUS_CLUSTER_GIF)
        CosmeticMediaSupport.fetchRawFile(context, URL_SERVER_CELEBRATION_GIF)
        CosmeticMediaSupport.fetchRawFile(context, URL_SERVER_PLACE_FOUND_GIF)
        CosmeticMediaSupport.fetchRawFile(context, URL_SERVER_PLANE_GIF)
        if (!isMandatory && !isProActive) {
            RewardedAdManager.preloadRewardedAd(context)
        }
    }

    val celebrationRiseAnim = remember { Animatable(0f) }
    val eyeOpenAnim = remember { Animatable(0f) }

    LaunchedEffect(stage) {
        when (stage) {
            1 -> {
                // Step 3: Transparent celebration rises from bottom & scales large
                celebrationRiseAnim.snapTo(0f)
                celebrationRiseAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
                )
                delay(550L)
                stage = 2
            }
            2 -> {
                // Step 4: Centered one-shot "Place found" GIF + "You are in [country]"
                delay(2400L)
                stage = 3
            }
            3 -> {
                // Step 5: Full-screen square-adapted Plane GIF + "Taking you to your home"
                delay(2700L)
                stage = 4
            }
            4 -> {
                // Step 6: Brief pause then smooth eye-opening reveal into the live main page
                delay(250L)
                eyeOpenAnim.snapTo(0f)
                eyeOpenAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
                )
                onCompleted()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (stage == 4) Color.Transparent else MaterialTheme.colorScheme.background,
            )
            .testTag("home_server_onboarding_modal"),
    ) {
        when (stage) {
            0 -> {
                // Full-bleed portrait wallpaper spanning 100% behind the picker
                Box(modifier = Modifier.fillMaxSize()) {
                    SubcomposeAsyncImage(
                        model = remember(context) {
                            ImageRequest.Builder(context)
                                .data(URL_SERVER_WALLPAPER)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .crossfade(220)
                                .build()
                        },
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Translucent vertical scrim for crisp contrast in both Day and Night modes
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    if (smile.isNight) {
                                        listOf(
                                            Color(0xC8071120),
                                            Color(0xB40C1A31),
                                            Color(0xE0071120),
                                        )
                                    } else {
                                        listOf(
                                            Color(0xCCF4F8FF),
                                            Color(0xBAEEF5FF),
                                            Color(0xDCF8FAFC),
                                        )
                                    },
                                ),
                            ),
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .widthIn(max = 600.dp)
                            .align(Alignment.Center),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CachedLogoImage(
                                url = URL_SERVER_HEADER_ICON,
                                contentDescription = "Home Server",
                                shape = CircleShape,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isMandatory) "Choose Your Home" else "Switch Home Server",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (!isMandatory) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("home_server_close_btn"),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close server picker")
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item(key = "hero_intro") {
                                Surface(
                                    shape = RoundedCornerShape(26.dp),
                                    color = smile.cardSurface.copy(alpha = 0.93f),
                                    border = BorderStroke(1.dp, smile.divider),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .background(
                                                Brush.verticalGradient(
                                                    if (smile.isNight) {
                                                        listOf(Color(0xEE102442), Color(0xEE0C1A31))
                                                    } else {
                                                        listOf(Color(0xEEF0F7FF), Color(0xF5FFFFFF))
                                                    },
                                                ),
                                            )
                                            .padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        // Step 1 headline
                                        Text(
                                            text = "Before you enjoy the experience, choose the home where you will stay!",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                lineHeight = 27.sp,
                                                letterSpacing = (-0.2).sp,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )

                                        // Looped country celebration GIF BESIDE the famous-countries status text
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(22.dp),
                                                color = if (smile.isNight) Color(0xFF163156) else Color(0xFFE0F0FF),
                                                border = BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
                                                modifier = Modifier.size(104.dp),
                                            ) {
                                                AnimatedCosmeticImage(
                                                    source = URL_SERVER_STATUS_CLUSTER_GIF,
                                                    contentDescription = "World countries opening",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(22.dp)),
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = if (pendingComingSoon.isNotEmpty()) {
                                                        "Some famous countries will open soon"
                                                    } else {
                                                        "All famous countries are now open!"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        lineHeight = 20.sp,
                                                    ),
                                                    color = if (pendingComingSoon.isNotEmpty()) primary else smile.successIcon,
                                                )
                                                Text(
                                                    text = if (pendingComingSoon.isNotEmpty()) {
                                                        pendingComingSoon.joinToString(" • ")
                                                    } else {
                                                        "Egypt, Germany, Russia, France, and Italy are ready to join."
                                                    },
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    FEATURED_OPEN_COUNTRIES.forEach { (cc, _) ->
                                                        CountryIllustrationBadge(countryCode = cc, size = 21.dp)
                                                    }
                                                }
                                            }
                                        }

                                        // Clean integrated selected home bar
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = if (smile.isNight) Color(0xFF173154) else Color.White,
                                            border = BorderStroke(1.2.dp, primary.copy(alpha = 0.28f)),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier.graphicsLayer {
                                                        scaleX = flagPulseScale
                                                        scaleY = flagPulseScale
                                                    },
                                                ) {
                                                    CountryIllustrationBadge(
                                                        countryCode = selectedCode,
                                                        size = 40.dp,
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = selectedDisplayName,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = when {
                                                            isSameAsCurrent -> "Your current active home server"
                                                            selectedCode.equals(defaultLocalCode, ignoreCase = true) && isMandatory ->
                                                                "Your local country (selected by default)"
                                                            else -> "Selected home server"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = primary,
                                                    )
                                                }
                                                MemberCountBadge(
                                                    count = selectedMemberCount,
                                                    textColor = primary,
                                                    iconSize = 18.dp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "smart_search_and_regions") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        placeholder = {
                                            Text(
                                                text = "Search country, code (e.g. EG, DE, BD) or alias...",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Search,
                                                contentDescription = "Search countries",
                                                tint = primary,
                                            )
                                        },
                                        trailingIcon = {
                                            if (searchQuery.isNotBlank()) {
                                                IconButton(onClick = { searchQuery = "" }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Clear,
                                                        contentDescription = "Clear country search",
                                                    )
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = smile.cardSurface.copy(alpha = 0.95f),
                                            unfocusedContainerColor = smile.cardSurface.copy(alpha = 0.92f),
                                            focusedBorderColor = primary,
                                            unfocusedBorderColor = smile.divider,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("home_server_search_input"),
                                    )

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(horizontal = 2.dp),
                                    ) {
                                        items(CountryCatalog.regionFilters, key = { it }) { region ->
                                            val chosen = selectedRegion.equals(region, ignoreCase = true)
                                            FilterChip(
                                                selected = chosen,
                                                onClick = { selectedRegion = region },
                                                label = {
                                                    Text(
                                                        text = region,
                                                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                                        maxLines = 1,
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = smile.cardSurface.copy(alpha = 0.90f),
                                                    selectedContainerColor = primary,
                                                    selectedLabelColor = Color.White,
                                                ),
                                                modifier = Modifier.testTag("home_server_region_${region.lowercase(Locale.US).replace(" ", "_")}"),
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "section_label") {
                                Text(
                                    text = "AVAILABLE HOME SERVERS (${filteredCountries.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                                )
                            }

                            if (filteredCountries.isEmpty()) {
                                item(key = "empty_search_countries") {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = smile.cardSurface.copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, smile.divider),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "No countries matched \"$searchQuery\"",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            )
                                            TextButton(
                                                onClick = {
                                                    searchQuery = ""
                                                    selectedRegion = "All"
                                                },
                                            ) {
                                                Text("Show all ${allCountries.size} countries", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(filteredCountries, key = { it.code }) { entry ->
                                    val code = entry.code
                                    val isSelected = selectedCode.equals(code, ignoreCase = true)
                                    val isDefaultLocal = code.equals(defaultLocalCode, ignoreCase = true)
                                    val memberCount = countryMemberCounts[code.uppercase(Locale.US)] ?: 0
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (isSelected) smile.blueSoft.copy(alpha = 0.96f) else smile.cardSurface.copy(alpha = 0.94f),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.6.dp else 0.9.dp,
                                            color = if (isSelected) primary else smile.divider,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable {
                                                selectedCode = code
                                                errorMsg = null
                                            }
                                            .testTag("home_server_option_${code.lowercase(Locale.US)}"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = if (isSelected) {
                                                    Modifier.graphicsLayer {
                                                        scaleX = flagPulseScale
                                                        scaleY = flagPulseScale
                                                    }
                                                } else {
                                                    Modifier
                                                },
                                            ) {
                                                CountryIllustrationBadge(
                                                    countryCode = code,
                                                    size = 42.dp,
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = entry.name,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false),
                                                    )
                                                    if (isDefaultLocal && isMandatory) {
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = smile.successSoft,
                                                        ) {
                                                            Text(
                                                                text = "Local",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = smile.successIcon,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                    } else if (!isMandatory && currentHomeCode.equals(code, ignoreCase = true)) {
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = primary.copy(alpha = 0.14f),
                                                        ) {
                                                            Text(
                                                                text = "Current",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = primary,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    MemberCountBadge(count = memberCount)
                                                    Text(
                                                        text = "• ${entry.region}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = if (isSelected) "Selected home" else "Select country",
                                                tint = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                modifier = Modifier.size(26.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Sticky bottom confirm footer + Part 5 ad/Pro switch limits
                        Surface(
                            color = smile.cardSurface.copy(alpha = 0.97f),
                            shadowElevation = 6.dp,
                            border = BorderStroke(0.8.dp, smile.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!errorMsg.isNullOrBlank()) {
                                    Text(
                                        text = errorMsg!!,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = smile.coralIcon,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                if (!isMandatory && isSwitchingDifferent) {
                                    if (isProActive && !proWeeklyLimitReached) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = smile.successSoft,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = "Pro switches used this week: $weeklySwitchesUsed / 5",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = smile.successIcon,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    } else {
                                        // Free users AND Pro users who used all 5 weekly switches: watch 3 ads to switch
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (localAdsWatched >= 3) smile.successSoft else smile.amberSoft,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = when {
                                                    localAdsWatched >= 3 ->
                                                        "Unlocked! (3/3 ads watched) — Tap below to switch."
                                                    proWeeklyLimitReached ->
                                                        "All 5 weekly Pro switches used • Watch 3 ads ($localAdsWatched/3) to switch now."
                                                    else ->
                                                        "Watch 3 ads ($localAdsWatched/3 watched) or become Pro to switch servers."
                                                },
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (localAdsWatched >= 3) smile.successIcon else smile.amberIcon,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                        if (localAdsWatched < 3) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Button(
                                                    onClick = {
                                                        if (activity == null) {
                                                            errorMsg = "Ads are unavailable right now. Please try again."
                                                            return@Button
                                                        }
                                                        errorMsg = null
                                                        RewardedAdManager.loadAndShowRewardedAd(
                                                            activity = activity,
                                                            onLoadingChanged = { isLoadingAd = it },
                                                            onRewardEarned = {
                                                                onWatchAdForSwitch { updatedCount ->
                                                                    localAdsWatched = updatedCount
                                                                }
                                                            },
                                                            onMessage = { msg -> errorMsg = msg },
                                                        )
                                                    },
                                                    enabled = !isLoadingAd,
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("home_server_watch_ad_btn"),
                                                ) {
                                                    if (isLoadingAd) {
                                                        CircularProgressIndicator(
                                                            color = Color.White,
                                                            strokeWidth = 2.dp,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Rounded.PlayCircle,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = "Watch Ad ($localAdsWatched/3)",
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                        )
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = onOpenProUpgrade,
                                                    shape = RoundedCornerShape(50),
                                                    border = BorderStroke(1.2.dp, primary),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primary),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("home_server_go_pro_btn"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.WorkspacePremium,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Pro", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                                }
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        errorMsg = null
                                        if (isSameAsCurrent) {
                                            onConfirmServer(selectedCode) { _, _ -> }
                                            onDismiss()
                                            return@Button
                                        }
                                        onConfirmServer(selectedCode) { ok, msg ->
                                            if (ok) {
                                                if (msg == "SAME_SERVER") {
                                                    onDismiss()
                                                } else {
                                                    stage = 1
                                                }
                                            } else {
                                                errorMsg = msg
                                            }
                                        }
                                    },
                                    enabled = !needsAdsForSwitch && !proNeedsAds && !isLoadingAd,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("home_server_confirm_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isSameAsCurrent) {
                                            "Continue in $selectedDisplayName"
                                        } else {
                                            "Stay in $selectedDisplayName"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Step 3: Transparent celebration rises from the bottom and ends LARGE
                val rise = celebrationRiseAnim.value
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                if (smile.isNight) listOf(Color(0xFF071120), Color(0xFF102442))
                                else listOf(Color(0xFFE0F2FE), Color(0xFFF8FAFC)),
                            ),
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CountryIllustrationBadge(
                            countryCode = selectedCode,
                            size = 76.dp,
                        )
                        Text(
                            text = selectedDisplayName,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        MemberCountBadge(
                            count = selectedMemberCount,
                            textColor = primary,
                            iconSize = 18.dp,
                        )
                    }

                    // Transparent celebration animation rising from bottom to full visible large size
                    AnimatedCosmeticImage(
                        source = URL_SERVER_CELEBRATION_GIF,
                        contentDescription = "Celebration",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.85f)
                            .graphicsLayer {
                                translationY = (1f - rise) * 420f
                                val scale = 0.42f + (rise * 0.72f)
                                scaleX = scale
                                scaleY = scale
                                alpha = (0.25f + rise * 0.75f).coerceIn(0f, 1f)
                            },
                    )
                }
            }

            2 -> {
                // Step 4: Centered "Place found" GIF played ONE TIME ONLY (no loop)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                if (smile.isNight) listOf(Color(0xFF071120), Color(0xFF0F213B))
                                else listOf(Color(0xFFF0F9FF), Color(0xFFE0F2FE)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        OneShotGifPlayer(
                            url = URL_SERVER_PLACE_FOUND_GIF,
                            onFinished = { /* stage advances smoothly via LaunchedEffect */ },
                            contentDescription = "Place found",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(230.dp),
                        )
                        Text(
                            text = "You are in $selectedDisplayName",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        CountryIllustrationBadge(countryCode = selectedCode, size = 48.dp)
                    }
                }
            }

            3 -> {
                // Step 5: Full-screen plane animation intelligently adapting square GIF without bad crop/stretch
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF060E21)),
                    contentAlignment = Alignment.Center,
                ) {
                    // Ambient blurred full-bleed background fills vertical portrait space seamlessly
                    AnimatedCosmeticImage(
                        source = URL_SERVER_PLANE_GIF,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.42f,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(26.dp),
                    )
                    // Soft dark atmospheric scrim for high contrast text
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x99060E21),
                                        Color(0x440B1933),
                                        Color(0xCC060E21),
                                    ),
                                ),
                            ),
                    )
                    // Crisp, unstretched full square plane GIF centered across the width
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(22.dp),
                    ) {
                        OneShotGifPlayer(
                            url = URL_SERVER_PLANE_GIF,
                            onFinished = { /* stage advances via LaunchedEffect */ },
                            contentDescription = "Taking you to your home",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(28.dp)),
                        )
                        Text(
                            text = "Taking you to your home",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.2.sp,
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            4 -> {
                // Step 6: Smooth eye-opening reveal (top & bottom eyelids part smoothly to unveil main page)
                val open = eyeOpenAnim.value
                val shutterAlpha = (1f - open * 0.85f).coerceIn(0f, 1f)
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .fillMaxHeight((0.52f * (1f - open)).coerceIn(0f, 0.52f))
                            .graphicsLayer { alpha = shutterAlpha }
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF040914), Color(0xFF0A1429)),
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight((0.52f * (1f - open)).coerceIn(0f, 0.52f))
                            .graphicsLayer { alpha = shutterAlpha }
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF0A1429), Color(0xFF040914)),
                                ),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
fun HomeServerCheckingSkeletonOverlay() {
    val smile = SmileTheme.colors
    BackHandler(enabled = true) { /* Wait for server check */ }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("home_server_checking_skeleton"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ShimmerSkeletonBox(
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerSkeletonBox(
                        modifier = Modifier
                            .width(190.dp)
                            .height(22.dp),
                        shape = RoundedCornerShape(8.dp),
                    )
                    ShimmerSkeletonBox(
                        modifier = Modifier
                            .width(140.dp)
                            .height(14.dp),
                        shape = RoundedCornerShape(7.dp),
                    )
                }
            }

            Text(
                text = "Checking your server setup…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Featured country chips skeleton row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(4) {
                    ShimmerSkeletonBox(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp),
                        shape = RoundedCornerShape(999.dp),
                    )
                }
            }

            // Search bar skeleton
            ShimmerSkeletonBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            )

            // Server list rows skeleton
            repeat(6) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ShimmerSkeletonBox(
                            modifier = Modifier.size(38.dp),
                            shape = CircleShape,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ShimmerSkeletonBox(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(15.dp),
                                shape = RoundedCornerShape(6.dp),
                            )
                            ShimmerSkeletonBox(
                                modifier = Modifier
                                    .fillMaxWidth(0.35f)
                                    .height(11.dp),
                                shape = RoundedCornerShape(5.dp),
                            )
                        }
                        ShimmerSkeletonBox(
                            modifier = Modifier
                                .width(54.dp)
                                .height(24.dp),
                            shape = RoundedCornerShape(999.dp),
                        )
                    }
                }
            }
        }
    }
}

