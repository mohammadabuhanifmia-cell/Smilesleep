package com.example.ui.screens.dreamguard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Hexagon
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ArenaAvatar
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.delay

private data class MatchMonster(
    val name: String,
    val level: Int,
    val maxHp: Int,
    val strikeDamage: Int,
    val rewardCoins: Int,
    val decorationUrl: String,
)

private val MATCH_MONSTERS = listOf(
    MatchMonster(
        name = "Shadow Blinker",
        level = 1,
        maxHp = 80,
        strikeDamage = 14,
        rewardCoins = 45,
        decorationUrl = "https://elwey.fr/assets/collectibles/avatar_decorations/a_387e5d2f596a3e7f47260893728dc172.png",
    ),
    MatchMonster(
        name = "Static Imp",
        level = 2,
        maxHp = 100,
        strikeDamage = 16,
        rewardCoins = 60,
        decorationUrl = "https://elwey.fr/assets/collectibles/avatar_decorations/a_537eb6f8ed8d9ca4eb2fbe602aced10f.png",
    ),
    MatchMonster(
        name = "Nightmare Caller",
        level = 3,
        maxHp = 120,
        strikeDamage = 18,
        rewardCoins = 75,
        decorationUrl = "https://elwey.fr/assets/collectibles/avatar_decorations/a_7ece3175e455ad5a40406557a8c88d6d.png",
    ),
    MatchMonster(
        name = "Worry Phantom",
        level = 4,
        maxHp = 140,
        strikeDamage = 20,
        rewardCoins = 95,
        decorationUrl = "https://elwey.fr/assets/collectibles/avatar_decorations/a_1970eaeb65b05a09248e69105945cb19.png",
    ),
    MatchMonster(
        name = "Eclipse Stalker",
        level = 5,
        maxHp = 160,
        strikeDamage = 24,
        rewardCoins = 120,
        decorationUrl = "https://elwey.fr/assets/collectibles/avatar_decorations/a_4902a8c9c56b973c2bfaea1d9bec94f4.png",
    ),
)

private data class ShapeCard(
    val id: Int,
    val shapeId: Int,
    val icon: ImageVector,
    val tint: Color,
    val isFlipped: Boolean = false,
    val isMatched: Boolean = false,
)

private enum class MatchPhase { SPINNING_INTRO, SPINNING, PLAYING, VICTORY, DEFEAT }

private fun buildShuffledDeck(): List<ShapeCard> {
    val shapes = listOf(
        Icons.Rounded.Star to Color(0xFFF59E0B),
        Icons.Rounded.Bedtime to Color(0xFF6366F1),
        Icons.Rounded.Bolt to Color(0xFF0EA5E9),
        Icons.Rounded.Shield to Color(0xFF10B981),
        Icons.Rounded.Diamond to Color(0xFFEC4899),
        Icons.Rounded.Hexagon to Color(0xFF8B5CF6),
        Icons.Rounded.AcUnit to Color(0xFF06B6D4),
        Icons.Rounded.WaterDrop to Color(0xFF3B82F6),
    )
    val paired = shapes.flatMapIndexed { shapeId, (icon, tint) ->
        listOf(
            ShapeCard(id = shapeId * 2, shapeId = shapeId, icon = icon, tint = tint),
            ShapeCard(id = shapeId * 2 + 1, shapeId = shapeId, icon = icon, tint = tint),
        )
    }
    return paired.shuffled()
}

