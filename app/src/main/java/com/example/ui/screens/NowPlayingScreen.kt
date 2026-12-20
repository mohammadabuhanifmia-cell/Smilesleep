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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.PlaybackSnapshot
import com.example.data.AmbientTemplates
import com.example.data.LoopMode
import com.example.data.TrackEntity
import com.example.data.TrackSourceType
import com.example.ui.components.ambientIconFor
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils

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

    val smile = SmileTheme.colors
    var showQueueSheet by remember { mutableStateOf(false) }

    // Smooth dragging state so seekbar never fights live ticker
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val activeTrack = snapshot.activeTrack
    val isFav = activeTrack != null && favoriteTrackIds.contains(activeTrack.id)
    val hasMusicDuration = activeTrack != null && snapshot.durationMs > 0L
    val liveFraction = if (hasMusicDuration) {
        (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val shownFraction = if (isDraggingSeek) dragFraction else liveFraction

    val sourceTag = when {
        activeTrack != null -> when (activeTrack.parsedSource) {
            TrackSourceType.LOCAL_MEDIASTORE -> "DEVICE MUSIC"
            TrackSourceType.IMPORTED_SAF -> "IMPORTED FILE"
            TrackSourceType.DOWNLOADED_URL -> "OFFLINE AUDIO"
            TrackSourceType.STREAM_URL -> "AUDIO STREAM"
            TrackSourceType.YOUTUBE_LINK -> "YOUTUBE AUDIO"
        }
        snapshot.activeAmbientLevels.isNotEmpty() -> "OFFLINE AMBIENT MIX"
        else -> "SMILESLEEP PLAYER"
    }

    val pulse = rememberInfiniteTransition(label = "np_pulse")
    val artScale by pulse.animateFloat(
        initialValue = 1.0f,
        targetValue = if (snapshot.isPlaying) 1.035f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "art_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (smile.isNight) {
                        listOf(Color(0xFF132238), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
                    } else {
                        listOf(Color(0xFFEAF3FE), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
                    },
                ),
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = CircleShape,
                    color = smile.cardSurface,
                    shadowElevation = if (smile.isNight) 0.dp else 2.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() }
                        .testTag("player_collapse_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize player",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = smile.blueSoft,
                    ) {
                        Text(
                            text = sourceTag,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeTrack != null) {
                        IconButton(
                            onClick = { onToggleFavorite(activeTrack) },
                            modifier = Modifier.testTag("player_favorite_button"),
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFav) "Remove from favorites" else "Save to favorites",
                                tint = if (isFav) smile.coralIcon else MaterialTheme.colorScheme.onSurface,
                            )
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
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hero Artwork Card
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 310.dp)
                    .aspectRatio(1f)
                    .scale(artScale)
                    .shadow(
                        elevation = if (smile.isNight) 0.dp else 18.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                    )
                    .clip(RoundedCornerShape(30.dp))
                    .background(smile.cardSurface),
                contentAlignment = Alignment.Center,
            ) {
                if (activeTrack != null) {
                    com.example.ui.components.TrackArtworkThumb(
                        track = activeTrack,
                        size = 310.dp,
                        cornerRadius = 30.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val primaryAmbient = snapshot.activeAmbientLevels.keys.firstOrNull()
                        ?.let { AmbientTemplates.byId(it) }
                    val accent = if (primaryAmbient != null) {
                        if (smile.isNight) primaryAmbient.accentColorNight else primaryAmbient.accentColor
                    } else MaterialTheme.colorScheme.primary
                    val softBg = if (primaryAmbient != null) {
                        if (smile.isNight) primaryAmbient.softBgColorNight else primaryAmbient.softBgColor
                    } else smile.blueSoft

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(accent.copy(alpha = 0.24f), softBg, smile.cardSurface),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(152.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(112.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (primaryAmbient != null && activeTrack == null) {
                                    Icon(
                                        imageVector = ambientIconFor(primaryAmbient.id),
                                        contentDescription = primaryAmbient.title,
                                        tint = accent,
                                        modifier = Modifier.size(54.dp),
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.smilesleep_logo),
                                        contentDescription = "Smilesleep",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(96.dp)
                                            .clip(CircleShape),
                                    )
                                }
                            }
                        }
                    }
                }

                // Live subtle status chip pinned at bottom of artwork
                if (snapshot.isTimerActive || snapshot.isFadingOut) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp),
                    ) {
                        Text(
                            text = if (snapshot.isFadingOut) {
                                "Fading gently • ${FormatUtils.formatTimerCountdown(snapshot.sleepTimerRemainingMs)}"
                            } else {
                                "Sleep in ${FormatUtils.formatTimerCountdown(snapshot.sleepTimerRemainingMs)}"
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
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Animated gentle equalizer bars
            EqualizerBars(isPlaying = snapshot.isPlaying)

            Spacer(modifier = Modifier.height(14.dp))

            // Track Title & Subtitle
            Text(
                text = snapshot.displayTitle,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = snapshot.displaySubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Seekbar or Infinite Ambient Progress Bar
            if (hasMusicDuration) {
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
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = smile.blueSoft,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_seek_slider"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = FormatUtils.formatDurationMs((shownFraction * snapshot.durationMs).toLong()),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = FormatUtils.formatDurationMs(snapshot.durationMs),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                // Gapless Ambient / Timer bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = smile.blueSoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val timerProgress = if (snapshot.sleepTimerTotalMs > 0L && snapshot.isTimerActive) {
                            1f - (snapshot.sleepTimerRemainingMs.toFloat() / snapshot.sleepTimerTotalMs.toFloat()).coerceIn(0f, 1f)
                        } else 1f
                        LinearProgressIndicator(
                            progress = { timerProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = smile.cardSurface,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (snapshot.isTimerActive) {
                                "${FormatUtils.formatTimerCountdown(snapshot.sleepTimerRemainingMs)} left before gentle fade-out"
                            } else {
                                "∞ Gapless Background Loop • Safe to lock screen"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Primary Transport Controls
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
                        tint = if (snapshot.loopMode == LoopMode.OFF) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    enabled = activeTrack != null,
                    modifier = Modifier.testTag("player_prev_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = if (activeTrack != null) MaterialTheme.colorScheme.onSurface else smile.navInactive.copy(alpha = 0.4f),
                        modifier = Modifier.size(36.dp),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .clickable { onTogglePlayPause() }
                        .testTag("player_main_toggle"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    enabled = activeTrack != null,
                    modifier = Modifier.testTag("player_next_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = if (activeTrack != null) MaterialTheme.colorScheme.onSurface else smile.navInactive.copy(alpha = 0.4f),
                        modifier = Modifier.size(36.dp),
                    )
                }

                IconButton(
                    onClick = onOpenTimerSheet,
                    modifier = Modifier.testTag("player_timer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Sleep timer",
                        tint = if (snapshot.isTimerActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Quick Action Pill Row (Sleep Tools + Complete Sleep)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerActionPill(
                    icon = Icons.Rounded.Air,
                    label = "Breathe",
                    highlighted = false,
                    onClick = onOpenBreathing,
                    modifier = Modifier.weight(1f),
                )
                PlayerActionPill(
                    icon = Icons.Rounded.Bedtime,
                    label = "Dim Clock",
                    highlighted = false,
                    onClick = onOpenBedsideClock,
                    modifier = Modifier.weight(1f),
                )
                PlayerActionPill(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    label = "Queue",
                    highlighted = false,
                    onClick = { showQueueSheet = true },
                    modifier = Modifier.weight(1f),
                )
                PlayerActionPill(
                    icon = Icons.Rounded.CheckCircle,
                    label = "Complete",
                    highlighted = true,
                    onClick = {
                        onCompleteSleep()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_complete_sleep_button"),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Clean White Volume & Ambient Blend Card (matches screenshot aesthetic)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                shadowElevation = if (smile.isNight) 0.dp else 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Sound Mixer & Volume",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        TextButton(onClick = {
                            onDismiss()
                            onOpenSoundsTab()
                        }) {
                            Text("All 8 Sounds")
                        }
                    }

                    if (activeTrack != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Music volume",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Music Volume • ${(snapshot.musicVolume * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Slider(
                                    value = snapshot.musicVolume,
                                    onValueChange = onSetMusicVolume,
                                )
                            }
                        }
                    }

                    snapshot.activeAmbientLevels.entries.take(3).forEach { (id, level) ->
                        val tpl = AmbientTemplates.byId(id) ?: return@forEach
                        val accent = if (smile.isNight) tpl.accentColorNight else tpl.accentColor
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                ambientIconFor(id),
                                contentDescription = tpl.title,
                                tint = accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tpl.title} • ${(level * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Slider(
                                    value = level,
                                    onValueChange = { onSetAmbientLevel(id, it) },
                                    colors = SliderDefaults.colors(
                                        thumbColor = accent,
                                        activeTrackColor = accent,
                                    ),
                                )
                            }
                        }
                    }

                    // Quick ambient add chips if fewer than 3 active
                    val quickAdd = AmbientTemplates.all.filter { !snapshot.activeAmbientLevels.containsKey(it.id) }.take(4)
                    if (quickAdd.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickAdd) { tpl ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = smile.mutedPill,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onToggleAmbient(tpl.id, tpl.defaultLevel) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            ambientIconFor(tpl.id),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("+ ${tpl.title}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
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
private fun EqualizerBars(isPlaying: Boolean) {
    val transition = rememberInfiniteTransition(label = "eq")
    val barHeights = listOf(0.45f, 0.85f, 0.55f, 1.0f, 0.65f, 0.9f, 0.4f).mapIndexed { i, maxH ->
        val anim by transition.animateFloat(
            initialValue = 0.22f,
            targetValue = if (isPlaying) maxH else 0.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 480 + i * 110, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "eq_bar_$i",
        )
        anim
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(26.dp),
    ) {
        barHeights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((h * 24).dp.coerceAtLeast(5.dp))
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isPlaying) 0.9f else 0.3f)),
            )
        }
    }
}

@Composable
private fun PlayerActionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    Surface(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) smile.blueSoft else smile.cardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) MaterialTheme.colorScheme.primary else smile.divider,
        ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
    val smile = SmileTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = smile.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Up Next Queue", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            if (queue.isEmpty()) {
                Text(
                    "No music tracks in the queue yet. Pick songs from Library to line them up!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                .background(if (isCurrent) smile.blueSoft else Color.Transparent)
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
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            if (track.durationMs > 0L) {
                                Text(
                                    text = FormatUtils.formatDurationMs(track.durationMs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        HorizontalDivider(color = smile.divider.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}
