package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AlarmEntity
import com.example.ui.theme.SmileTheme
import com.example.util.LocalWeatherSnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class SkyLanternNote(
    val id: String,
    val text: String,
    val kind: String, // "let_go" or "gratitude"
    val colorId: String, // "amber", "rose", "mint", "blue"
    val createdAtMs: Long,
)

private enum class LanternTone(val id: String, val label: String, val glowHex: Long, val coreHex: Long) {
    AMBER("amber", "Amber Gold", 0xFFF59E0B, 0xFFFEF3C7),
    ROSE("rose", "Soft Rose", 0xFFF472B6, 0xFFFCE7F3),
    MINT("mint", "Moon Mint", 0xFF2DD4BF, 0xFFCCFBF1),
    BLUE("blue", "Star Blue", 0xFF60A5FA, 0xFFDBEAFE);

    companion object {
        fun byId(id: String?): LanternTone = entries.firstOrNull { it.id == id } ?: AMBER
    }
}

private fun parseLanterns(json: String): List<SkyLanternNote> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val text = o.optString("text").trim()
                if (text.isEmpty()) continue
                add(
                    SkyLanternNote(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        text = text,
                        kind = o.optString("kind", "let_go"),
                        colorId = o.optString("colorId", "amber"),
                        createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun encodeLanterns(items: List<SkyLanternNote>): String {
    val arr = JSONArray()
    items.take(40).forEach { item ->
        arr.put(
            JSONObject().apply {
                put("id", item.id)
                put("text", item.text)
                put("kind", item.kind)
                put("colorId", item.colorId)
                put("createdAtMs", item.createdAtMs)
            },
        )
    }
    return arr.toString()
}

private fun formatClock12(totalMinutes: Int): String {
    val norm = ((totalMinutes % 1440) + 1440) % 1440
    val h = norm / 60
    val m = norm % 60
    val ampm = if (h >= 12) "PM" else "AM"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return String.format(Locale.US, "%d:%02d %s", h12, m, ampm)
}

@Composable
fun SkyLanternsOrbitScreen(
    nextAlarm: AlarmEntity?,
    weather: LocalWeatherSnapshot?,
    savedLanternsJson: String,
    currentBedtimeHour: Int,
    currentBedtimeMinute: Int,
    onSaveLanternsJson: (String) -> Unit,
    onSetBedtimeReminder: (Int, Int) -> Unit,
    onStatusMessage: (String) -> Unit,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val smile = SmileTheme.colors
    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    var lanterns by remember(savedLanternsJson) {
        mutableStateOf(parseLanterns(savedLanternsJson))
    }

    // Target wake minutes initialized from real next alarm or 6:30 AM default
    var wakeMinutes by remember(nextAlarm?.id) {
        mutableIntStateOf(
            if (nextAlarm != null) (nextAlarm.hour * 60 + nextAlarm.minute) else (6 * 60 + 30),
        )
    }
    var selectedCycles by remember { mutableIntStateOf(5) } // 5 cycles = 7h 30m ideal

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("orbit_lantern_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sleep Orbit & Lanterns",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (activeTab == 0) "Interactive 24-hour circadian planner" else "Release worries into the night sky",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Segmented Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Sleep Orbit", "Sky Lanterns").forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else smile.mutedPill,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { activeTab = idx }
                            .testTag("orbit_tab_$idx"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (idx == 0) Icons.Rounded.Schedule else Icons.Rounded.NightsStay,
                                contentDescription = null,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (activeTab == 0) {
                SleepOrbitTab(
                    wakeMinutes = wakeMinutes,
                    selectedCycles = selectedCycles,
                    nextAlarm = nextAlarm,
                    weather = weather,
                    currentBedtimeHour = currentBedtimeHour,
                    currentBedtimeMinute = currentBedtimeMinute,
                    onWakeMinutesChange = { wakeMinutes = ((it % 1440) + 1440) % 1440 },
                    onSelectCycles = { selectedCycles = it },
                    onSetBedtimeReminder = { h, m ->
                        onSetBedtimeReminder(h, m)
                        onStatusMessage("Bedtime reminder set for ${formatClock12(h * 60 + m)}.")
                    },
                )
            } else {
                SkyLanternsTab(
                    lanterns = lanterns,
                    onReleaseLantern = { note ->
                        val updated = (listOf(note) + lanterns).take(40)
                        lanterns = updated
                        onSaveLanternsJson(encodeLanterns(updated))
                        onStatusMessage(
                            if (note.kind == "gratitude") "Gratitude lantern floating in your sky."
                            else "Worry released gently into the night.",
                        )
                    },
                    onDeleteLantern = { id ->
                        val updated = lanterns.filterNot { it.id == id }
                        lanterns = updated
                        onSaveLanternsJson(encodeLanterns(updated))
                    },
                )
            }
        }
    }
}

@Composable
private fun SleepOrbitTab(
    wakeMinutes: Int,
    selectedCycles: Int,
    nextAlarm: AlarmEntity?,
    weather: LocalWeatherSnapshot?,
    currentBedtimeHour: Int,
    currentBedtimeMinute: Int,
    onWakeMinutesChange: (Int) -> Unit,
    onSelectCycles: (Int) -> Unit,
    onSetBedtimeReminder: (Int, Int) -> Unit,
) {
    val smile = SmileTheme.colors
    val sleepLatencyMin = 14
    val cycleDurationMin = 90
    val sunriseHour = weather?.sunriseHour ?: 6.5f
    val sunsetHour = weather?.sunsetHour ?: 18.0f
    val sunriseText = weather?.sunriseLabel?.takeIf { it.isNotBlank() } ?: "6:30 AM"
    val sunsetText = weather?.sunsetLabel?.takeIf { it.isNotBlank() } ?: "6:00 PM"

    val targetSleepMin = ((wakeMinutes - (selectedCycles * cycleDurationMin + sleepLatencyMin)) % 1440 + 1440) % 1440
    val windDownMin = ((targetSleepMin - 45) % 1440 + 1440) % 1440

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Illustrated 24-Hour Interactive Solar-Lunar Orbit Card
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF0E1833),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wall_starlight),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.30f,
                        modifier = Modifier.matchParentSize(),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(15.dp))
                                Text("Rise $sunriseText", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = if (weather != null) "LIVE SOLAR ARC" else "24H ORBIT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFDE68A),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = Color(0xFFFB923C), modifier = Modifier.size(15.dp))
                                Text("Set $sunsetText", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Interactive Draggable Orbit Dial
                        Box(
                            modifier = Modifier
                                .size(258.dp)
                                .pointerInput(Unit) {
                                    detectDragGestures { change, _ ->
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val dx = change.position.x - cx
                                        val dy = change.position.y - cy
                                        val angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI + 90.0 + 360.0) % 360.0
                                        val snappedMin = ((angleDeg / 360.0) * 1440.0 / 15.0).roundToInt() * 15
                                        onWakeMinutesChange(snappedMin)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 20.dp.toPx()
                                val inset = stroke / 2f + 12.dp.toPx()
                                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                val topLeft = Offset(inset, inset)
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val radius = arcSize.width / 2f

                                // Full 24h night ring base
                                drawArc(
                                    color = Color.White.copy(alpha = 0.10f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )

                                // Daylight solar arc (sunrise -> sunset)
                                val riseDeg = (sunriseHour / 24f) * 360f - 90f
                                val daySweep = ((sunsetHour - sunriseHour + 24f) % 24f) / 24f * 360f
                                drawArc(
                                    color = Color(0xFFFBBF24).copy(alpha = 0.28f),
                                    startAngle = riseDeg,
                                    sweepAngle = daySweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke * 0.6f, cap = StrokeCap.Round),
                                )

                                // Wind-down twilight arc (45 min before sleep)
                                val windStartDeg = (windDownMin / 1440f) * 360f - 90f
                                val windSweep = (45f / 1440f) * 360f
                                drawArc(
                                    color = Color(0xFFFB923C),
                                    startAngle = windStartDeg,
                                    sweepAngle = windSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )

                                // Sleep Core Arc
                                val sleepStartDeg = (targetSleepMin / 1440f) * 360f - 90f
                                val sleepTotalMin = (selectedCycles * cycleDurationMin + sleepLatencyMin).toFloat()
                                val sleepSweep = (sleepTotalMin / 1440f) * 360f
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        0f to Color(0xFF818CF8),
                                        0.5f to Color(0xFF38BDF8),
                                        1f to Color(0xFF818CF8),
                                    ),
                                    startAngle = sleepStartDeg,
                                    sweepAngle = sleepSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )

                                // Subtle hour ticks
                                for (hr in 0 until 24 step 3) {
                                    val rad = ((hr / 24.0) * 360.0 - 90.0) * PI / 180.0
                                    val r1 = radius - stroke * 0.9f
                                    val r2 = radius - stroke * 0.55f
                                    drawLine(
                                        color = Color.White.copy(alpha = if (hr % 6 == 0) 0.55f else 0.24f),
                                        start = Offset(center.x + cos(rad).toFloat() * r1, center.y + sin(rad).toFloat() * r1),
                                        end = Offset(center.x + cos(rad).toFloat() * r2, center.y + sin(rad).toFloat() * r2),
                                        strokeWidth = if (hr % 6 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                    )
                                }

                                // Moon marker (target bedtime)
                                val bedRad = ((targetSleepMin / 1440.0) * 360.0 - 90.0) * PI / 180.0
                                val bedPt = Offset(
                                    center.x + cos(bedRad).toFloat() * radius,
                                    center.y + sin(bedRad).toFloat() * radius,
                                )
                                drawCircle(color = Color(0xFF818CF8).copy(alpha = 0.45f), radius = 15.dp.toPx(), center = bedPt)
                                drawCircle(color = Color(0xFFE0E7FF), radius = 9.dp.toPx(), center = bedPt)

                                // Sun marker (draggable wake time handle)
                                val wakeRad = ((wakeMinutes / 1440.0) * 360.0 - 90.0) * PI / 180.0
                                val wakePt = Offset(
                                    center.x + cos(wakeRad).toFloat() * radius,
                                    center.y + sin(wakeRad).toFloat() * radius,
                                )
                                drawCircle(color = Color(0xFFFBBF24).copy(alpha = 0.45f), radius = 18.dp.toPx(), center = wakePt)
                                drawCircle(color = Color(0xFFFDE047), radius = 11.dp.toPx(), center = wakePt)
                                drawCircle(color = Color(0xFF0E1833), radius = 4.dp.toPx(), center = wakePt)
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "WAKE AT",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFDE68A),
                                )
                                Text(
                                    text = formatClock12(wakeMinutes),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Sleep by ${formatClock12(targetSleepMin)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF93C5FD),
                                )
                                Text(
                                    text = "Drag sun handle to adjust",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.55f),
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Fine-tune wake time +/- 15m buttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onWakeMinutesChange(wakeMinutes - 15) }
                                    .testTag("orbit_wake_minus"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "15 minutes earlier", tint = Color.White)
                                }
                            }
                            if (nextAlarm != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onWakeMinutesChange(nextAlarm.hour * 60 + nextAlarm.minute) },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Sync Alarm (${formatClock12(nextAlarm.hour * 60 + nextAlarm.minute)})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onWakeMinutesChange(wakeMinutes + 15) }
                                    .testTag("orbit_wake_plus"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, contentDescription = "15 minutes later", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cycle Recommendation Cards
        item {
            Text(
                text = "Optimal Bedtime Windows",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Based on 90-minute sleep cycles plus a 14-minute drift-off buffer.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        items(listOf(6, 5, 4)) { cycles ->
            val durationMin = cycles * cycleDurationMin
            val bedMin = ((wakeMinutes - (durationMin + sleepLatencyMin)) % 1440 + 1440) % 1440
            val bedH = bedMin / 60
            val bedM = bedMin % 60
            val selected = selectedCycles == cycles
            val isCurrentReminder = currentBedtimeHour == bedH && currentBedtimeMinute == bedM
            val badge = when (cycles) {
                6 -> "DEEP REST"
                5 -> "IDEAL BALANCE"
                else -> "QUICK NIGHT"
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = smile.cardSurface,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else smile.divider,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectCycles(cycles) },
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) smile.blueSoft else smile.mutedPill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = formatClock12(bedMin),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (cycles == 5) smile.successSoft else smile.mutedPill,
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = if (cycles == 5) smile.successIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "$cycles cycles · ${durationMin / 60}h ${durationMin % 60}m asleep · wind down ${formatClock12(bedMin - 45)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isCurrentReminder) smile.successSoft else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSetBedtimeReminder(bedH, bedM) }
                            .testTag("set_bedtime_cycles_$cycles"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isCurrentReminder) {
                                Icon(Icons.Rounded.Check, contentDescription = "Active reminder", tint = smile.successIcon, modifier = Modifier.size(18.dp))
                            } else {
                                Text(
                                    text = "Set",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SkyLanternsTab(
    lanterns: List<SkyLanternNote>,
    onReleaseLantern: (SkyLanternNote) -> Unit,
    onDeleteLantern: (String) -> Unit,
) {
    val smile = SmileTheme.colors
    var thought by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("let_go") }
    var tone by remember { mutableStateOf(LanternTone.AMBER) }
    var launchBoostSec by remember { mutableFloatStateOf(-1f) }
    var lastLaunchedTone by remember { mutableStateOf(LanternTone.AMBER) }

    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    timeSec += dt
                    if (launchBoostSec >= 0f) {
                        launchBoostSec += dt
                        if (launchBoostSec > 4.2f) launchBoostSec = -1f
                    }
                }
                lastNs = ns
            }
        }
    }

    val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Living Sky Lanterns Night Canvas
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF0A1124),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(224.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wall_lanterns),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.42f,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF080E20).copy(alpha = 0.72f),
                                        Color(0xFF101936).copy(alpha = 0.35f),
                                        Color(0xFF080E20).copy(alpha = 0.78f),
                                    ),
                                ),
                            ),
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Soft twinkling starfield
                        for (i in 0 until 24) {
                            val sx = w * ((i * 0.137f + 0.04f) % 0.94f + 0.03f)
                            val sy = h * ((i * 0.091f) % 0.65f + 0.04f)
                            val tw = 0.35f + 0.65f * ((sin(timeSec * (1.2f + (i % 3) * 0.5f) + i * 1.9f) + 1f) * 0.5f)
                            drawCircle(
                                color = Color(0xFFFDE68A).copy(alpha = tw * 0.55f),
                                radius = (1.3f + (i % 2) * 0.8f).dp.toPx(),
                                center = Offset(sx, sy),
                            )
                        }

                        // Gently rising archived lanterns (up to 7 visible in sky at once)
                        lanterns.take(7).forEachIndexed { idx, item ->
                            val t = (timeSec * (0.045f + (idx % 3) * 0.012f) + idx * 0.145f) % 1f
                            val lt = LanternTone.byId(item.colorId)
                            val lx = w * (0.14f + (idx * 0.13f) % 0.74f) + sin(timeSec * 0.9f + idx * 1.7f) * 14.dp.toPx()
                            val ly = h * 1.08f - t * (h * 1.24f)
                            val scale = 0.68f + (idx % 3) * 0.14f
                            drawPaperLantern(
                                center = Offset(lx, ly),
                                scale = scale,
                                glowColor = Color(lt.glowHex),
                                coreColor = Color(lt.coreHex),
                                flicker = 0.88f + 0.12f * sin(timeSec * 5.2f + idx * 2.1f),
                            )
                        }

                        // Hero freshly released lantern floating up with rising embers!
                        if (launchBoostSec >= 0f) {
                            val p = (launchBoostSec / 4.2f).coerceIn(0f, 1f)
                            val lx = w * 0.5f + sin(p * PI * 3.0).toFloat() * 18.dp.toPx()
                            val ly = h * 0.95f - p * (h * 1.15f)
                            val fade = (1f - (p - 0.75f).coerceAtLeast(0f) / 0.25f).coerceIn(0f, 1f)
                            drawPaperLantern(
                                center = Offset(lx, ly),
                                scale = 1.28f - p * 0.45f,
                                glowColor = Color(lastLaunchedTone.glowHex).copy(alpha = fade),
                                coreColor = Color(lastLaunchedTone.coreHex).copy(alpha = fade),
                                flicker = 0.92f + 0.08f * sin(timeSec * 8f),
                            )
                            // Embers trail
                            for (e in 0..5) {
                                val ex = lx + sin(timeSec * 4f + e * 1.4f) * (6f + e * 3f).dp.toPx()
                                val ey = ly + (16f + e * 9f).dp.toPx()
                                drawCircle(
                                    color = Color(lastLaunchedTone.coreHex).copy(alpha = fade * (0.55f - e * 0.08f)),
                                    radius = (2.2f - e * 0.25f).dp.toPx(),
                                    center = Offset(ex, ey),
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                    ) {
                        Text(
                            text = "${lanterns.size} Lantern${if (lanterns.size == 1) "" else "s"} in Your Sky",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Text(
                            text = "Private on-device sky journal · never shared publicly",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.76f),
                        )
                    }
                }
            }
        }

        // Compose & Release Lantern Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Fold a Night Lantern",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("let_go" to "Let Go of Worry", "gratitude" to "Keep Gratitude").forEach { (id, label) ->
                            val selected = kind == id
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) MaterialTheme.colorScheme.primary else smile.mutedPill,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { kind = id },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = thought,
                        onValueChange = { if (it.length <= 140) thought = it },
                        placeholder = {
                            Text(
                                if (kind == "let_go") "Write what you want to release before sleep…"
                                else "Write one quiet blessing from today…",
                            )
                        },
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(tone.glowHex),
                            unfocusedBorderColor = smile.divider,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lantern_thought_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LanternTone.entries.forEach { t ->
                            val selected = tone == t
                            Surface(
                                shape = CircleShape,
                                color = Color(t.glowHex).copy(alpha = if (selected) 0.26f else 0.12f),
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Color(t.glowHex) else Color.Transparent),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { tone = t },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(t.glowHex)),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = {
                                val trimmed = thought.trim()
                                if (trimmed.isNotEmpty()) {
                                    val note = SkyLanternNote(
                                        id = UUID.randomUUID().toString(),
                                        text = trimmed,
                                        kind = kind,
                                        colorId = tone.id,
                                        createdAtMs = System.currentTimeMillis(),
                                    )
                                    lastLaunchedTone = tone
                                    launchBoostSec = 0f
                                    thought = ""
                                    onReleaseLantern(note)
                                }
                            },
                            enabled = thought.isNotBlank(),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(tone.glowHex),
                                contentColor = Color(0xFF1A1205),
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("release_lantern_button"),
                        ) {
                            Text("Release Lantern", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // Archive List
        if (lanterns.isNotEmpty()) {
            item {
                Text(
                    text = "Released Lantern Archive",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(lanterns, key = { it.id }) { item ->
                val lt = LanternTone.byId(item.colorId)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(lt.glowHex).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(lt.glowHex)),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "${if (item.kind == "gratitude") "Gratitude" else "Let Go"} · ${dateFmt.format(Date(item.createdAtMs))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDeleteLantern(item.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete lantern note",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = smile.mutedPill,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Your sky is quiet tonight. Write a worry to let go or a gratitude to keep, and watch it drift into your constellation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun DrawScope.drawPaperLantern(
    center: Offset,
    scale: Float,
    glowColor: Color,
    coreColor: Color,
    flicker: Float,
) {
    val bodyW = 24.dp.toPx() * scale
    val bodyH = 30.dp.toPx() * scale

    // Outer ambient halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = 0.45f * flicker), Color.Transparent),
            center = center,
            radius = bodyH * 1.45f,
        ),
        radius = bodyH * 1.45f,
        center = center,
    )

    // Tapered paper lantern silhouette
    val path = Path().apply {
        moveTo(center.x - bodyW * 0.42f, center.y - bodyH * 0.50f)
        lineTo(center.x + bodyW * 0.42f, center.y - bodyH * 0.50f)
        quadraticTo(center.x + bodyW * 0.58f, center.y, center.x + bodyW * 0.30f, center.y + bodyH * 0.46f)
        lineTo(center.x - bodyW * 0.30f, center.y + bodyH * 0.46f)
        quadraticTo(center.x - bodyW * 0.58f, center.y, center.x - bodyW * 0.42f, center.y - bodyH * 0.50f)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(glowColor, coreColor),
            startY = center.y - bodyH * 0.50f,
            endY = center.y + bodyH * 0.46f,
        ),
    )

    // Warm flame center
    drawCircle(
        color = Color.White.copy(alpha = 0.78f * flicker),
        radius = bodyW * 0.19f,
        center = Offset(center.x, center.y + bodyH * 0.16f),
    )
    // Rim line
    drawLine(
        color = Color(0xFF451A03).copy(alpha = 0.35f),
        start = Offset(center.x - bodyW * 0.28f, center.y + bodyH * 0.46f),
        end = Offset(center.x + bodyW * 0.28f, center.y + bodyH * 0.46f),
        strokeWidth = 2.dp.toPx() * scale,
        cap = StrokeCap.Round,
    )
}
