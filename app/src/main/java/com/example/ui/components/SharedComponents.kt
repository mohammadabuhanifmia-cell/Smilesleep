package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackSnapshot
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils

enum class AppDestination(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    EXPLORE("explore", "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    LIBRARY("library", "Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    ALARMS("alarms", "Alarms", Icons.Rounded.Alarm, Icons.Outlined.Alarm),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

fun ambientIconFor(id: String): ImageVector = when (id) {
    "rain" -> Icons.Rounded.Water
    "storm" -> Icons.Rounded.Thunderstorm
    "brown" -> Icons.Rounded.CloudQueue
    "pink" -> Icons.Rounded.GraphicEq
    "white" -> Icons.Rounded.Grain
    "ocean" -> Icons.Rounded.Waves
    "fan" -> Icons.Rounded.Air
    "fireplace" -> Icons.Rounded.LocalFireDepartment
    else -> Icons.Rounded.MusicNote
}

@Composable
fun SmilesleepTopBar(
    displayTitle: String,
    subtitle: String,
    themeMode: ThemeMode,
    missingPermissionCount: Int,
    onSelectTheme: (ThemeMode) -> Unit,
    onBellClick: () -> Unit,
    onOpenCredits: (() -> Unit)? = null,
    onAiClick: (() -> Unit)? = null,
    onCommunityClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Circular Brand Logo Avatar with subtle blue ring (mirrors screenshot's top-left avatar)
        Box {
            Surface(
                modifier = Modifier
                    .size(46.dp)
                    .clickable { menuExpanded = true }
                    .testTag("top_logo_button"),
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                shadowElevation = 1.dp,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.smilesleep_logo),
                    contentDescription = "Smilesleep logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .padding(3.dp)
                        .clip(CircleShape),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { menuExpanded = true }
                    .padding(vertical = 2.dp, horizontal = 2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Switch appearance mode",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Day Light Mode") },
                    leadingIcon = { Icon(Icons.Rounded.LightMode, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onSelectTheme(ThemeMode.LIGHT)
                    },
                    trailingIcon = {
                        if (themeMode == ThemeMode.LIGHT) Text("✓", color = MaterialTheme.colorScheme.primary)
                    },
                )
                DropdownMenuItem(
                    text = { Text("Dim Night Mode") },
                    leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onSelectTheme(ThemeMode.DIM_NIGHT)
                    },
                    trailingIcon = {
                        if (themeMode == ThemeMode.DIM_NIGHT) Text("✓", color = MaterialTheme.colorScheme.primary)
                    },
                )
                DropdownMenuItem(
                    text = { Text("Follow System") },
                    leadingIcon = { Icon(Icons.Rounded.Bedtime, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onSelectTheme(ThemeMode.SYSTEM)
                    },
                    trailingIcon = {
                        if (themeMode == ThemeMode.SYSTEM) Text("✓", color = MaterialTheme.colorScheme.primary)
                    },
                )
                if (onOpenCredits != null) {
                    HorizontalDivider(color = smile.divider)
                    DropdownMenuItem(
                        text = { Text("Credits & Creator") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenCredits()
                        },
                    )
                }
            }
        }

        if (onCommunityClick != null) {
            Surface(
                shape = CircleShape,
                color = smile.mutedPill,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { onCommunityClick() }
                    .testTag("top_community_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = "Open Sleep Circle",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
        }

        if (onAiClick != null) {
            Surface(
                shape = CircleShape,
                color = smile.blueSoft,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { onAiClick() }
                    .testTag("top_ai_button"),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ai_logo),
                    contentDescription = "Open Smilesleep AI",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .padding(2.dp)
                        .clip(CircleShape),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }

        // Soft circular notification bell with red dot indicator
        Box {
            Surface(
                shape = CircleShape,
                color = smile.mutedPill,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { onBellClick() }
                    .testTag("notifications_bell_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Notifications",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            if (missingPermissionCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(smile.coralIcon),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (missingPermissionCount > 9) "9+" else "$missingPermissionCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
fun PillSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("global_search_bar"),
        shape = RoundedCornerShape(28.dp),
        color = smile.mutedPill,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("clear_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun PersistentMiniPlayer(
    snapshot: PlaybackSnapshot,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onOpenTimerSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    AnimatedVisibility(
        visible = snapshot.isPlaying || snapshot.activeTrack != null,
        enter = slideInVertically { it / 2 } + fadeIn(),
        exit = slideOutVertically { it / 2 } + fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(alpha = 0.08f))
                .clickable { onOpenTimerSheet() }
                .testTag("mini_player_bar"),
            shape = RoundedCornerShape(18.dp),
            color = smile.cardSurface,
            border = BorderStroke(1.dp, smile.divider),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (snapshot.activeTrack != null && snapshot.durationMs > 0L) {
                    val progress = (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(smile.blueSoft),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(2.5.dp)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackArtworkThumb(
                        track = snapshot.activeTrack,
                        size = 42.dp,
                        cornerRadius = 11.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snapshot.displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (snapshot.isTimerActive) {
                                "${FormatUtils.formatTimerCountdown(snapshot.sleepTimerRemainingMs)} left • Tap to expand"
                            } else {
                                "${snapshot.displaySubtitle} • Tap to open player"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.testTag("mini_player_toggle"),
                    ) {
                        Icon(
                            imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    IconButton(
                        onClick = onStop,
                        modifier = Modifier.testTag("mini_player_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close player",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SmilesleepBottomBar(
    current: AppDestination,
    hasPermissionAlert: Boolean,
    hasEnabledAlarm: Boolean,
    onNavigate: (AppDestination) -> Unit,
) {
    val smile = SmileTheme.colors
    Column {
        HorizontalDivider(color = smile.divider, thickness = 1.dp)
        NavigationBar(
            containerColor = smile.cardSurface,
            tonalElevation = 0.dp,
        ) {
            AppDestination.entries.forEach { dest ->
                val selected = dest == current
                val showDot = (dest == AppDestination.SETTINGS && hasPermissionAlert) ||
                    (dest == AppDestination.ALARMS && hasEnabledAlarm)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onNavigate(dest) },
                    modifier = Modifier.testTag("nav_tab_${dest.route}"),
                    icon = {
                        Box {
                            Icon(
                                imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                                contentDescription = dest.label,
                                modifier = Modifier.size(24.dp),
                            )
                            if (showDot) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (dest == AppDestination.SETTINGS) smile.coralIcon
                                            else MaterialTheme.colorScheme.primary,
                                        ),
                                )
                            }
                        }
                    },
                    label = {
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = smile.navInactive,
                        unselectedTextColor = smile.navInactive,
                        indicatorColor = smile.blueSoft,
                    ),
                )
            }
        }
    }
}

@Composable
fun SmilesleepNavRail(
    current: AppDestination,
    hasPermissionAlert: Boolean,
    onNavigate: (AppDestination) -> Unit,
) {
    val smile = SmileTheme.colors
    NavigationRail(
        containerColor = smile.cardSurface,
        header = {
            Spacer(modifier = Modifier.height(12.dp))
            Image(
                painter = painterResource(id = R.drawable.smilesleep_logo),
                contentDescription = "Smilesleep logo",
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentScale = ContentScale.Crop,
            )
            Spacer(modifier = Modifier.height(8.dp))
        },
    ) {
        AppDestination.entries.forEach { dest ->
            val selected = dest == current
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(dest) },
                icon = {
                    Box {
                        Icon(
                            imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                            contentDescription = dest.label,
                        )
                        if (dest == AppDestination.SETTINGS && hasPermissionAlert) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(smile.coralIcon),
                            )
                        }
                    }
                },
                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = smile.navInactive,
                    unselectedTextColor = smile.navInactive,
                    indicatorColor = smile.blueSoft,
                ),
            )
        }
    }
}
