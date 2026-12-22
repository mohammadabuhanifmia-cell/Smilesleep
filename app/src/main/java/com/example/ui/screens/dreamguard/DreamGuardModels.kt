package com.example.ui.screens.dreamguard

import androidx.compose.ui.graphics.Color
import com.example.data.DreamGuardStats
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** 12 real seconds = 1 calm dream minute (5 dream minutes = 60s Golden Dawn chapter cycle). */
const val REAL_SECONDS_PER_DREAM_MINUTE = 12f
const val DAWN_TARGET_MINUTES = 5

enum class DreamChapter(
    val minuteIndex: Int,
    val title: String,
    val subtitle: String,
    val skyTop: Color,
    val skyBottom: Color,
    val spawnIntervalSec: Float,
    val hpScale: Float,
) {
    DUSK(0, "Dusk", "Soft shadows drift in", Color(0xFF172554), Color(0xFF312E81), 1.85f, 1.0f),
    MIDNIGHT(1, "Midnight", "Worry clouds gather", Color(0xFF0F172A), Color(0xFF1E1B4B), 1.55f, 1.25f),
    DEEP_REM(2, "Deep REM", "Static bugs swarm", Color(0xFF090E21), Color(0xFF2E1065), 1.32f, 1.55f),
    WITCHING(3, "Witching Hour", "Hold the sanctuary!", Color(0xFF1E102E), Color(0xFF4C1D95), 1.15f, 1.9f),
    DAWN(4, "Golden Dawn", "Survive for Dawn Chest", Color(0xFF312E81), Color(0xFF9A3412), 1.0f, 2.25f);

    companion object {
        fun forMinute(min: Int): DreamChapter = when {
            min >= 4 -> DAWN
            min >= 3 -> WITCHING
            min >= 2 -> DEEP_REM
            min >= 1 -> MIDNIGHT
            else -> DUSK
        }
    }
}

enum class MonsterKind(
    val label: String,
    val baseHp: Float,
    val speed: Float, // normalized canvas radius units per second
    val damage: Float,
    val coinReward: Int,
    val radiusFrac: Float,
    val bodyColor: Color,
    val glowColor: Color,
) {
    SHADOW_SPRITE("Shadow Sprite", 18f, 0.145f, 9f, 5, 0.044f, Color(0xFF6366F1), Color(0xFF818CF8)),
    WORRY_CLOUD("Worry Cloud", 34f, 0.105f, 14f, 9, 0.056f, Color(0xFF64748B), Color(0xFF94A3B8)),
    STATIC_BUG("Static Bug", 22f, 0.195f, 11f, 8, 0.038f, Color(0xFFEC4899), Color(0xFFF472B6)),
    DOOM_SCROLLER("Doom Scroller", 52f, 0.095f, 18f, 14, 0.060f, Color(0xFFF97316), Color(0xFFFB923C)),
    NIGHTMARE_GOLEM("Nightmare Golem", 110f, 0.068f, 28f, 28, 0.078f, Color(0xFFEF4444), Color(0xFFFCA5A5)),
}

data class DreamMonster(
    val id: Long,
    val kind: MonsterKind,
    val angle: Float,
    val dist: Float, // 1.0 = edge of arena, 0.14 = core
    val hp: Float,
    val maxHp: Float,
    val wobblePhase: Float,
    val hitFlash: Float = 0f,
    val slowTimer: Float = 0f,
)

data class DreamOrb(
    val id: Long,
    val xFrac: Float, // 0..1 across arena width
    val yFrac: Float, // 0..1 across arena height
    val vx: Float,
    val vy: Float,
    val coinValue: Int,
    val life: Float = 7.5f,
    val phase: Float = 0f,
)

data class LanternBeam(
    val targetX: Float,
    val targetY: Float,
    val life: Float = 0.22f,
    val color: Color = Color(0xFFFDE047),
)

data class FloatingPopup(
    val id: Long,
    val text: String,
    val xFrac: Float,
    val yFrac: Float,
    val color: Color,
    val life: Float = 0.85f,
)

data class DreamTapRipple(
    val xFrac: Float,
    val yFrac: Float,
    val progress: Float = 0f,
    val color: Color = Color(0xFF93C5FD),
)

data class StarDot(
    val xFrac: Float,
    val yFrac: Float,
    val sizeFrac: Float,
    val twinkleOffset: Float,
)

enum class DreamGamePhase { READY, PLAYING, PAUSED, VICTORY, DEFEAT }

