package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackSnapshot
import com.example.data.AmbientTemplates
import com.example.data.LoopMode
import com.example.data.TrackEntity
import com.example.data.TrackSourceType
import com.example.ui.components.ambientIconFor
import com.example.util.FormatUtils

private val PlayerBgTop = Color(0xFF17181B)
private val PlayerBgMid = Color(0xFF0E0F12)
private val PlayerBgBottom = Color(0xFF08080A)
private val PlayerGlass = Color.White.copy(alpha = 0.08f)
private val PlayerGlassBorder = Color.White.copy(alpha = 0.14f)
private val PlayerMuted = Color(0xFF9EA2AB)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    snapshot: PlaybackSnapshot,
    favoriteTrackIds: Set<Long>,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onCycleLoopMode: () -> Unit,
    onClosePlayer: () -> Unit,
    onCompleteSleep: () -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onSetAmbientLevel: (String, Float) -> Unit,
    onToggleAmbient: (String, Float) -> Unit,
    onPlayTrack: (TrackEntity) -> Unit,
    onOpenTimerSheet: () -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenBedsideClock: () -> Unit,
    onOpenSoundsTab: () -> Unit,
    onOpenAlarmsTab: () -> Unit,
) {
    BackHandler { onDismiss() }

    var showQueueSheet by remember { mutableStateOf(false) }
    var showMixerSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val activeTrack = snapshot.activeTrack
    val isFav = activeTrack != null && favoriteTrackIds.contains(activeTrack.id)
    val hasMusicDuration = activeTrack != null && snapshot.durationMs > 0L
    val liveFraction = if (hasMusicDuration) {
        (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val shownFraction = if (isDraggingSeek) dragFraction else liveFraction
    val shownElapsedMs = (shownFraction * snapshot.durationMs).toLong()
    val shownRemainingMs = (snapshot.durationMs - shownElapsedMs).coerceAtLeast(0L)

    val sourceTag = when {
        activeTrack != null -> when (activeTrack.parsedSource) {
            TrackSourceType.LOCAL_MEDIASTORE -> "Device Audio"
            TrackSourceType.IMPORTED_SAF -> "Imported"
            TrackSourceType.DOWNLOADED_URL -> "Offline"
            TrackSourceType.STREAM_URL -> "Stream"
            TrackSourceType.YOUTUBE_LINK -> "YouTube"
        }
        snapshot.activeAmbientLevels.isNotEmpty() -> "Ambient Mix"
        else -> "Player"
    }

    val activeAmbientCount = snapshot.activeAmbientLevels.size
    val primaryAmbientName = snapshot.activeAmbientLevels.keys.firstOrNull()
        ?.let { AmbientTemplates.byId(it)?.title }

    val pulse = rememberInfiniteTransition(label = "np_pulse")
    val artScale by pulse.animateFloat(
        initialValue = 1.0f,
        targetValue = if (snapshot.isPlaying) 1.022f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "art_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PlayerBgTop, PlayerBgMid, PlayerBgBottom),
                ),
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Compact Top Bar: Collapse | Queue + Volume/Mix | Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("player_collapse_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PlayerGlass,
                        border = BorderStroke(0.8.dp, PlayerGlassBorder),
                        modifier = Modifier
                            .height(36.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { showQueueSheet = true }
                            .testTag("player_top_queue_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Queue",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (activeAmbientCount > 0) Color.White.copy(alpha = 0.16f) else PlayerGlass,
                        border = BorderStroke(0.8.dp, PlayerGlassBorder),
                        modifier = Modifier
                            .height(36.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { showMixerSheet = true }
                            .testTag("player_top_mixer_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (activeAmbientCount > 0) "Mix ($activeAmbientCount)" else "${(snapshot.musicVolume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        onClosePlayer()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("player_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close audio",
                        tint = PlayerMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Flexible Hero Artwork (scales cleanly so the ENTIRE player fits on one screen without scrolling)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        .widthIn(max = 360.dp)
                        .scale(artScale)
                        .shadow(
                            elevation = 20.dp,
                            shape = RoundedCornerShape(26.dp),
                            ambientColor = Color.Black,
                            spotColor = Color.Black,
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0xFF1E2025)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (activeTrack != null) {
                        com.example.ui.components.TrackArtworkThumb(
                            track = activeTrack,
                            size = 360.dp,
                            cornerRadius = 26.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        val primaryAmbient = snapshot.activeAmbientLevels.keys.firstOrNull()
                            ?.let { AmbientTemplates.byId(it) }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFF283530),
                                            Color(0xFF181C1D),
                                            Color(0xFF0E0F12),
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(124.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (primaryAmbient != null) {
                                    Icon(
                                        imageVector = ambientIconFor(primaryAmbient.id),
                                        contentDescription = primaryAmbient.title,
                                        tint = Color.White,
                                        modifier = Modifier.size(54.dp),
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.smilesleep_logo),
                                        contentDescription = "Smilesleep",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(88.dp)
                                            .clip(CircleShape),
                                    )
                                }
                            }
                        }
                    }

                    // Bottom-center sleep timer chip when active
                    if (snapshot.isTimerActive || snapshot.isFadingOut) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp),
                        ) {
                            Text(
                                text = if (snapshot.isFadingOut) {
                                    "Fading • ${FormatUtils.formatTimerCountdown(snapshot.sleepTimerRemainingMs)}"
                                } else {
                                    FormatUtils.formatTimerCountdown(snapshot.sleepTimerRemainingMs)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }

                    // Bottom-right sleek overflow button (matches photo aesthetic)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { showMoreMenu = true }
                                .testTag("player_more_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "More tools",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            modifier = Modifier.background(Color(0xFF1C1D22)),
                        ) {
                            DropdownMenuItem(
                                text = { Text("Sound Mixer", color = Color.White) },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = Color.White)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showMixerSheet = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Dim Clock", color = Color.White) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = Color.White)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenBedsideClock()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("All 8 Sounds", color = Color.White) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.White)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onDismiss()
                                    onOpenSoundsTab()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Alarms", color = Color.White) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Alarm, contentDescription = null, tint = Color.White)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onDismiss()
                                    onOpenAlarmsTab()
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Track Title & Artist Row with inline waveform + Favorite action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WaveformBars(isPlaying = snapshot.isPlaying)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = snapshot.displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            letterSpacing = 0.2.sp,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = snapshot.displaySubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = PlayerMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (activeTrack != null) {
                    IconButton(
                        onClick = { onToggleFavorite(activeTrack) },
                        modifier = Modifier.testTag("player_favorite_button"),
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFav) "Remove from favorites" else "Save to favorites",
                            tint = if (isFav) Color.White else PlayerMuted,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sleek White Progress Bar + Elapsed / Remaining Times
            if (hasMusicDuration) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = FormatUtils.formatDurationMs(shownElapsedMs),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Medium,
                        ),
                        color = PlayerMuted,
                    )
                    Text(
                        text = "-${FormatUtils.formatDurationMs(shownRemainingMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Medium,
                        ),
                        color = PlayerMuted,
                    )
                }
                Slider(
                    value = shownFraction,
                    onValueChange = {
                        isDraggingSeek = true
                        dragFraction = it
                    },
                    onValueChangeFinished = {
                        onSeekTo((dragFraction * snapshot.durationMs).toLong())
                        isDraggingSeek = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .testTag("player_seek_slider"),
                )
            } else {
                val timerProgress = if (snapshot.sleepTimerTotalMs > 0L && snapshot.isTimerActive) {
                    1f - (snapshot.sleepTimerRemainingMs.toFloat() / snapshot.sleepTimerTotalMs.toFloat()).coerceIn(0f, 1f)
                } else 1f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "∞ Ambient Loop",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = PlayerMuted,
                    )
                    Text(
                        text = if (snapshot.isTimerActive) {
                            FormatUtils.formatTimerCountdown(snapshot.sleepTimerRemainingMs)
                        } else {
                            "Continuous"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Medium,
                        ),
                        color = PlayerMuted,
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { timerProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50)),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.18f),
                )
                Spacer(Modifier.height(6.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary Transport Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(
                    onClick = onPrevious,
                    enabled = activeTrack != null,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("player_prev_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = if (activeTrack != null) Color.White else PlayerMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(34.dp),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable { onTogglePlayPause() }
                        .testTag("player_main_toggle"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    enabled = activeTrack != null,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("player_next_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = if (activeTrack != null) Color.White else PlayerMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Minimal Monochrome Utility Row (every tool preserved, zero scrolling)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(
                    onClick = onCycleLoopMode,
                    modifier = Modifier.testTag("player_loop_button"),
                ) {
                    Icon(
                        imageVector = if (snapshot.loopMode == LoopMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Loop mode: ${snapshot.loopMode.label}",
                        tint = if (snapshot.loopMode == LoopMode.OFF) PlayerMuted else Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = onOpenTimerSheet,
                    modifier = Modifier.testTag("player_timer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Sleep timer",
                        tint = if (snapshot.isTimerActive) Color.White else PlayerMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = onOpenBreathing,
                    modifier = Modifier.testTag("player_breathe_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Air,
                        contentDescription = "Breathing exercise",
                        tint = PlayerMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = onOpenBedsideClock,
                    modifier = Modifier.testTag("player_clock_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = "Dim bedside clock",
                        tint = PlayerMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = {
                        onCompleteSleep()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("player_complete_sleep_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Complete sleep",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sleek Bottom Frosted Capsule (inspired by reference design — taps open Sound Mixer)
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF132D24),
                                Color(0xFF1F5340),
                                Color(0xFF12231E),
                            ),
                        ),
                    )
                    .clickable { showMixerSheet = true }
                    .testTag("player_sound_capsule"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = primaryAmbientName ?: "Sound Mix",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = if (activeAmbientCount > 0 || snapshot.isPlaying) Color(0xFF9DF2C8) else Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(Color.White.copy(alpha = 0.22f)),
                    )

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (activeAmbientCount > 0) "$activeAmbientCount Active" else sourceTag,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = "Volume ${(snapshot.musicVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }

    if (showMixerSheet) {
        SoundMixerBottomSheet(
            snapshot = snapshot,
            onDismiss = { showMixerSheet = false },
            onSetMusicVolume = onSetMusicVolume,
            onSetAmbientLevel = onSetAmbientLevel,
            onToggleAmbient = onToggleAmbient,
            onOpenAllSounds = {
                showMixerSheet = false
                onDismiss()
                onOpenSoundsTab()
            },
        )
    }

    if (showQueueSheet) {
        UpNextQueueSheet(
            queue = snapshot.queueTracks,
            activeTrack = activeTrack,
            onDismiss = { showQueueSheet = false },
            onSelectTrack = { track ->
                onPlayTrack(track)
                showQueueSheet = false
            },
        )
    }
}

@Composable
private fun WaveformBars(isPlaying: Boolean) {
    val transition = rememberInfiniteTransition(label = "eq")
    val barHeights = listOf(0.45f, 0.95f, 0.6f, 0.85f).mapIndexed { i, maxH ->
        val anim by transition.animateFloat(
            initialValue = 0.28f,
            targetValue = if (isPlaying) maxH else 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 420 + i * 95, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "eq_bar_$i",
        )
        anim
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(22.dp),
    ) {
        barHeights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(2.8.dp)
                    .height((h * 20).dp.coerceAtLeast(5.dp))
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = if (isPlaying) 0.94f else 0.42f)),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SoundMixerBottomSheet(
    snapshot: PlaybackSnapshot,
    onDismiss: () -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onSetAmbientLevel: (String, Float) -> Unit,
    onToggleAmbient: (String, Float) -> Unit,
    onOpenAllSounds: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141519),
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Sound Mixer & Volume",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                TextButton(onClick = onOpenAllSounds) {
                    Text("All 8 Sounds", color = Color.White)
                }
            }

            if (snapshot.activeTrack != null) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Music Volume", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        Text(
                            "${(snapshot.musicVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = PlayerMuted,
                        )
                    }
                    Slider(
                        value = snapshot.musicVolume,
                        onValueChange = onSetMusicVolume,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                        ),
                    )
                }
            }

            snapshot.activeAmbientLevels.entries.forEach { (id, level) ->
                val tpl = AmbientTemplates.byId(id) ?: return@forEach
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                ambientIconFor(id),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(tpl.title, style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                        Text(
                            "${(level * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = PlayerMuted,
                        )
                    }
                    Slider(
                        value = level,
                        onValueChange = { onSetAmbientLevel(id, it) },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                        ),
                    )
                }
            }

            val quickAdd = AmbientTemplates.all.filter { !snapshot.activeAmbientLevels.containsKey(it.id) }.take(5)
            if (quickAdd.isNotEmpty()) {
                Text(
                    text = "Add Layer",
                    style = MaterialTheme.typography.labelMedium,
                    color = PlayerMuted,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickAdd) { tpl ->
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.1f),
                            border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onToggleAmbient(tpl.id, tpl.defaultLevel) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    ambientIconFor(tpl.id),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "+ ${tpl.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpNextQueueSheet(
    queue: List<TrackEntity>,
    activeTrack: TrackEntity?,
    onDismiss: () -> Unit,
    onSelectTrack: (TrackEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141519),
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                "Up Next Queue",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
            Spacer(Modifier.height(10.dp))
            if (queue.isEmpty()) {
                Text(
                    "No music tracks in the queue yet. Pick songs from Library to line them up.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PlayerMuted,
                    modifier = Modifier.padding(vertical = 18.dp),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(queue, key = { it.id }) { track ->
                        val isCurrent = activeTrack?.id == track.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCurrent) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                                .clickable { onSelectTrack(track) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            com.example.ui.components.TrackArtworkThumb(
                                track = track,
                                size = 40.dp,
                                cornerRadius = 10.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PlayerMuted,
                                    maxLines = 1,
                                )
                            }
                            if (track.durationMs > 0L) {
                                Text(
                                    text = FormatUtils.formatDurationMs(track.durationMs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = PlayerMuted,
                                )
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    }
                }
            }
        }
    }
}
