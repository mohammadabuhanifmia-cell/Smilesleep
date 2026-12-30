package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaUserProfile
import com.example.data.DreamGuardStats
import com.example.data.guardianRankTitle
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils
import com.example.util.LocalWeatherSnapshot
import com.example.util.SperxPricingHelper

@Composable
fun SmilesleepRightDrawer(
    visible: Boolean,
    displayName: String,
    arenaProfile: ArenaUserProfile?,
    cosmetics: List<ArenaCosmeticItem>,
    dreamGuardStats: DreamGuardStats,
    isProActive: Boolean,
    todaySleepMinutes: Int = 0,
    todayScreenTimeMillis: Long = 0L,
    sperxBalance: Long = 0L,
    avgSleepMinutes: Int = 0,
    themeMode: ThemeMode,
    weather: LocalWeatherSnapshot? = null,
    weatherLoading: Boolean = false,
    hasLocationPermission: Boolean = false,
    homeWeatherAnimationEnabled: Boolean = true,
    onToggleHomeWeatherAnimation: (Boolean) -> Unit = {},
    onRequestLocationPermission: () -> Unit = {},
    onRefreshWeather: () -> Unit = {},
    onSelectTheme: (ThemeMode) -> Unit,
    onOpenSleepMode: () -> Unit = {},
    onOpenDreamGuard: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenNightlyReads: () -> Unit,
    onOpenPrayerAdhan: () -> Unit,
    onOpenSleepAnalytics: () -> Unit = {},
    onOpenScreenTime: () -> Unit = {},
    onOpenSkyLanterns: () -> Unit = {},
    onOpenExploreHub: () -> Unit = {},
    onOpenCredits: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isNight = SmileTheme.colors.isNight
    val bg = if (isNight) Color(0xFF0B0B0D) else Color(0xFFFFFFFF)
    val card = if (isNight) Color(0xFF151518) else Color(0xFFFFFFFF)
    val pill = if (isNight) Color(0xFF202024) else Color(0xFFF3F3F5)
    val ink = if (isNight) Color(0xFFFFFFFF) else Color(0xFF0F0F12)
    val muted = if (isNight) Color(0xFF9E9EA6) else Color(0xFF6B6B73)
    val divider = if (isNight) Color(0xFF28282D) else Color(0xFFE6E6EA)
    val accentBg = if (isNight) Color(0xFFFFFFFF) else Color(0xFF0F0F12)
    val accentFg = if (isNight) Color(0xFF0B0B0D) else Color(0xFFFFFFFF)

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen sliding menu from the right in pure monochrome white & black
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = bg,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("right_nav_drawer"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Clean Header Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Menu",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = ink,
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("right_drawer_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close menu",
                                tint = ink,
                            )
                        }
                    }

                    // Minimalist Monochrome Profile Card (NO blue!)
                    val resolvedDecoration = remember(arenaProfile, cosmetics) {
                        arenaProfile?.let {
                            CosmeticMediaSupport.resolveCosmeticSource(
                                it.avatarDecorationId,
                                it.avatarDecorationUrl,
                                cosmetics,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = card,
                        border = BorderStroke(1.dp, divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                ArenaAvatar(
                                    displayName = arenaProfile?.displayName ?: displayName,
                                    avatarBase64 = arenaProfile?.avatarBase64,
                                    isPro = arenaProfile?.isPro == true || isProActive,
                                    ringStyleId = arenaProfile?.proRingStyle ?: "classic",
                                    animStyleId = arenaProfile?.proAnimStyle ?: "none",
                                    decorationUrl = resolvedDecoration,
                                    size = 54.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = arenaProfile?.displayName ?: displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = arenaProfile?.handle?.takeIf { it.isNotBlank() }?.let { "@$it" }
                                            ?: guardianRankTitle(dreamGuardStats.guardianLevel),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (arenaProfile?.isPro == true || isProActive) {
                                    ProSvgBadge(height = 18.dp)
                                }
                            }

                            HorizontalDivider(color = divider)

                            // Clean 3-stat monochrome summary: Today Sleep, Screen Time, Sperx
                            val screenTimeLabel = remember(todayScreenTimeMillis) {
                                if (todayScreenTimeMillis <= 0L) {
                                    "—"
                                } else {
                                    val mins = (todayScreenTimeMillis / 60_000L).toInt().coerceAtLeast(1)
                                    FormatUtils.formatMinutesReadable(mins)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DrawerStatColumn(
                                    label = "Today Sleep",
                                    value = if (todaySleepMinutes > 0) FormatUtils.formatMinutesReadable(todaySleepMinutes) else "—",
                                    ink = ink,
                                    muted = muted,
                                    modifier = Modifier.weight(1f),
                                )
                                DrawerStatColumn(
                                    label = "Screen Time",
                                    value = screenTimeLabel,
                                    ink = ink,
                                    muted = muted,
                                    modifier = Modifier.weight(1f),
                                )
                                DrawerStatColumn(
                                    label = "Sperx",
                                    value = SperxPricingHelper.formatSperx(sperxBalance),
                                    ink = ink,
                                    muted = muted,
                                    leadingIconRes = R.drawable.ic_sperx_coin,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = pill,
                                    border = BorderStroke(1.dp, divider),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            onDismiss()
                                            onOpenSleepAnalytics()
                                        }
                                        .testTag("drawer_sleep_analytics_btn"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoGraph,
                                            contentDescription = "Open Sleep Analytics",
                                            tint = ink,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Sleep Analytics",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = pill,
                                    border = BorderStroke(1.dp, divider),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            onDismiss()
                                            onOpenScreenTime()
                                        }
                                        .testTag("drawer_screen_time_btn"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        coil.compose.AsyncImage(
                                            model = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqXSQr6Q2R3xJz4R7NAQf6wiCevdoKshnaVIFg",
                                            contentDescription = "Open Screen Time Tracker",
                                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Screen Time",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Standard Monochrome Card: Dream Guard
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = card,
                        border = BorderStroke(1.dp, divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                onDismiss()
                                onOpenDreamGuard()
                            }
                            .testTag("drawer_item_dream_guard"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pill),
                                contentAlignment = Alignment.Center,
                            ) {
                                CachedLogoImage(
                                    url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqmhVakyiOknezFduUQawPLNtb0C6J5fRAqimp",
                                    contentDescription = "Dream Guard game",
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dream Guard",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ink,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "Play, earn coins & withdraw Sperx",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = pill,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.SportsEsports,
                                        contentDescription = null,
                                        tint = ink,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Clean Destination List
                    Text(
                        text = "PAGES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = muted,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                    )

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = card,
                        border = BorderStroke(1.dp, divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            DrawerMenuRow(
                                title = "Explore Hub",
                                subtitle = "Offline Assistant & WisdomHub",
                                ink = ink,
                                muted = muted,
                                leadingContent = {
                                    CachedLogoImage(
                                        url = com.example.claw.EXPLORE_HUB_DRAWER_ICON_URL,
                                        contentDescription = "Explore Hub",
                                        shape = CircleShape,
                                        modifier = Modifier.size(34.dp),
                                    )
                                },
                                testTag = "nav_menu_explore_hub",
                                onClick = {
                                    onDismiss()
                                    onOpenExploreHub()
                                },
                            )
                            HorizontalDivider(color = divider, modifier = Modifier.padding(horizontal = 16.dp))
                            DrawerMenuRow(
                                title = "Sleep Mode",
                                subtitle = "Bedtime ritual & dim mode",
                                ink = ink,
                                muted = muted,
                                leadingContent = {
                                    AsyncImage(
                                        model = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq5X68WOTRAUYQn3NjteXk5DLO9f7v6Icpihlz",
                                        contentDescription = "Sleep Mode",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(34.dp).clip(CircleShape),
                                    )
                                },
                                testTag = "nav_menu_sleep_mode",
                                onClick = {
                                    onDismiss()
                                    onOpenSleepMode()
                                },
                            )
                            HorizontalDivider(color = divider, modifier = Modifier.padding(horizontal = 16.dp))
                            DrawerMenuRow(
                                title = "Smilesleep AI",
                                subtitle = "Sleep agent & scheduled notices",
                                ink = ink,
                                muted = muted,
                                leadingContent = {
                                    CachedLogoImage(
                                        url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq3LoTRYlVzxfFWgkiHjIBqZXU6clO85yCtuAa",
                                        contentDescription = "Smilesleep AI",
                                        shape = CircleShape,
                                        modifier = Modifier.size(34.dp),
                                    )
                                },
                                testTag = "nav_menu_ai",
                                onClick = {
                                    onDismiss()
                                    onOpenAi()
                                },
                            )
                            HorizontalDivider(color = divider, modifier = Modifier.padding(horizontal = 16.dp))
                            DrawerMenuRow(
                                title = "Nightly Reads",
                                subtitle = "Calm stories & guides",
                                ink = ink,
                                muted = muted,
                                leadingContent = {
                                    CachedLogoImage(
                                        url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqbKg0M5rgIYXwRCu39mrqzvDc2GH4TPMJS8al",
                                        contentDescription = "Nightly Reads",
                                        shape = CircleShape,
                                        modifier = Modifier.size(34.dp),
                                    )
                                },
                                testTag = "nav_menu_nightly",
                                onClick = {
                                    onDismiss()
                                    onOpenNightlyReads()
                                },
                            )
                            HorizontalDivider(color = divider, modifier = Modifier.padding(horizontal = 16.dp))
                            DrawerMenuRow(
                                title = "Prayer & Adhan",
                                subtitle = "Salah times & Adhan alarm",
                                ink = ink,
                                muted = muted,
                                leadingContent = {
                                    CachedLogoImage(
                                        url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq3jUxXAlVzxfFWgkiHjIBqZXU6clO85yCtuAa",
                                        contentDescription = "Prayer & Adhan",
                                        shape = CircleShape,
                                        modifier = Modifier.size(34.dp),
                                    )
                                },
                                testTag = "nav_menu_prayer",
                                onClick = {
                                    onDismiss()
                                    onOpenPrayerAdhan()
                                },
                            )
                            HorizontalDivider(color = divider, modifier = Modifier.padding(horizontal = 16.dp))
                            DrawerMenuRow(
                                title = "Sky Lanterns",
                                subtitle = "Release thoughts & gratitude",
                                ink = ink,
                                muted = muted,
                                leadingContent = {
                                    CachedLogoImage(
                                        url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqTNAyA8OK6rA3Vtv4Q8Hdjb0qeEpwNPfFRxzC",
                                        contentDescription = "Sky Lanterns",
                                        shape = CircleShape,
                                        modifier = Modifier.size(34.dp),
                                    )
                                },
                                testTag = "nav_menu_sky_lanterns",
                                onClick = {
                                    onDismiss()
                                    onOpenSkyLanterns()
                                },
                            )
                            HorizontalDivider(color = divider, modifier = Modifier.padding(horizontal = 16.dp))
                            DrawerMenuRow(
                                title = "Credits & Creator",
                                subtitle = "About Smilesleep",
                                ink = ink,
                                muted = muted,
                                leadingContent = {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(pill),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = ink,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                },
                                testTag = "nav_menu_credits",
                                onClick = {
                                    onDismiss()
                                    onOpenCredits()
                                },
                            )
                        }
                    }

                    // Monochrome Theme Switcher
                    Text(
                        text = "APPEARANCE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = muted,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Surface(
                        shape = CircleShape,
                        color = pill,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            MonoThemeChip("Day", Icons.Rounded.LightMode, themeMode == ThemeMode.LIGHT, accentBg, accentFg, muted, { onSelectTheme(ThemeMode.LIGHT) }, Modifier.weight(1f))
                            MonoThemeChip("Night", Icons.Rounded.DarkMode, themeMode == ThemeMode.DIM_NIGHT, accentBg, accentFg, muted, { onSelectTheme(ThemeMode.DIM_NIGHT) }, Modifier.weight(1f))
                            MonoThemeChip("Auto", Icons.Rounded.Bedtime, themeMode == ThemeMode.SYSTEM, accentBg, accentFg, muted, { onSelectTheme(ThemeMode.SYSTEM) }, Modifier.weight(1f))
                        }
                    }

                    DrawerWeatherCard(
                        weather = weather,
                        isLoading = weatherLoading,
                        hasLocationPermission = hasLocationPermission,
                        homeWeatherAnimationEnabled = homeWeatherAnimationEnabled,
                        onToggleHomeWeatherAnimation = onToggleHomeWeatherAnimation,
                        onRequestLocationPermission = onRequestLocationPermission,
                        onRefresh = onRefreshWeather,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun DrawerStatColumn(
    label: String,
    value: String,
    ink: Color,
    muted: Color,
    leadingIconRes: Int? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (leadingIconRes != null) {
                Image(
                    painter = painterResource(id = leadingIconRes),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = ink,
                maxLines = 1,
                softWrap = false,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = muted,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun DrawerMenuRow(
    title: String,
    subtitle: String,
    ink: Color,
    muted: Color,
    leadingContent: @Composable () -> Unit,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leadingContent()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun MonoThemeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentBg: Color,
    accentFg: Color,
    muted: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = if (selected) accentBg else Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accentFg else muted,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) accentFg else muted,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
