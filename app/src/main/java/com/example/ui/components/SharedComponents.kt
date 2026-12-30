package com.example.ui.components

import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.audio.PlaybackSnapshot
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class AppDestination(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    EXPLORE("explore", "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    ARENA("arena", "Arena", Icons.Rounded.Forum, Icons.Outlined.Forum),
    NIGHTLY("nightly", "Nightly", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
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

/**
 * Calm shimmer skeleton placeholder used while cloud profiles, banners, or cosmetics load.
 */
@Composable
fun ShimmerSkeletonBox(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(14.dp),
) {
    val isNight = SmileTheme.colors.isNight
    val base = if (isNight) Color(0xFF1F2B40) else Color(0xFFE6EDF6)
    val highlight = if (isNight) Color(0xFF2D3E5B) else Color(0xFFF3F7FC)
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 1250),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
        ),
        label = "shimmer_shift",
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = androidx.compose.ui.geometry.Offset(shift, 0f),
                    end = androidx.compose.ui.geometry.Offset(shift + 320f, 180f),
                ),
            ),
    )
}

/**
 * Memory + disk cached remote logo with shimmer skeleton loading for instant return navigation.
 */
@Composable
fun CachedLogoImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
) {
    val context = LocalContext.current
    val request = remember(url, context) {
        ImageRequest.Builder(context)
            .data(url)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(180)
            .build()
    }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier.clip(shape),
        loading = {
            ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = shape)
        },
        error = {
            ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = shape)
        },
    )
}