@Composable
fun MonsterMatchMode(
    onCompleteSession: (minutesSlept: Int, coinsEarned: Int, victory: Boolean) -> Unit,
    onExit: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var phase by remember { mutableStateOf(MatchPhase.SPINNING_INTRO) }
    var wheelIndex by remember { mutableIntStateOf(0) }
    var monster by remember { mutableStateOf(MATCH_MONSTERS.first()) }
    var monsterHp by remember { mutableIntStateOf(MATCH_MONSTERS.first().maxHp) }
    var playerHp by remember { mutableIntStateOf(100) }
    var coinsEarned by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var cards by remember { mutableStateOf(buildShuffledDeck()) }
    var firstPickIdx by remember { mutableStateOf<Int?>(null) }
    var secondPickIdx by remember { mutableStateOf<Int?>(null) }
    var statusBanner by remember { mutableStateOf("Match identical pairs to strike!") }
    var rewardsSaved by remember { mutableStateOf(false) }

    // Animated Spin-to-Match Reel
    LaunchedEffect(phase) {
        if (phase != MatchPhase.SPINNING) return@LaunchedEffect
        val totalTicks = 18 + (0..7).random()
        repeat(totalTicks) { tick ->
            wheelIndex = (wheelIndex + 1) % MATCH_MONSTERS.size
            delay(55L + tick * 12L)
        }
        val chosen = MATCH_MONSTERS[wheelIndex]
        monster = chosen
        monsterHp = chosen.maxHp
        playerHp = 100
        coinsEarned = 0
        elapsedSeconds = 0
        cards = buildShuffledDeck()
        firstPickIdx = null
        secondPickIdx = null
        rewardsSaved = false
        statusBanner = "Facing ${chosen.name} (Lv.${chosen.level})!"
        phase = MatchPhase.PLAYING
    }

    // Track sleeping time while playing
    LaunchedEffect(phase) {
        if (phase != MatchPhase.PLAYING) return@LaunchedEffect
        while (phase == MatchPhase.PLAYING) {
            delay(1_000L)
            elapsedSeconds += 1
        }
    }

    // Resolve picked pair
    LaunchedEffect(firstPickIdx, secondPickIdx) {
        val i1 = firstPickIdx ?: return@LaunchedEffect
        val i2 = secondPickIdx ?: return@LaunchedEffect
        val c1 = cards[i1]
        val c2 = cards[i2]
        delay(550L)
        if (c1.shapeId == c2.shapeId) {
            cards = cards.mapIndexed { idx, c ->
                if (idx == i1 || idx == i2) c.copy(isMatched = true, isFlipped = true) else c
            }
            val dmg = (monster.maxHp / 8).coerceAtLeast(15)
            monsterHp = (monsterHp - dmg).coerceAtLeast(0)
            coinsEarned += 10
            statusBanner = "Match! -$dmg HP to ${monster.name}"
            if (cards.all { it.isMatched } || monsterHp <= 0) {
                coinsEarned += monster.rewardCoins
                phase = MatchPhase.VICTORY
            }
        } else {
            cards = cards.mapIndexed { idx, c ->
                if (idx == i1 || idx == i2) c.copy(isFlipped = false) else c
            }
            playerHp = (playerHp - monster.strikeDamage).coerceAtLeast(0)
            statusBanner = "${monster.name} struck back! -${monster.strikeDamage} HP"
            if (playerHp <= 0) {
                phase = MatchPhase.DEFEAT
            }
        }
        firstPickIdx = null
        secondPickIdx = null
    }

    LaunchedEffect(phase, rewardsSaved) {
        if (!rewardsSaved && (phase == MatchPhase.VICTORY || phase == MatchPhase.DEFEAT)) {
            rewardsSaved = true
            val mins = ((elapsedSeconds / 60) + if (phase == MatchPhase.VICTORY) 3 else 0).coerceAtLeast(0)
            onCompleteSession(mins, coinsEarned, phase == MatchPhase.VICTORY)
        }
    }

    BackHandler {
        if (!rewardsSaved && coinsEarned > 0) {
            onCompleteSession((elapsedSeconds / 60).coerceAtLeast(0), coinsEarned, false)
        }
        onExit()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (!rewardsSaved && coinsEarned > 0) {
                        onCompleteSession((elapsedSeconds / 60).coerceAtLeast(0), coinsEarned, false)
                    }
                    onExit()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Games")
                }
                Text(
                    text = "Challenge Monsters",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            Surface(shape = RoundedCornerShape(50), color = smile.amberSoft) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = smile.amberIcon, modifier = Modifier.size(15.dp))
                    Text("+$coinsEarned", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = smile.amberIcon)
                }
            }
        }

        when (phase) {
            MatchPhase.SPINNING_INTRO, MatchPhase.SPINNING -> {
                val preview = MATCH_MONSTERS[wheelIndex]
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.5.dp, primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = if (phase == MatchPhase.SPINNING) "Matching Opponent…" else "Spin to Match a Monster",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            ArenaAvatar(
                                displayName = preview.name,
                                avatarBase64 = null,
                                isPro = true,
                                ringStyleId = "aurora",
                                animStyleId = "pulse",
                                decorationUrl = preview.decorationUrl,
                                size = 104.dp,
                            )
                            Text(
                                text = "${preview.name} • Lv.${preview.level}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Reward: +${preview.rewardCoins} Coins  •  HP: ${preview.maxHp}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = { phase = MatchPhase.SPINNING },
                                enabled = phase != MatchPhase.SPINNING,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("monster_match_spin_button"),
                            ) {
                                Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (phase == MatchPhase.SPINNING) "Spinning…" else "Spin & Challenge",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            MatchPhase.VICTORY, MatchPhase.DEFEAT -> {
                val isWin = phase == MatchPhase.VICTORY
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.5.dp, if (isWin) Color(0xFF16A34A) else Color(0xFFDC2626)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ArenaAvatar(
                                displayName = monster.name,
                                avatarBase64 = null,
                                isPro = true,
                                decorationUrl = monster.decorationUrl,
                                size = 84.dp,
                            )
                            Text(
                                text = if (isWin) "${monster.name} Defeated!" else "Outmatched by ${monster.name}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (isWin) {
                                    "Earned +$coinsEarned Dream Coins & protected your sleep!"
                                } else {
                                    "Try matching pairs carefully to shield your sleep time."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = onExit,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text("Back")
                                }
                                Button(
                                    onClick = { phase = MatchPhase.SPINNING },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1.3f).height(48.dp),
                                ) {
                                    Text("Spin Again", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            MatchPhase.PLAYING -> {
                // Monster Opponent Banner
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ArenaAvatar(
                            displayName = monster.name,
                            avatarBase64 = null,
                            isPro = true,
                            decorationUrl = monster.decorationUrl,
                            size = 54.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${monster.name} • Lv.${monster.level}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Text("$monsterHp/${monster.maxHp}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFDC2626))
                            }
                            LinearProgressIndicator(
                                progress = { (monsterHp.toFloat() / monster.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = Color(0xFFDC2626),
                                trackColor = smile.mutedPill,
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(13.dp))
                                    Text("Your Sleep: $playerHp%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF16A34A))
                                }
                                Text(statusBanner, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }

                // 4x4 Shuffled Shape Card Grid
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (row in 0 until 4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (col in 0 until 4) {
                                val index = row * 4 + col
                                val card = cards[index]
                                val alpha by animateFloatAsState(
                                    targetValue = if (card.isMatched) 0.45f else 1f,
                                    animationSpec = tween(250),
                                    label = "card_alpha_$index",
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (card.isFlipped || card.isMatched) {
                                        card.tint.copy(alpha = 0.16f * alpha)
                                    } else {
                                        smile.blueSoft
                                    },
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (card.isFlipped || card.isMatched) card.tint.copy(alpha = alpha) else primary.copy(alpha = 0.25f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(
                                            enabled = !card.isMatched && !card.isFlipped && secondPickIdx == null,
                                        ) {
                                            cards = cards.mapIndexed { idx, c ->
                                                if (idx == index) c.copy(isFlipped = true) else c
                                            }
                                            if (firstPickIdx == null) firstPickIdx = index else secondPickIdx = index
                                        }
                                        .testTag("match_card_$index"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (card.isFlipped || card.isMatched) {
                                            Icon(
                                                imageVector = card.icon,
                                                contentDescription = "Shape ${card.shapeId}",
                                                tint = card.tint.copy(alpha = alpha),
                                                modifier = Modifier.size(34.dp),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = "Hidden card",
                                                tint = primary.copy(alpha = 0.45f),
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
