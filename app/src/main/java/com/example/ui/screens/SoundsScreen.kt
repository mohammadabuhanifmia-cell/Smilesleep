package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.MixPresetEntity
import com.example.ui.components.ambientIconFor
import com.example.ui.components.rememberMonoPalette
import com.example.ui.theme.SmileTheme
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun SoundsScreen(
    playback: PlaybackSnapshot,
    presets: List<MixPresetEntity>,
    onToggleSound: (String, Float) -> Unit,
    onSetSoundLevel: (String, Float) -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onApplyPreset: (MixPresetEntity) -> Unit,
    onSavePreset: (String) -> Unit,
    onDeletePreset: (MixPresetEntity) -> Unit,
    onClearAllAmbient: () -> Unit,
) {
    val smile = SmileTheme.colors
    val mono = rememberMonoPalette()
    val primary = mono.ink
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }
    val activeCount = playback.activeAmbientLevels.count { it.value > 0.01f }

    val waveTransition = rememberInfiniteTransition(label = "sounds_eq")
    val wavePhase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 128.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Calm Figma-style Atmospheric Header Banner
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF0B0B0D),
                    border = BorderStroke(1.dp, mono.divider),
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_sounds_hero),
                            contentDescription = "Sleep soundscapes",
                            contentScale = ContentScale.Crop,
                            alpha = 0.34f,
                            modifier = Modifier
                                .matchParentSize(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF0B0B0D).copy(alpha = 0.76f),
                                            Color(0xFF0B0B0D).copy(alpha = 0.92f),
                                        ),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (activeCount > 0) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (activeCount > 0) {
                                            for (bar in 0..3) {
                                                val h = (5f + 7f * abs(sin(wavePhase + bar * 0.9f))).dp
                                                Box(
                                                    modifier = Modifier
                                                        .width(2.5.dp)
                                                        .height(h)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(Color.White),
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                        Text(
                                            text = if (activeCount > 0) "$activeCount PLAYING" else "SOUND STUDIO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                letterSpacing = 0.9.sp,
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }

                                Text(
                                    text = "Works offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Sleep Sounds",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.5).sp,
                                    ),
                                    color = Color.White,
                                )
                                Text(
                                    text = "Layer soft rain, ocean waves, and warm noise to unwind at your own pace.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.80f),
                                    lineHeight = 18.sp,
                                )
                            }

                            // Action bar only renders when at least 1 ambient sound is actively playing
                            AnimatedVisibility(
                                visible = activeCount > 0,
                                enter = fadeIn(tween(200)),
                                exit = fadeOut(tween(180)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { showSaveDialog = true }
                                            .testTag("save_mix_preset_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.BookmarkAdd,
                                                contentDescription = "Save current mix",
                                                tint = Color(0xFF0E1B2E),
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = "Save Mix",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF0E1B2E),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable(onClick = onClearAllAmbient)
                                            .testTag("clear_ambient_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Stop all ambient sounds",
                                                tint = Color.White,
                                                modifier = Modifier.size(17.dp),
                                            )
                                            Text(
                                                text = "Stop All",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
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

            // Music blend control when a song is loaded alongside ambient layers
            if (playback.activeTrack != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(mono.pill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = mono.ink,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Music Volume",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mono.muted,
                                    )
                                    Text(
                                        text = playback.activeTrack.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = mono.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = mono.pill,
                                ) {
                                    Text(
                                        text = "${(playback.musicVolume * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = mono.ink,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Slider(
                                value = playback.musicVolume,
                                onValueChange = onSetMusicVolume,
                                colors = SliderDefaults.colors(
                                    thumbColor = mono.ink,
                                    activeTrackColor = mono.ink,
                                    inactiveTrackColor = mono.pill,
                                ),
                            )
                        }
                    }
                }
            }

            // One-tap Curated Moods
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Quick Moods",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    val moods = remember {
                        listOf(
                            Triple("Midnight Rain", "rain", 0.72f),
                            Triple("Deep Ocean", "ocean", 0.65f),
                            Triple("Warm Brown", "brown", 0.58f),
                            Triple("Forest Night", "forest", 0.62f),
                            Triple("Cozy Fire", "fireplace", 0.55f),
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(moods) { (label, id, lvl) ->
                            val tpl = AmbientTemplates.all.firstOrNull { it.id == id }
                            val accent = if (tpl != null) {
                                if (smile.isNight) tpl.accentColorNight else tpl.accentColor
                            } else {
                                primary
                            }
                            val isOn = (playback.activeAmbientLevels[id] ?: 0f) > 0.01f
                            val bgColor by animateColorAsState(
                                targetValue = if (isOn) mono.accentBg else mono.pill,
                                animationSpec = tween(220),
                                label = "mood_bg",
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = bgColor,
                                border = BorderStroke(1.dp, if (isOn) mono.accentBg else mono.divider),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onToggleSound(id, lvl) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Icon(
                                        imageVector = ambientIconFor(id),
                                        contentDescription = null,
                                        tint = if (isOn) mono.accentFg else mono.ink,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isOn) mono.accentFg else mono.ink,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Saved Mix Presets Row
            if (presets.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Saved Mixes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(presets, key = { it.id }) { preset ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = smile.cardSurface,
                                    border = BorderStroke(1.dp, smile.divider),
                                    modifier = Modifier
                                        .width(216.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { onApplyPreset(preset) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(mono.pill),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = mono.ink,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = preset.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = preset.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(onClick = { onDeletePreset(preset) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete preset",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section Header for Sound Mixer Grid
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Ambient Layers",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (activeCount > 0) mono.accentBg else mono.pill,
                    ) {
                        Text(
                            text = if (activeCount > 0) "$activeCount active" else "Tap to blend",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (activeCount > 0) mono.accentFg else mono.muted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // Clean Figma-grade Sound Layer Tiles
            items(AmbientTemplates.all, key = { it.id }) { tpl ->
                val level = playback.activeAmbientLevels[tpl.id] ?: 0f
                val isActive = level > 0.01f
                val accent = if (smile.isNight) tpl.accentColorNight else tpl.accentColor
                val softBg = if (smile.isNight) tpl.softBgColorNight else tpl.softBgColor
                val borderColor by animateColorAsState(
                    targetValue = if (isActive) accent else smile.divider,
                    animationSpec = tween(220),
                    label = "layer_border",
                )

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isActive) mono.pill else mono.card,
                    border = BorderStroke(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) mono.ink else mono.divider,
                    ),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onToggleSound(tpl.id, tpl.defaultLevel) }
                        .testTag("ambient_card_${tpl.id}"),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isActive) mono.accentBg else mono.pill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = ambientIconFor(tpl.id),
                                        contentDescription = tpl.title,
                                        tint = if (isActive) mono.accentFg else mono.ink,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                if (isActive) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = mono.accentBg,
                                    ) {
                                        Text(
                                            text = "${(level * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = mono.accentFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = tpl.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mono.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Slider(
                                value = level,
                                onValueChange = { onSetSoundLevel(tpl.id, it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(28.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = if (isActive) mono.ink else mono.muted,
                                    activeTrackColor = mono.ink,
                                    inactiveTrackColor = mono.divider,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Mix Preset") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Preset name") },
                    placeholder = { Text("e.g., Cozy Midnight Rain") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePreset(presetName.ifBlank { "My Sleep Mix" })
                        presetName = ""
                        showSaveDialog = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            },
        )
    }
}
