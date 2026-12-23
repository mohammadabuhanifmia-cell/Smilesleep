package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackSnapshot
import com.example.data.AmbientTemplates
import com.example.data.MixPresetEntity
import com.example.ui.components.ambientIconFor
import com.example.ui.theme.SmileTheme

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
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 158.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Illustrated Aurora Soundscape Hero Banner
            item(span = { GridItemSpan(maxLineSpan) }) {
                val activeCount = playback.activeAmbientLevels.size
                val waveTransition = rememberInfiniteTransition(label = "sounds_eq")
                val wavePhase by waveTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 6.283185f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1600, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "wave_phase",
                )

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xFF0E1B2E),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_sounds_hero),
                            contentDescription = "Sleep soundscapes",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF091326).copy(alpha = 0.88f),
                                            Color(0xFF0F253E).copy(alpha = 0.56f),
                                            Color(0xFF091326).copy(alpha = 0.22f),
                                        ),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (activeCount > 0) Color(0xFF14B8A6).copy(alpha = 0.30f) else Color.White.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            if (activeCount > 0) {
                                                for (bar in 0..3) {
                                                    val h = (6f + 6f * kotlin.math.abs(kotlin.math.sin(wavePhase + bar * 0.9f))).dp
                                                    Box(
                                                        modifier = Modifier
                                                            .width(2.5.dp)
                                                            .height(h)
                                                            .clip(RoundedCornerShape(50))
                                                            .background(Color(0xFF5EEAD4)),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (activeCount > 0) "$activeCount LAYER${if (activeCount == 1) "" else "S"} PLAYING" else "OFFLINE STUDIO",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    letterSpacing = 0.8.sp,
                                                ),
                                                color = Color.White,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Sleep Sounds",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "Blend rain, ocean & soft noise offline",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.84f),
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.20f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { showSaveDialog = true }
                                        .testTag("save_mix_preset_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Rounded.BookmarkAdd,
                                            contentDescription = "Save current mix",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Save Mix",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                    }
                                }
                                if (activeCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.Black.copy(alpha = 0.34f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable(onClick = onClearAllAmbient)
                                            .testTag("clear_ambient_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                Icons.Rounded.ClearAll,
                                                contentDescription = "Mute all ambient sounds",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Mute All",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // One-tap Curated Mood Soundscapes (always visible)
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Instant Moods",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val moods = listOf(
                            Triple("Midnight Rain", "rain", 0.72f),
                            Triple("Deep Ocean", "ocean", 0.65f),
                            Triple("Warm Brown", "brown", 0.58f),
                            Triple("Forest Night", "forest", 0.62f),
                            Triple("Cozy Fire", "fireplace", 0.55f),
                        )
                        items(moods) { (label, id, lvl) ->
                            val tpl = AmbientTemplates.all.firstOrNull { it.id == id }
                            val accent = if (tpl != null) {
                                if (smile.isNight) tpl.accentColorNight else tpl.accentColor
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                            val isOn = (playback.activeAmbientLevels[id] ?: 0f) > 0.01f
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isOn) accent else smile.cardSurface,
                                border = BorderStroke(1.dp, if (isOn) accent else smile.divider),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onToggleSound(id, lvl) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = ambientIconFor(id),
                                        contentDescription = null,
                                        tint = if (isOn) Color.White else accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isOn) Color.White else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Music blend slider when a song is loaded alongside ambient templates
            if (playback.activeTrack != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = smile.blueSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Music Layer • ${playback.activeTrack.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${(playback.musicVolume * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = playback.musicVolume,
                                onValueChange = onSetMusicVolume,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }
                }
            }

            // Saved Mix Presets Row
            if (presets.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Text(
                            text = "Quick Mix Presets",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(presets, key = { it.id }) { preset ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = smile.cardSurface,
                                    border = BorderStroke(1.dp, smile.divider),
                                    modifier = Modifier
                                        .width(204.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onApplyPreset(preset) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(smile.blueSoft),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = preset.name,
                                                style = MaterialTheme.typography.titleSmall,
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
                                                Icons.Rounded.DeleteOutline,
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

            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "Sound Templates (${playback.activeAmbientLevels.size} active)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            items(AmbientTemplates.all, key = { it.id }) { tpl ->
                val level = playback.activeAmbientLevels[tpl.id] ?: 0f
                val isActive = level > 0.01f
                val accent = if (smile.isNight) tpl.accentColorNight else tpl.accentColor
                val softBg = if (smile.isNight) tpl.softBgColorNight else tpl.softBgColor

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(
                        width = if (isActive) 2.dp else 1.dp,
                        color = if (isActive) accent else smile.divider,
                    ),
                    shadowElevation = if (isActive) 3.dp else 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onToggleSound(tpl.id, tpl.defaultLevel) }
                        .testTag("ambient_card_${tpl.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isActive) {
                                    Brush.verticalGradient(
                                        colors = listOf(softBg.copy(alpha = 0.65f), smile.cardSurface),
                                    )
                                } else {
                                    Brush.verticalGradient(listOf(smile.cardSurface, smile.cardSurface))
                                },
                            ),
                    ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) accent else softBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = ambientIconFor(tpl.id),
                                    contentDescription = tpl.title,
                                    tint = if (isActive) Color.White else accent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            if (isActive) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = softBg,
                                ) {
                                    Text(
                                        text = "${(level * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = tpl.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = tpl.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(6.dp))
                        Slider(
                            value = level,
                            onValueChange = { onSetSoundLevel(tpl.id, it) },
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = softBg,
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
