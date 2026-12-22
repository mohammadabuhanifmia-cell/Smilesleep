package com.example.ui.screens.dreamguard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private val RadarBg = Color(0xFF070D19)
private val RadarPanel = Color(0xFF0F192B)
private val RadarBorder = Color(0xFF1F3354)
private val RadarGrid = Color(0xFF19304E)
private val RadarCyan = Color(0xFF38BDF8)
private val RadarEmerald = Color(0xFF10B981)
private val RadarAmber = Color(0xFFF59E0B)
private val RadarCrimson = Color(0xFFEF4444)

private data class RadarEnemy(
    val id: Int,
    val x: Float, // normalized -1..1
    val y: Float, // normalized -1..1
    val speed: Float,
    val hp: Int,
    val maxHp: Int,
    val damage: Int,
    val flashSec: Float = 0f,
)

private data class RadarLaser(
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val ttl: Float,
)

private data class RadarBurst(
    val x: Float,
    val y: Float,
    val ttl: Float,
    val color: Color,
)

private enum class RadarPhase { READY, ACTIVE, WAVE_CLEAR, VICTORY, GAME_OVER }

/**
 * High-tech military radar / command center base defense game.
 * Zero emojis, zero cartoon buildings or characters.
 */
@Composable
fun TacticalRadarMode(
    onCompleteSession: (minutesSlept: Int, coinsEarned: Int, victory: Boolean) -> Unit,
    onExit: () -> Unit,
) {
    val rng = remember { Random(System.currentTimeMillis()) }
    var phase by remember { mutableStateOf(RadarPhase.READY) }
    var wave by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var gold by remember { mutableIntStateOf(80) }
    var baseHp by remember { mutableIntStateOf(100) }
    var maxBaseHp by remember { mutableIntStateOf(100) }
    var shield by remember { mutableIntStateOf(50) }
    var maxShield by remember { mutableIntStateOf(50) }
    var defenseNodes by remember { mutableIntStateOf(1) } // max 4 orbiting turrets
    var baseLevel by remember { mutableIntStateOf(1) }
    var enemies by remember { mutableStateOf<List<RadarEnemy>>(emptyList()) }
    var lasers by remember { mutableStateOf<List<RadarLaser>>(emptyList()) }
    var bursts by remember { mutableStateOf<List<RadarBurst>>(emptyList()) }
    var radarAngle by remember { mutableFloatStateOf(0f) }
    var turretCooldown by remember { mutableFloatStateOf(0f) }
    var spawnRemaining by remember { mutableIntStateOf(0) }
    var spawnTimer by remember { mutableFloatStateOf(0f) }
    var nextEnemyId by remember { mutableIntStateOf(1) }
    var totalElapsedSec by remember { mutableFloatStateOf(0f) }
    var rewardsCommitted by remember { mutableStateOf(false) }

    val maxWaves = 5

    fun spawnEnemyForWave(w: Int): RadarEnemy {
        val angle = rng.nextFloat() * (2f * PI.toFloat())
        val dist = 0.94f
        val hp = 26 + w * 14
        return RadarEnemy(
            id = nextEnemyId++,
            x = cos(angle) * dist,
            y = sin(angle) * dist,
            speed = 0.085f + w * 0.015f,
            hp = hp,
            maxHp = hp,
            damage = 8 + w * 3,
        )
    }

    fun startWave(w: Int) {
        wave = w
        spawnRemaining = 5 + w * 3
        spawnTimer = 0.4f
        phase = RadarPhase.ACTIVE
    }

    fun resetGame() {
        phase = RadarPhase.READY
        wave = 1
        score = 0
        gold = 80
        baseHp = 100
        maxBaseHp = 100
        shield = 50
        maxShield = 50
        defenseNodes = 1
        baseLevel = 1
        enemies = emptyList()
        lasers = emptyList()
        bursts = emptyList()
        spawnRemaining = 0
        totalElapsedSec = 0f
        rewardsCommitted = false
    }

    LaunchedEffect(phase) {
        if (phase != RadarPhase.ACTIVE) return@LaunchedEffect
        var lastNanos = 0L
        while (phase == RadarPhase.ACTIVE) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now

                totalElapsedSec += dt
                radarAngle = (radarAngle + dt * 78f) % 360f

                // Spawn queue
                if (spawnRemaining > 0) {
                    spawnTimer -= dt
                    if (spawnTimer <= 0f) {
                        enemies = enemies + spawnEnemyForWave(wave)
                        spawnRemaining -= 1
                        spawnTimer = (1.65f - wave * 0.16f).coerceAtLeast(0.65f)
                    }
                }

                // Move enemies toward center core (0,0)
                var nextEnemies = enemies.map { e ->
                    val d = hypot(e.x, e.y).coerceAtLeast(0.001f)
                    val step = e.speed * dt
                    e.copy(
                        x = e.x - (e.x / d) * step,
                        y = e.y - (e.y / d) * step,
                        flashSec = (e.flashSec - dt).coerceAtLeast(0f),
                    )
                }

                // Check core impact
                val reached = nextEnemies.filter { hypot(it.x, it.y) <= 0.16f }
                if (reached.isNotEmpty()) {
                    var s = shield
                    var h = baseHp
                    reached.forEach { hit ->
                        val absorb = minOf(s, hit.damage)
                        s -= absorb
                        val bleed = hit.damage - absorb
                        h = (h - bleed).coerceAtLeast(0)
                        bursts = bursts + RadarBurst(hit.x, hit.y, 0.35f, RadarCrimson)
                    }
                    shield = s
                    baseHp = h
                    nextEnemies = nextEnemies.filter { hypot(it.x, it.y) > 0.16f }
                }

                // Auto Defense Nodes fire glowing laser lines every 1.5s
                turretCooldown -= dt
                if (turretCooldown <= 0f && nextEnemies.isNotEmpty()) {
                    turretCooldown = 1.5f
                    val turretDamage = 12 + baseLevel * 6
                    val sorted = nextEnemies.sortedBy { hypot(it.x, it.y) }.toMutableList()
                    val newLasers = mutableListOf<RadarLaser>()
                    val newBursts = mutableListOf<RadarBurst>()
                    for (nodeIdx in 0 until defenseNodes) {
                        val target = sorted.getOrNull(nodeIdx % sorted.size) ?: break
                        val nodeAngle = ((nodeIdx * (360f / defenseNodes)) + radarAngle * 0.25f) * (PI.toFloat() / 180f)
                        val nx = cos(nodeAngle) * 0.22f
                        val ny = sin(nodeAngle) * 0.22f
                        newLasers.add(RadarLaser(nx, ny, target.x, target.y, 0.28f))
                        val newHp = target.hp - turretDamage
                        val idxInAll = nextEnemies.indexOfFirst { it.id == target.id }
                        if (idxInAll >= 0) {
                            if (newHp <= 0) {
                                newBursts.add(RadarBurst(target.x, target.y, 0.4f, RadarCyan))
                                score += 50
                                gold += 14
                                nextEnemies = nextEnemies.filterNot { it.id == target.id }
                            } else {
                                nextEnemies = nextEnemies.toMutableList().apply {
                                    set(idxInAll, target.copy(hp = newHp, flashSec = 0.16f))
                                }
                            }
                        }
                    }
                    lasers = lasers + newLasers
                    bursts = bursts + newBursts
                }

                enemies = nextEnemies
                lasers = lasers.mapNotNull { l -> val r = l.ttl - dt; if (r > 0f) l.copy(ttl = r) else null }
                bursts = bursts.mapNotNull { b -> val r = b.ttl - dt; if (r > 0f) b.copy(ttl = r) else null }

                if (baseHp <= 0) {
                    phase = RadarPhase.GAME_OVER
                } else if (spawnRemaining <= 0 && enemies.isEmpty()) {
                    if (wave >= maxWaves) {
                        score += 250
                        phase = RadarPhase.VICTORY
                    } else {
                        gold += 35
                        phase = RadarPhase.WAVE_CLEAR
                    }
                }
            }
        }
    }

    LaunchedEffect(phase, rewardsCommitted) {
        if (!rewardsCommitted && (phase == RadarPhase.VICTORY || phase == RadarPhase.GAME_OVER)) {
            rewardsCommitted = true
            val mins = ((totalElapsedSec / 60f).toInt() + wave).coerceAtLeast(if (phase == RadarPhase.VICTORY) 4 else 1)
            val coinBonus = (score / 12) + if (phase == RadarPhase.VICTORY) 60 else 0
            onCompleteSession(mins, coinBonus, phase == RadarPhase.VICTORY)
        }
    }

    BackHandler {
        if (!rewardsCommitted && score > 0) {
            onCompleteSession((totalElapsedSec / 60f).toInt().coerceAtLeast(1), score / 15, false)
        }
        onExit()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RadarBg)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("tactical_radar_mode"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Command Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (!rewardsCommitted && score > 0) {
                        onCompleteSession((totalElapsedSec / 60f).toInt().coerceAtLeast(1), score / 15, false)
                    }
                    onExit()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit Radar Defense", tint = RadarCyan)
                }
                Column {
                    Text(
                        text = "COMMAND SECTOR",
                        color = RadarCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        text = "WAVE $wave/$maxWaves  |  SCORE $score",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = RadarPanel,
                border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = "GOLD: $gold",
                    color = RadarAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        // Core HP & Shield Telemetry Bars
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = RadarPanel,
            border = BorderStroke(1.dp, RadarBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("CORE HP", color = RadarEmerald, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Text("$baseHp/$maxBaseHp", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                    LinearProgressIndicator(
                        progress = { (baseHp.toFloat() / maxBaseHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        color = if (baseHp > maxBaseHp * 0.35f) RadarEmerald else RadarCrimson,
                        trackColor = Color(0xFF0A1220),
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("SHIELD RING", color = RadarCyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Text("$shield/$maxShield", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                    LinearProgressIndicator(
                        progress = { (shield.toFloat() / maxShield.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        color = RadarCyan,
                        trackColor = Color(0xFF0A1220),
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    )
                }
            }
        }

        // Military Tactical Grid Radar Arena
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(RadarBg)
                .pointerInput(phase, enemies, baseLevel) {
                    detectTapGestures { tapOffset ->
                        if (phase != RadarPhase.ACTIVE) return@detectTapGestures
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val radius = minOf(size.width, size.height) * 0.46f
                        val tx = (tapOffset.x - cx) / radius
                        val ty = (tapOffset.y - cy) / radius
                        val hit = enemies.minByOrNull { hypot(it.x - tx, it.y - ty) }
                        if (hit != null && hypot(hit.x - tx, hit.y - ty) <= 0.2f) {
                            val dmg = 18 + baseLevel * 8
                            val newHp = hit.hp - dmg
                            bursts = bursts + RadarBurst(hit.x, hit.y, 0.32f, RadarCrimson)
                            if (newHp <= 0) {
                                enemies = enemies.filterNot { it.id == hit.id }
                                score += 40
                                gold += 12
                            } else {
                                enemies = enemies.map {
                                    if (it.id == hit.id) it.copy(hp = newHp, flashSec = 0.18f) else it
                                }
                            }
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = minOf(size.width, size.height) * 0.46f

                // Tactical grid lines
                val gridStep = 36.dp.toPx()
                var gx = 0f
                while (gx <= size.width) {
                    drawLine(RadarGrid.copy(alpha = 0.45f), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                    gx += gridStep
                }
                var gy = 0f
                while (gy <= size.height) {
                    drawLine(RadarGrid.copy(alpha = 0.45f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                    gy += gridStep
                }

                // Concentric radar range rings
                listOf(0.32f, 0.62f, 0.94f).forEach { factor ->
                    drawCircle(
                        color = RadarCyan.copy(alpha = if (factor > 0.9f) 0.35f else 0.18f),
                        radius = radius * factor,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.4f),
                    )
                }

                // Faint rotating radar sweep cone
                rotate(degrees = radarAngle, pivot = Offset(cx, cy)) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0f to Color.Transparent,
                            0.14f to RadarCyan.copy(alpha = 0.18f),
                            0.15f to Color.Transparent,
                            1f to Color.Transparent,
                        ),
                        startAngle = 0f,
                        sweepAngle = 54f,
                        useCenter = true,
                        topLeft = Offset(cx - radius * 0.94f, cy - radius * 0.94f),
                        size = Size(radius * 1.88f, radius * 1.88f),
                    )
                }

                // Glowing blue Shield Ring around Command Core
                if (shield > 0) {
                    drawCircle(
                        color = RadarCyan.copy(alpha = 0.55f),
                        radius = radius * 0.19f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }

                // Central Hexagonal Command Core
                val hexPath = Path().apply {
                    val r = radius * 0.13f
                    for (i in 0 until 6) {
                        val a = ((i * 60f) - 30f) * (PI.toFloat() / 180f)
                        val px = cx + cos(a) * r
                        val py = cy + sin(a) * r
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(hexPath, color = Color(0xFF0E2A47))
                drawPath(hexPath, color = RadarCyan, style = Stroke(width = 2.dp.toPx()))
                drawCircle(color = RadarCyan, radius = radius * 0.045f, center = Offset(cx, cy))

                // Automated Orbiting Defense Node Turrets
                for (nodeIdx in 0 until defenseNodes) {
                    val nodeAngle = ((nodeIdx * (360f / defenseNodes)) + radarAngle * 0.25f) * (PI.toFloat() / 180f)
                    val nx = cx + cos(nodeAngle) * radius * 0.22f
                    val ny = cy + sin(nodeAngle) * radius * 0.22f
                    drawCircle(color = Color(0xFF0D2136), radius = 8.dp.toPx(), center = Offset(nx, ny))
                    drawCircle(color = RadarEmerald, radius = 8.dp.toPx(), center = Offset(nx, ny), style = Stroke(width = 2.dp.toPx()))
                    drawCircle(color = RadarEmerald, radius = 3.dp.toPx(), center = Offset(nx, ny))
                }

                // Laser Beams from Defense Nodes
                lasers.forEach { l ->
                    val alpha = (l.ttl / 0.28f).coerceIn(0f, 1f)
                    drawLine(
                        color = RadarCyan.copy(alpha = alpha),
                        start = Offset(cx + l.fromX * radius, cy + l.fromY * radius),
                        end = Offset(cx + l.toX * radius, cy + l.toY * radius),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Enemies: Crimson Diamond Tactical Markers + Mini HP Bars
                enemies.forEach { e ->
                    val ex = cx + e.x * radius
                    val ey = cy + e.y * radius
                    val dSize = 11.dp.toPx()
                    val diamond = Path().apply {
                        moveTo(ex, ey - dSize)
                        lineTo(ex + dSize, ey)
                        lineTo(ex, ey + dSize)
                        lineTo(ex - dSize, ey)
                        close()
                    }
                    val markerColor = if (e.flashSec > 0f) Color.White else RadarCrimson
                    drawPath(diamond, color = markerColor.copy(alpha = 0.28f))
                    drawPath(diamond, color = markerColor, style = Stroke(width = 2.dp.toPx()))
                    drawCircle(color = markerColor, radius = 3.dp.toPx(), center = Offset(ex, ey))

                    // Mini HP bar
                    val barW = 24.dp.toPx()
                    val hpRatio = (e.hp.toFloat() / e.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                    drawRect(
                        color = Color(0xFF1E293B),
                        topLeft = Offset(ex - barW / 2f, ey - dSize - 7.dp.toPx()),
                        size = Size(barW, 3.dp.toPx()),
                    )
                    drawRect(
                        color = RadarCrimson,
                        topLeft = Offset(ex - barW / 2f, ey - dSize - 7.dp.toPx()),
                        size = Size(barW * hpRatio, 3.dp.toPx()),
                    )
                }

                // Impact Particle Bursts
                bursts.forEach { b ->
                    val progress = 1f - (b.ttl / 0.4f).coerceIn(0f, 1f)
                    val bx = cx + b.x * radius
                    val by = cy + b.y * radius
                    drawCircle(
                        color = b.color.copy(alpha = (1f - progress).coerceIn(0f, 1f)),
                        radius = (8.dp.toPx() + progress * 18.dp.toPx()),
                        center = Offset(bx, by),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }

            // Border frame overlay
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RadarBorder),
                modifier = Modifier.fillMaxSize(),
            ) {}

            // Start Wave / Wave Clear / Victory / Game Over Overlays
            if (phase != RadarPhase.ACTIVE) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RadarPanel.copy(alpha = 0.94f),
                    border = BorderStroke(
                        1.dp,
                        when (phase) {
                            RadarPhase.VICTORY -> RadarEmerald
                            RadarPhase.GAME_OVER -> RadarCrimson
                            else -> RadarCyan
                        },
                    ),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = when (phase) {
                                RadarPhase.READY -> "SECTOR DEFENSE READY"
                                RadarPhase.WAVE_CLEAR -> "WAVE $wave NEUTRALIZED"
                                RadarPhase.VICTORY -> "VICTORY — CORE SECURED"
                                RadarPhase.GAME_OVER -> "CORE BREACHED"
                                RadarPhase.ACTIVE -> ""
                            },
                            color = when (phase) {
                                RadarPhase.VICTORY -> RadarEmerald
                                RadarPhase.GAME_OVER -> RadarCrimson
                                else -> RadarCyan
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = when (phase) {
                                RadarPhase.READY -> "Tap incoming crimson markers to fire.\nAutomated Defense Nodes assist every 1.5s."
                                RadarPhase.WAVE_CLEAR -> "+35 Gold bonus awarded. Upgrade systems before next wave."
                                RadarPhase.VICTORY -> "Final Score: $score  |  Gold Earned: $gold"
                                RadarPhase.GAME_OVER -> "Final Score: $score  |  Reached Wave $wave"
                                RadarPhase.ACTIVE -> ""
                            },
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (phase == RadarPhase.VICTORY || phase == RadarPhase.GAME_OVER) {
                                OutlinedButton(
                                    onClick = onExit,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, RadarBorder),
                                ) {
                                    Text("EXIT", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                                }
                                Button(
                                    onClick = { resetGame(); startWave(1) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = RadarBg),
                                    modifier = Modifier.testTag("radar_play_again_button"),
                                ) {
                                    Text("PLAY AGAIN", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            } else {
                                Button(
                                    onClick = { startWave(if (phase == RadarPhase.READY) 1 else wave + 1) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = RadarBg),
                                    modifier = Modifier.testTag("radar_start_wave_button"),
                                ) {
                                    Text(
                                        text = if (phase == RadarPhase.READY) "START WAVE 1" else "START WAVE ${wave + 1}",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Tactical Upgrade Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TacticalUpgradeBtn(
                label = "FORTIFY SHIELD",
                cost = "50G",
                enabled = gold >= 50,
                accent = RadarCyan,
                onClick = {
                    gold -= 50
                    maxShield += 20
                    shield = maxShield
                },
                modifier = Modifier.weight(1f),
            )
            TacticalUpgradeBtn(
                label = "UPGRADE BASE",
                cost = "100G",
                enabled = gold >= 100,
                accent = RadarEmerald,
                onClick = {
                    gold -= 100
                    baseLevel += 1
                    maxBaseHp += 25
                    baseHp = (baseHp + 35).coerceAtMost(maxBaseHp)
                },
                modifier = Modifier.weight(1f),
            )
            TacticalUpgradeBtn(
                label = if (defenseNodes >= 4) "NODES MAX (4)" else "ADD NODE ($defenseNodes/4)",
                cost = if (defenseNodes >= 4) "MAX" else "75G",
                enabled = gold >= 75 && defenseNodes < 4,
                accent = RadarAmber,
                onClick = {
                    gold -= 75
                    defenseNodes += 1
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TacticalUpgradeBtn(
    label: String,
    cost: String,
    enabled: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) RadarPanel else Color(0xFF0A101D),
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.65f) else RadarBorder.copy(alpha = 0.45f)),
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                color = if (enabled) Color.White else Color(0xFF475569),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = cost,
                color = if (enabled) accent else Color(0xFF475569),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
            )
        }
    }
}