@Composable
fun SmilesleepNavButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBoundsChanged: ((Rect) -> Unit)? = null,
) {
    val isNight = SmileTheme.colors.isNight
    val bg = if (isNight) Color(0xFF1E1E22) else Color(0xFFF3F3F5)
    val border = if (isNight) Color(0xFF323238) else Color(0xFFE2E2E7)
    val ink = if (isNight) Color.White else Color(0xFF0F0F12)
    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border),
        shadowElevation = 0.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(CircleShape)
            .then(
                if (onBoundsChanged != null) {
                    Modifier.onGloballyPositioned { coords -> onBoundsChanged(coords.boundsInRoot()) }
                } else {
                    Modifier
                },
            )
            .clickable { onClick() }
            .testTag("top_nav_menu_button"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = "Open navigation menu",
                tint = ink,
                modifier = Modifier.size(21.dp),
            )
        }
    }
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
    onNightlyClick: (() -> Unit)? = null,
    onPrayerClick: (() -> Unit)? = null,
    isProActive: Boolean = false,
    openNavMenuTrigger: Int = 0,
    onNavButtonBoundsChanged: ((Rect) -> Unit)? = null,
    onOpenNavDrawer: (() -> Unit)? = null,
    onBrandLogoClick: (() -> Unit)? = null,
    onServerHomeClick: (() -> Unit)? = null,
    homeServerCode: String = "",
    homeServerMemberCount: Int = 0,
    homeCityName: String = "",
    trailingAccessory: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }
    var navMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(openNavMenuTrigger) {
        if (openNavMenuTrigger > 0) {
            if (onOpenNavDrawer != null) onOpenNavDrawer() else navMenuExpanded = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier
                        .size(38.dp)
                        .clickable { onBrandLogoClick?.invoke() }
                        .testTag("top_logo_button"),
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    shadowElevation = 1.dp,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.smilesleep_logo),
                        contentDescription = "Smilesleep logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(5.dp),
                    )
                }
                AnimatedCosmeticImage(
                    source = "https://elwey.fr/assets/collectibles/avatar_decorations/a_12f29d895aaa3c570f342d481ebc86cf.png",
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(48.dp),
                )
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
                    if (isProActive) {
                        Spacer(modifier = Modifier.width(6.dp))
                        ProSvgBadge(
                            height = 18.dp,
                            modifier = Modifier.testTag("topbar_pro_badge"),
                        )
                    }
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

        val hasExtraPages = onOpenNavDrawer != null || onAiClick != null || onNightlyClick != null || onPrayerClick != null
        if (hasExtraPages) {
            Box {
                SmilesleepNavButton(
                    onClick = {
                        if (onOpenNavDrawer != null) onOpenNavDrawer() else navMenuExpanded = true
                    },
                    onBoundsChanged = onNavButtonBoundsChanged,
                )

                DropdownMenu(
                    expanded = navMenuExpanded,
                    onDismissRequest = { navMenuExpanded = false },
                ) {
                    Text(
                        text = "SMILESLEEP PAGES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    HorizontalDivider(color = smile.divider)

                    if (onAiClick != null) {
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "Smilesleep AI",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "Sleep agent, music & scheduled notices",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                            leadingIcon = {
                                CachedLogoImage(
                                    url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq3LoTRYlVzxfFWgkiHjIBqZXU6clO85yCtuAa",
                                    contentDescription = "Smilesleep AI",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(30.dp),
                                    shape = CircleShape,
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            onClick = {
                                navMenuExpanded = false
                                onAiClick()
                            },
                            modifier = Modifier.testTag("nav_menu_ai"),
                        )
                    }

                    if (onNightlyClick != null) {
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "Nightly Reads",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "Calm bedtime stories & guides",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(smile.blueSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoStories,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            onClick = {
                                navMenuExpanded = false
                                onNightlyClick()
                            },
                            modifier = Modifier.testTag("nav_menu_nightly"),
                        )
                    }

                    if (onPrayerClick != null) {
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "Prayer & Adhan",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "Salah times, Hijri date & Ajan alarm",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(smile.successSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NightsStay,
                                        contentDescription = null,
                                        tint = smile.successIcon,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = smile.successIcon,
                                )
                            },
                            onClick = {
                                navMenuExpanded = false
                                onPrayerClick()
                            },
                            modifier = Modifier.testTag("nav_menu_prayer"),
                        )
                    }

                    if (onOpenCredits != null) {
                        HorizontalDivider(color = smile.divider)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Credits & Creator",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            onClick = {
                                navMenuExpanded = false
                                onOpenCredits()
                            },
                            modifier = Modifier.testTag("nav_menu_credits"),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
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

        if (onServerHomeClick != null || trailingAccessory != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onServerHomeClick != null) {
                    val mono = rememberMonoPalette()
                    val resolvedCode = homeServerCode.ifBlank { "BD" }.uppercase()
                    val context = LocalContext.current
                    val serverName = remember(resolvedCode, context) {
                        com.example.util.CountryCatalog.nameForCode(resolvedCode, context)
                    }
                    var nowMs by remember(resolvedCode) { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(resolvedCode) {
                        while (true) {
                            kotlinx.coroutines.delay(30_000L)
                            nowMs = System.currentTimeMillis()
                        }
                    }
                    val localTimeText = remember(resolvedCode, nowMs) {
                        com.example.util.CountryTimeHelper.formatLocalTime(resolvedCode, nowMs)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, mono.divider),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onServerHomeClick() }
                            .testTag("top_server_home_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CountryIllustrationBadge(
                                countryCode = resolvedCode,
                                size = 26.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Text(
                                    text = "Home • $serverName",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (homeCityName.isNotBlank()) {
                                    Text(
                                        text = homeCityName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = mono.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("top_bar_city_label"),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = mono.pill,
                            ) {
                                Text(
                                    text = localTimeText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.2.sp,
                                    ),
                                    color = mono.ink,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open home server details",
                                tint = mono.muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                if (trailingAccessory != null) {
                    trailingAccessory()
                }
            }
        }
    }
}

@Composable
fun TopNavSpotlightOverlay(
    targetBounds: Rect,
    onOpenNav: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }

    val density = LocalDensity.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val pulse = rememberInfiniteTransition(label = "nav_guide_pulse")
    val ringExpand by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ring_expand",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onDismiss() }
            .testTag("nav_spotlight_overlay"),
    ) {
        val padPx = with(density) { 7.dp.toPx() }
        val cutout = Rect(
            left = targetBounds.left - padPx,
            top = targetBounds.top - padPx,
            right = targetBounds.right + padPx,
            bottom = targetBounds.bottom + padPx,
        )
        val cornerPx = cutout.height / 2f

        // Pixel-accurate offscreen scrim with clear cutout over the real Nav button bounds
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            drawRect(color = Color(0xBD061326))
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(cutout.left, cutout.top),
                size = Size(cutout.width, cutout.height),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                blendMode = BlendMode.Clear,
            )
            // Static bright ring around target
            drawRoundRect(
                color = Color(0xFF7CB8FF),
                topLeft = Offset(cutout.left, cutout.top),
                size = Size(cutout.width, cutout.height),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = 2.5.dp.toPx()),
            )
            // Expanding gentle halo
            val expandPx = 10.dp.toPx() * ringExpand
            drawRoundRect(
                color = Color(0xFF9AC9FF).copy(alpha = (1f - ringExpand) * 0.65f),
                topLeft = Offset(cutout.left - expandPx, cutout.top - expandPx),
                size = Size(cutout.width + expandPx * 2f, cutout.height + expandPx * 2f),
                cornerRadius = CornerRadius(cornerPx + expandPx, cornerPx + expandPx),
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        // Pointer triangle + Guide Coachmark Card anchored right beneath the exact Nav button
        val topOffsetPx = (cutout.bottom + with(density) { 6.dp.toPx() }).roundToInt()
        val arrowCenterX = cutout.center.x

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, topOffsetPx) },
        ) {
            // Upward triangle pointing directly to the center of the Nav button
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
            ) {
                val aw = 18.dp.toPx()
                val ah = 12.dp.toPx()
                val cx = arrowCenterX.coerceIn(28.dp.toPx(), size.width - 28.dp.toPx())
                val path = Path().apply {
                    moveTo(cx, 0f)
                    lineTo(cx - aw / 2f, ah + 2f)
                    lineTo(cx + aw / 2f, ah + 2f)
                    close()
                }
                drawPath(path = path, color = smile.cardSurface)
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.5.dp, primary.copy(alpha = 0.28f)),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .padding(top = 11.dp, start = 16.dp, end = 16.dp)
                    .widthIn(max = 400.dp)
                    .align(Alignment.TopEnd)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { /* consume clicks inside card */ },
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = smile.blueSoft,
                    ) {
                        Text(
                            text = "QUICK GUIDE • NAVIGATION",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                            ),
                            color = primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    Text(
                        text = "More Pages Inside Nav",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Text(
                        text = "Tap the highlighted Nav button here anytime to open Smilesleep AI (music, alarms & scheduled notices), Dream Guard, Nightly Reads, and Prayer & Adhan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("nav_guide_got_it"),
                        ) {
                            Text(
                                text = "Got it",
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Button(
                            onClick = onOpenNav,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = primary),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("nav_guide_open_nav"),
                        ) {
                            Text(
                                text = "Open Nav",
                                fontWeight = FontWeight.SemiBold,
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
    hasArenaAlert: Boolean = false,
    arenaUnreadCount: Int = 0,
    showPinnedSmileClaw: Boolean = false,
    isSmileClawSelected: Boolean = false,
    onOpenSmileClaw: () -> Unit = {},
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
                val showArenaBadge = dest == AppDestination.ARENA && arenaUnreadCount > 0
                val showDot = !showArenaBadge && (
                    (dest == AppDestination.SETTINGS && hasPermissionAlert) ||
                        (dest == AppDestination.ALARMS && hasEnabledAlarm) ||
                        (dest == AppDestination.ARENA && hasArenaAlert)
                    )
                NavigationBarItem(
                    selected = selected,
                    onClick = { onNavigate(dest) },
                    modifier = Modifier.testTag("nav_tab_${dest.route}"),
                    icon = {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                                contentDescription = dest.label,
                                modifier = Modifier.size(22.dp),
                            )
                            if (showArenaBadge) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF25D366),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 8.dp, y = (-5).dp)
                                        .heightIn(min = 17.dp)
                                        .widthIn(min = 17.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    ) {
                                        Text(
                                            text = if (arenaUnreadCount > 99) "99+" else arenaUnreadCount.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                lineHeight = 11.sp,
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            } else if (showDot) {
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
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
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
    arenaUnreadCount: Int = 0,
    showPinnedSmileClaw: Boolean = false,
    isSmileClawSelected: Boolean = false,
    onOpenSmileClaw: () -> Unit = {},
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
            val showArenaBadge = dest == AppDestination.ARENA && arenaUnreadCount > 0
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(dest) },
                icon = {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                            contentDescription = dest.label,
                        )
                        if (showArenaBadge) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF25D366),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 8.dp, y = (-5).dp)
                                    .heightIn(min = 17.dp)
                                    .widthIn(min = 17.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                ) {
                                    Text(
                                        text = if (arenaUnreadCount > 99) "99+" else arenaUnreadCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            lineHeight = 11.sp,
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        } else if (dest == AppDestination.SETTINGS && hasPermissionAlert) {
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

@Composable
fun TopFloatingNoticeOverlay(
    noticeKey: Int,
    message: String?,
    onDismiss: () -> Unit,
) {
    val activeText = message?.takeIf { it.isNotBlank() } ?: return
    val scope = rememberCoroutineScope()

    val lower = remember(activeText) { activeText.lowercase() }
    val isError = remember(lower) {
        listOf(
            "fail", "error", "could not", "unable", "invalid", "denied",
            "offline", "limit", "wrong", "blocked", "suspend", "only use",
        ).any { it in lower }
    }
    val isSuccess = remember(lower) {
        !isError && listOf(
            "saved", "refreshed", "synced", "copied", "sent", "updated",
            "deleted", "unblocked", "published", "completed", "earned",
            "enabled", "started", "unlocked", "approved", "added", "up to date",
        ).any { it in lower }
    }
    val dotTint = when {
        isError -> Color(0xFFFF453A)
        isSuccess -> Color(0xFF30D158)
        else -> Color(0xFFE5E5EA)
    }
    val badgeIcon = when {
        isError -> Icons.Rounded.ErrorOutline
        isSuccess -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.Info
    }

    key(noticeKey) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            val view = LocalView.current
            SideEffect {
                val window = (view.parent as? DialogWindowProvider)?.window
                if (window != null) {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                    window.addFlags(
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    )
                    window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                    window.setGravity(Gravity.TOP or Gravity.CENTER_HORIZONTAL)
                    window.setLayout(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.WRAP_CONTENT,
                    )
                    window.attributes = window.attributes.apply {
                        dimAmount = 0f
                    }
                }
            }

            // Apple Dynamic Island morph: starts as a small translucent circle -> expands wide -> shrinks back
            var expanded by remember { mutableStateOf(false) }
            val alphaAnim = remember { Animatable(0f) }
            val expandFrac = remember { Animatable(0f) }
            val dragY = remember { Animatable(0f) }
            var dismissed by remember { mutableStateOf(false) }

            suspend fun dismissAnimated() {
                if (dismissed) return
                dismissed = true
                expanded = false
                kotlinx.coroutines.coroutineScope {
                    launch { expandFrac.animateTo(0f, tween(210, easing = FastOutSlowInEasing)) }
                    launch { dragY.animateTo(-120f, tween(220, easing = FastOutSlowInEasing)) }
                    alphaAnim.animateTo(0f, tween(220))
                }
                onDismiss()
            }

            LaunchedEffect(noticeKey) {
                alphaAnim.animateTo(1f, tween(140))
                delay(70L)
                expanded = true
                expandFrac.animateTo(
                    targetValue = 1f,
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = 0.78f,
                        stiffness = 380f,
                    ),
                )
                delay(2700L)
                dismissAnimated()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 24.dp, end = 24.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                val frac = expandFrac.value.coerceIn(0f, 1f)
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF101012).copy(alpha = 0.88f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .offset { IntOffset(0, dragY.value.roundToInt()) }
                        .graphicsLayer {
                            alpha = alphaAnim.value
                            val s = 0.76f + 0.24f * frac
                            scaleX = s
                            scaleY = s
                        }
                        .widthIn(min = 38.dp, max = 350.dp)
                        .pointerInput(noticeKey) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        if (dragY.value < -24f) {
                                            dismissAnimated()
                                        } else {
                                            dragY.animateTo(0f, tween(160))
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { dragY.animateTo(0f, tween(160)) }
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    scope.launch {
                                        val next = (dragY.value + dragAmount).coerceAtMost(10f)
                                        dragY.snapTo(next)
                                    }
                                },
                            )
                        }
                        .testTag("top_floating_notice_pill"),
                ) {
                    Row(
                        modifier = Modifier
                            .animateContentSize(
                                animationSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = 0.8f,
                                    stiffness = 400f,
                                ),
                            )
                            .padding(
                                horizontal = if (expanded) 14.dp else 9.dp,
                                vertical = 9.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(dotTint.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                tint = dotTint,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        if (expanded) {
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = activeText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                ),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.graphicsLayer { alpha = frac },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Subtle, non-disturbing Dynamic-Island-inspired live audio indicator pinned near the top center.
 * Pulses smoothly with a minimalist 4-bar waveform while music or ambient audio is playing.
 * Tapping expands the full Now Playing screen; steps aside automatically when a top notice shows.
 */
@Composable
fun TopLiveAudioIndicator(
    visible: Boolean,
    title: String,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible && isPlaying,
        enter = fadeIn(tween(260)) + slideInVertically(initialOffsetY = { -it }),
        exit = fadeOut(tween(200)) + slideOutVertically(targetOffsetY = { -it }),
    ) {
        val transition = rememberInfiniteTransition(label = "live_audio_pill")
        val bars = listOf(0.42f, 0.96f, 0.62f, 0.85f).mapIndexed { i, maxH ->
            val anim by transition.animateFloat(
                initialValue = 0.24f,
                targetValue = maxH,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 390 + i * 85, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "pill_bar_$i",
            )
            anim
        }
        val dotAlpha by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pill_dot",
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 4.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF0E0E10).copy(alpha = 0.90f),
                border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.16f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(28.dp)
                    .widthIn(max = 210.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClick)
                    .testTag("top_live_audio_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.height(14.dp),
                    ) {
                        bars.forEach { h ->
                            Box(
                                modifier = Modifier
                                    .width(2.2.dp)
                                    .height((h * 12).dp.coerceAtLeast(3.dp))
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.94f)),
                            )
                        }
                    }
                    Text(
                        text = title.ifBlank { "Playing" },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = dotAlpha)),
                    )
                }
            }
        }
    }
}


