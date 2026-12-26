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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.ShieldMoon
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

@Composable
fun SmilesleepRightDrawer(
    visible: Boolean,
    displayName: String,
    arenaProfile: ArenaUserProfile?,
    cosmetics: List<ArenaCosmeticItem>,
    dreamGuardStats: DreamGuardStats,
    isProActive: Boolean,
    todaySleepMinutes: Int = 0,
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
    onOpenSkyLanterns: () -> Unit = {},
    onOpenExploreHub: () -> Unit = {},
    onOpenCredits: () -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Dimmed backdrop scrim
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                    .testTag("right_drawer_scrim"),
            )
        }

        // Right-anchored sliding navigation drawer
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp),
                color = smile.cardSurface,
                shadowElevation = 14.dp,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 340.dp)
                    .testTag("right_nav_drawer"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Top bar inside drawer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "Smilesleep",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Explore tools & sanctuary",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("right_drawer_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close navigation drawer",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Mini Profile Header Card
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
                        shape = RoundedCornerShape(22.dp),
                        color = smile.mutedPill.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                ArenaAvatar(
                                    displayName = arenaProfile?.displayName ?: displayName,
                                    avatarBase64 = arenaProfile?.avatarBase64,
                                    isPro = arenaProfile?.isPro == true || isProActive,
                                    ringStyleId = arenaProfile?.proRingStyle ?: "classic",
                                    animStyleId = arenaProfile?.proAnimStyle ?: "none",
                                    decorationUrl = resolvedDecoration,
                                    size = 52.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = arenaProfile?.displayName ?: displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = arenaProfile?.handle?.takeIf { it.isNotBlank() }?.let { "@$it" }
                                            ?: guardianRankTitle(dreamGuardStats.guardianLevel),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                DrawerStatPill(
                                    label = "${dreamGuardStats.pureSleepMinutes}m sleep",
                                    tint = primary,
                                    bg = smile.blueSoft,
                                    modifier = Modifier.weight(1f),
                                )
                                DrawerStatPill(
                                    label = "${dreamGuardStats.dreamCoins} coins",
                                    tint = smile.amberIcon,
                                    bg = smile.amberSoft,
                                    modifier = Modifier.weight(1f),
                                )
                                DrawerStatPill(
                                    label = "Lv. ${dreamGuardStats.guardianLevel}",
                                    tint = smile.successIcon,
                                    bg = smile.successSoft,
                                    modifier = Modifier.weight(0.8f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val todayLabel = if (todaySleepMinutes > 0) {
                                    "Today: ${FormatUtils.formatMinutesReadable(todaySleepMinutes)}"
                                } else {
                                    "Today: —"
                                }
                                val avgLabel = if (avgSleepMinutes > 0) {
                                    "Avg: ${FormatUtils.formatMinutesReadable(avgSleepMinutes)}/day"
                                } else {
                                    "Avg: —"
                                }
                                DrawerStatPill(
                                    label = todayLabel,
                                    tint = primary,
                                    bg = smile.blueSoft,
                                    modifier = Modifier.weight(1f),
                                )
                                DrawerStatPill(
                                    label = avgLabel,
                                    tint = smile.successIcon,
                                    bg = smile.successSoft,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = smile.blueSoft,
                                border = BorderStroke(1.dp, primary.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoGraph,
                                        contentDescription = "Open Sleep Analytics",
                                        tint = primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Sleep Analytics",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "Insights",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = primary.copy(alpha = 0.8f),
                                        maxLines = 1,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Featured Game Card: Dream Guard
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF1E3A8A), Color(0xFF312E81), Color(0xFF0F172A)),
                                ),
                            )
                            .clickable {
                                onDismiss()
                                onOpenDreamGuard()
                            }
                            .testTag("drawer_item_dream_guard"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CachedLogoImage(
                                    url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqmhVakyiOknezFduUQawPLNtb0C6J5fRAqimp",
                                    contentDescription = "Dream Guard game",
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Dream Guard",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        maxLines = 1,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFFFACC15).copy(alpha = 0.22f),
                                    ) {
                                        Text(
                                            text = "PLAY",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 9.sp,
                                                letterSpacing = 0.6.sp,
                                            ),
                                            color = Color(0xFFFDE047),
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "Defend your sleeping sanctuary & earn coins",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }

                    Text(
                        text = "DESTINATIONS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    )

                    DrawerItemRow(
                        title = "Explore Hub",
                        subtitle = "Standalone utilities & Smile Claw offline AI",
                        accentTint = primary,
                        leadingContent = {
                            CachedLogoImage(
                                url = com.example.claw.SMILE_CLAW_ICON_URL,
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

                    DrawerItemRow(
                        title = "Sleep Mode",
                        subtitle = "Guided bedtime ritual, alarm & dim mode",
                        accentTint = primary,
                        leadingContent = {
                            AsyncImage(
                                model = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq5X68WOTRAUYQn3NjteXk5DLO9f7v6Icpihlz",
                                contentDescription = "Sleep Mode",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape),
                            )
                        },
                        testTag = "nav_menu_sleep_mode",
                        onClick = {
                            onDismiss()
                            onOpenSleepMode()
                        },
                    )

                    // Smilesleep AI
                    DrawerItemRow(
                        title = "Smilesleep AI",
                        subtitle = "Sleep agent, music & scheduled notices",
                        accentTint = primary,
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

                    DrawerItemRow(
                        title = "Nightly Reads",
                        subtitle = "Calm bedtime stories & guides",
                        accentTint = primary,
                        leadingContent = {
                            CachedLogoImage(
                                url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqbKg0M5rgIYXwRCu39mrqzvDc2GH4TPMJS8al",
                                contentDescription = "Nightly Stories",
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

                    DrawerItemRow(
                        title = "Prayer & Adhan",
                        subtitle = "Salah times, Hijri date & Ajan alarm",
                        accentTint = smile.successIcon,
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

                    DrawerItemRow(
                        title = "Sky Lanterns",
                        subtitle = "Release worries with floating lanterns",
                        accentTint = smile.amberIcon,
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

                    DrawerItemRow(
                        title = "Credits & Creator",
                        subtitle = "About Smilesleep & creator info",
                        icon = Icons.Rounded.Info,
                        iconBg = smile.mutedPill,
                        accentTint = primary,
                        testTag = "nav_menu_credits",
                        onClick = {
                            onDismiss()
                            onOpenCredits()
                        },
                    )

                    HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 2.dp))

                    // Clean Theme Switcher Row
                    Text(
                        text = "APPEARANCE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeModeChip(
                            label = "Day",
                            icon = Icons.Rounded.LightMode,
                            selected = themeMode == ThemeMode.LIGHT,
                            onClick = { onSelectTheme(ThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeModeChip(
                            label = "Night",
                            icon = Icons.Rounded.DarkMode,
                            selected = themeMode == ThemeMode.DIM_NIGHT,
                            onClick = { onSelectTheme(ThemeMode.DIM_NIGHT) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeModeChip(
                            label = "Auto",
                            icon = Icons.Rounded.Bedtime,
                            selected = themeMode == ThemeMode.SYSTEM,
                            onClick = { onSelectTheme(ThemeMode.SYSTEM) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    DrawerWeatherCard(
                        weather = weather,
                        isLoading = weatherLoading,
                        hasLocationPermission = hasLocationPermission,
                        homeWeatherAnimationEnabled = homeWeatherAnimationEnabled,
                        onToggleHomeWeatherAnimation = onToggleHomeWeatherAnimation,
                        onRequestLocationPermission = onRequestLocationPermission,
                        onRefresh = onRefreshWeather,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun DrawerStatPill(
    label: String,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = tint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DrawerItemRow(
    title: String,
    subtitle: String,
    accentTint: Color,
    icon: ImageVector? = null,
    iconBg: Color = Color.Transparent,
    leadingContent: (@Composable () -> Unit)? = null,
    testTag: String,
    onClick: () -> Unit,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = smile.mutedPill.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, smile.divider.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leadingContent != null) {
                leadingContent()
            } else if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentTint,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = accentTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ThemeModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) primary else smile.mutedPill,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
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
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