data class DreamGuardRoundState(
    val phase: DreamGamePhase = DreamGamePhase.READY,
    val elapsedRealSec: Float = 0f,
    val maxHp: Float = 100f,
    val hp: Float = 100f,
    val shield: Float = 0f,
    val maxShield: Float = 0f,
    val runCoins: Int = 0,
    val monstersCleared: Int = 0,
    val orbsCollected: Int = 0,
    val combo: Int = 0,
    val comboTimer: Float = 0f,
    val freezeRemainingSec: Float = 0f,
    val burstFlash: Float = 0f,
    val chimeRingProgress: Float = -1f, // -1 = inactive, 0..1 expanding
    val lanternAngle: Float = 0f,
    val monsters: List<DreamMonster> = emptyList(),
    val orbs: List<DreamOrb> = emptyList(),
    val beams: List<LanternBeam> = emptyList(),
    val popups: List<FloatingPopup> = emptyList(),
    val ripples: List<DreamTapRipple> = emptyList(),
    val spawnTimer: Float = 0.9f,
    val orbTimer: Float = 4.5f,
    val lanternTimer: Float = 0.9f,
    val chimeTimer: Float = 4.5f,
    val nextEntityId: Long = 1L,
    val rewardsCommitted: Boolean = false,
) {
    val dreamMinutes: Int get() = (elapsedRealSec / REAL_SECONDS_PER_DREAM_MINUTE).toInt()
    val minuteProgress: Float get() = ((elapsedRealSec % REAL_SECONDS_PER_DREAM_MINUTE) / REAL_SECONDS_PER_DREAM_MINUTE).coerceIn(0f, 1f)
    val chapter: DreamChapter get() = DreamChapter.forMinute(dreamMinutes)
}

fun upgradeCostFor(base: Int, currentLevel: Int): Int =
    (base * (1.45f.powInt(currentLevel.coerceAtLeast(0)))).toInt().coerceAtLeast(base)

private fun Float.powInt(exp: Int): Float {
    var acc = 1f
    repeat(exp) { acc *= this }
    return acc
}

fun createInitialRound(stats: DreamGuardStats, startPlaying: Boolean = true): DreamGuardRoundState {
    val maxHp = 100f + (stats.guardianLevel - 1) * 14f + stats.warmBlanketLv * 12f
    val maxShield = stats.rainShieldLv * 18f
    return DreamGuardRoundState(
        phase = if (startPlaying) DreamGamePhase.PLAYING else DreamGamePhase.READY,
        maxHp = maxHp,
        hp = maxHp,
        shield = maxShield,
        maxShield = maxShield,
    )
}

fun generateStars(count: Int = 34): List<StarDot> {
    val r = Random(42)
    return List(count) {
        StarDot(
            xFrac = r.nextFloat(),
            yFrac = r.nextFloat() * 0.92f,
            sizeFrac = 0.004f + r.nextFloat() * 0.007f,
            twinkleOffset = r.nextFloat() * (2f * PI.toFloat()),
        )
    }
}

fun pickMonsterKind(minute: Int, random: Random): MonsterKind {
    val roll = random.nextFloat()
    return when {
        minute <= 0 -> if (roll < 0.72f) MonsterKind.SHADOW_SPRITE else MonsterKind.WORRY_CLOUD
        minute == 1 -> when {
            roll < 0.44f -> MonsterKind.SHADOW_SPRITE
            roll < 0.76f -> MonsterKind.WORRY_CLOUD
            else -> MonsterKind.STATIC_BUG
        }
        minute == 2 -> when {
            roll < 0.28f -> MonsterKind.SHADOW_SPRITE
            roll < 0.56f -> MonsterKind.WORRY_CLOUD
            roll < 0.84f -> MonsterKind.STATIC_BUG
            else -> MonsterKind.DOOM_SCROLLER
        }
        minute == 3 -> when {
            roll < 0.22f -> MonsterKind.SHADOW_SPRITE
            roll < 0.45f -> MonsterKind.WORRY_CLOUD
            roll < 0.68f -> MonsterKind.STATIC_BUG
            roll < 0.90f -> MonsterKind.DOOM_SCROLLER
            else -> MonsterKind.NIGHTMARE_GOLEM
        }
        else -> when {
            roll < 0.16f -> MonsterKind.SHADOW_SPRITE
            roll < 0.34f -> MonsterKind.WORRY_CLOUD
            roll < 0.56f -> MonsterKind.STATIC_BUG
            roll < 0.80f -> MonsterKind.DOOM_SCROLLER
            else -> MonsterKind.NIGHTMARE_GOLEM
        }
    }
}

fun monsterScreenPos(m: DreamMonster, centerX: Float, centerY: Float, radius: Float): Pair<Float, Float> {
    val x = centerX + cos(m.angle) * m.dist * radius
    val y = centerY + sin(m.angle) * m.dist * radius
    return x to y
}
