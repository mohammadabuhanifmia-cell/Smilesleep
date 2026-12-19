package com.example.ui.components

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackSnapshot
import com.example.ui.theme.SmileTheme
import com.example.util.FormatUtils
import kotlinx.coroutines.delay
import java.util.Calendar

private data class BreathPattern(
    val id: String,
    val title: String,
    val subtitle: String,
    val phases: List<Pair<String, Int>>, // Label to seconds
)

private val breathPatterns = listOf(
    BreathPattern(
        id = "478",
        title = "4-7-8 Sleep",
        subtitle = "Slows heart rate quickly",
        phases = listOf("Inhale" to 4, "Hold" to 7, "Exhale" to 8),
    ),
    BreathPattern(
        id = "box",
        title = "Box Calm",
        subtitle = "Balances racing thoughts",
        phases = listOf("Inhale" to 4, "Hold" to 4, "Exhale" to 4, "Rest" to 4),
    ),
    BreathPattern(
        id = "46",
        title = "Gentle 4-6",
        subtitle = "Easy relaxing rhythm",
        phases = listOf("Inhale" to 4, "Exhale" to 6),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreathingCoachSheet(
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val smile = SmileTheme.colors
    val haptics = LocalHapticFeedback.current

    var selectedPattern by remember { mutableStateOf(breathPatterns.first()) }
    var targetCycles by remember { mutableIntStateOf(5) }
    var isRunning by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }
    var currentCycle by remember { mutableIntStateOf(1) }
    var phaseIndex by remember { mutableIntStateOf(0) }
    var secLeftInPhase by remember { mutableIntStateOf(selectedPattern.phases.first().second) }

    val currentPhase = selectedPattern.phases.getOrNull(phaseIndex) ?: selectedPattern.phases.first()
    val targetScale = when (currentPhase.first) {
        "Inhale" -> 1.0f
        "Hold" -> 0.96f
        "Exhale" -> 0.56f
        else -> 0.54f
    }
    val animatedScale by animateFloatAsState(
        targetValue = if (isRunning) targetScale else 0.62f,
        animationSpec = tween(
            durationMillis = (currentPhase.second * 1000).coerceAtLeast(500),
            easing = FastOutSlowInEasing,
        ),
        label = "breath_scale",
    )

    LaunchedEffect(isRunning, selectedPattern, phaseIndex, currentCycle) {
        if (!isRunning) return@LaunchedEffect
        val totalSec = currentPhase.second
        secLeftInPhase = totalSec
        for (s in totalSec downTo 1) {
            secLeftInPhase = s
            delay(1000L)
        }
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (phaseIndex < selectedPattern.phases.lastIndex) {
            phaseIndex++
        } else if (currentCycle < targetCycles) {
            phaseIndex = 0
            currentCycle++
        } else {
            isRunning = false
            isCompleted = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = smile.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Breathing Coach", style = MaterialTheme.typography.headlineMedium)
            Text(
                selectedPattern.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                breathPatterns.forEach { pattern ->
                    FilterChip(
                        selected = selectedPattern.id == pattern.id,
                        onClick = {
                            isRunning = false
                            isCompleted = false
                            selectedPattern = pattern
                            phaseIndex = 0
                            currentCycle = 1
                            secLeftInPhase = pattern.phases.first().second
                        },
                        label = { Text(pattern.title) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            val primary = MaterialTheme.colorScheme.primary
            val soft = smile.blueSoft
            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxR = size.minDimension / 2f
                    drawCircle(color = soft.copy(alpha = 0.7f), radius = maxR)
                    drawCircle(
                        color = primary.copy(alpha = 0.16f),
                        radius = maxR * (animatedScale + 0.08f).coerceAtMost(1f),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.42f), primary.copy(alpha = 0.18f)),
                        ),
                        radius = maxR * animatedScale,
                    )
                    drawCircle(
                        color = primary,
                        radius = maxR * animatedScale,
                        style = Stroke(width = 4f),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when {
                            isCompleted -> "Calm"
                            isRunning -> currentPhase.first
                            else -> "Ready"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (isRunning) {
                        Text(
                            text = "${secLeftInPhase}s",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 40.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = primary,
                        )
                    } else if (isCompleted) {
                        Text(
                            text = "Sweet dreams",
                            style = MaterialTheme.typography.bodyMedium,
                            color = primary,
                        )
                    } else {
                        Text(
                            text = "Cycle $currentCycle / $targetCycles",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Round $currentCycle of $targetCycles",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(3, 5, 8, 12).forEach { count ->
                    FilterChip(
                        selected = targetCycles == count,
                        onClick = { targetCycles = count },
                        label = { Text("${count}x") },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        isRunning = false
                        isCompleted = false
                        phaseIndex = 0
                        currentCycle = 1
                        secLeftInPhase = selectedPattern.phases.first().second
                    },
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }
                Button(
                    onClick = {
                        if (isCompleted) {
                            isCompleted = false
                            phaseIndex = 0
                            currentCycle = 1
                        }
                        isRunning = !isRunning
                    },
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp),
                ) {
                    Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRunning) "Pause" else "Start Breathing")
                }
            }
        }
    }
}

/**
 * Ultra-dim OLED nightstand clock that lowers screen brightness while visible
 * and restores original brightness when closed.
 */
@Composable
fun BedsideClockScreen(
    snapshot: PlaybackSnapshot,
    onTogglePlayPause: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val originalBrightness = window?.attributes?.screenBrightness
        if (window != null) {
            window.attributes = window.attributes.apply { screenBrightness = 0.08f }
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (window != null && originalBrightness != null) {
                window.attributes = window.attributes.apply { screenBrightness = originalBrightness }
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    var nowTime by remember {
        val cal = Calendar.getInstance()
        mutableStateOf(FormatUtils.formatAlarmTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)))
    }
    LaunchedEffect(Unit) {
        while (true) {
            val cal = Calendar.getInstance()
            nowTime = FormatUtils.formatAlarmTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
            delay(1000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04060A))
            .safeDrawingPadding()
            .padding(24.dp),
    ) {
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close bedside clock", tint = Color(0xFF6B7C93))
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = null,
                tint = Color(0xFF4E7FB8),
                modifier = Modifier.size(34.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = nowTime,
                color = Color(0xFFBBD2F0),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 58.sp,
                    fontWeight = FontWeight.Light,
                    fontFeatureSettings = "tnum",
                ),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (snapshot.isTimerActive) {
                    "Sleep timer • ${FormatUtils.formatTimerCountdown(snapshot.sleepTimerRemainingMs)}"
                } else {
                    snapshot.displayTitle
                },
                color = Color(0xFF6482A8),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(34.dp))
            Surface(
                shape = CircleShape,
                color = Color(0xFF101926),
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .clickable { onTogglePlayPause() },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                        tint = Color(0xFF7FAEE8),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }

        Text(
            text = "Nightstand dim mode • Tap X to exit",
            color = Color(0xFF44556B),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
