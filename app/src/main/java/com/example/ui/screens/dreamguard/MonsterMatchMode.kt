package com.example.ui.screens.dreamguard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.delay

private data class MatchMonster(
    val name: String,
    val level: Int,
    val rewardCoins: Int,
    val portraitRes: Int,
    val decorationUrl: String,
    val aiMemoryChance: Float,
)

private val MATCH_MONSTERS = listOf(
    MatchMonster(
        name = "Shadow Blinker",
        level = 1,
        rewardCoins = 50,
        portraitRes = R.drawable.img_monster_shadow,
        decorationUrl = "https://elwey.fr/assets/collectibles/avatar_decorations/a_387e5d2f596a3e7f47260893728dc172.png",
        aiMemoryChance = 0.35f,
    ),
    MatchMonster(
        name = "Static Imp",
        level = 2,
        rewardCoins = 65,
        portraitRes = R.drawable.img_monster_static,
        decorationUrl = "https://elwey.fr/assets/collectibles/avatar_decorations/a_537eb6f8ed8d9ca4eb2fbe602aced10f.png",
        aiMemoryChance = 0.48f,
    ),
    MatchMonster(
        name = "Nightmare Caller",
        level = 3,
        rewardCoins = 85,
        portraitRes = R.drawable.img_monster_nightmare,
        decorationUrl = "https://elwey.fr/assets/collectibles/avatar_decorations/a_7ece3175e455ad5a40406557a8c88d6d.png",
        aiMemoryChance = 0.62f,
    ),
    MatchMonster(
        name = "Worry Phantom",
        level = 4,
        rewardCoins = 105,
        portraitRes = R.drawable.img_monster_worry,
        decorationUrl = "https://elwey.fr/assets/collectibles/avatar_decorations/a_1970eaeb65b05a09248e69105945cb19.png",
        aiMemoryChance = 0.74f,
    ),
    MatchMonster(
        name = "Eclipse Stalker",
        level = 5,
        rewardCoins = 130,
        portraitRes = R.drawable.img_monster_eclipse,
        decorationUrl = "https://elwey.fr/assets/collectibles/avatar_decorations/a_4902a8c9c56b973c2bfaea1d9bec94f4.png",
        aiMemoryChance = 0.85f,
    ),
)

private data class DuelCard(
    val id: Int,
    val shapeId: Int,
    val isFlipped: Boolean = false,
    val isMatched: Boolean = false,
    val matchedByPlayer: Boolean? = null,
)

private enum class MatchPhase { SPINNING_INTRO, SPINNING, PLAYING, VICTORY, DRAW, DEFEAT }
private enum class DuelTurn { PLAYER, MONSTER }

private fun buildShuffledDeck(): List<DuelCard> {
    val shapes = (0 until 8).flatMap { shapeId ->
        listOf(shapeId, shapeId)
    }.shuffled()
    return shapes.mapIndexed { idx, shape -> DuelCard(id = idx, shapeId = shape) }
}

@Composable
private fun DecoratedMonsterPortrait(
    portraitRes: Int,
    decorationUrl: String,
    sizeDp: Int,
    highlighted: Boolean = false,
) {
    val scale by animateFloatAsState(
        targetValue = if (highlighted) 1.07f else 1f,
        animationSpec = tween(220),
        label = "monster_scale",
    )
    Box(
        modifier = Modifier
            .size((sizeDp + 18).dp)
            .offset(y = 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (highlighted) {
            Box(
                modifier = Modifier
                    .size((sizeDp + 12).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFFEF4444).copy(alpha = 0.45f), Color.Transparent),
                        ),
                    ),
            )
        }
        Image(
            painter = painterResource(id = portraitRes),
            contentDescription = "Monster portrait",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size((sizeDp * scale).dp)
                .clip(CircleShape),
        )
        AsyncImage(
            model = decorationUrl,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(((sizeDp + 16) * scale).dp),
        )
    }
}

@Composable
fun MonsterMatchMode(
    onCompleteSession: (minutesSlept: Int, coinsEarned: Int, victory: Boolean) -> Unit,
    onExit: () -> Unit,
    peekCharges: Int = 1,
    shieldCharges: Int = 1,
    coinBoostCharges: Int = 0,
    onConsumePowerUp: (String) -> Boolean = { true },
    onOpenShop: () -> Unit = {},
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val haptics = LocalHapticFeedback.current

    var phase by remember { mutableStateOf(MatchPhase.SPINNING_INTRO) }
    var wheelIndex by remember { mutableIntStateOf(0) }
    var monster by remember { mutableStateOf(MATCH_MONSTERS.first()) }
    var turn by remember { mutableStateOf(DuelTurn.PLAYER) }
    var playerScore by remember { mutableIntStateOf(0) }
    var monsterScore by remember { mutableIntStateOf(0) }
    var comboStreak by remember { mutableIntStateOf(0) }
    var coinsEarned by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var cards by remember { mutableStateOf(buildShuffledDeck()) }
    var firstPickIdx by remember { mutableStateOf<Int?>(null) }
    var secondPickIdx by remember { mutableStateOf<Int?>(null) }
    var statusBanner by remember { mutableStateOf("Your Turn • Flip two matching emblems") }
    var rewardsSaved by remember { mutableStateOf(false) }
    var shieldArmed by remember { mutableStateOf(false) }
    var coinBoostActive by remember { mutableStateOf(false) }
    var peekIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    val aiMemory = remember { mutableStateMapOf<Int, Int>() } // cardIndex -> shapeId

    LaunchedEffect(peekIndices) {
        if (peekIndices.isNotEmpty()) {
            delay(2_200L)
            peekIndices = emptySet()
        }
    }

    fun resetRound(chosen: MatchMonster) {
        monster = chosen
        turn = DuelTurn.PLAYER
        playerScore = 0
        monsterScore = 0
        comboStreak = 0
        coinsEarned = 0
        elapsedSeconds = 0
        cards = buildShuffledDeck()
        firstPickIdx = null
        secondPickIdx = null
        shieldArmed = false
        coinBoostActive = false
        peekIndices = emptySet()
        aiMemory.clear()
        rewardsSaved = false
        statusBanner = "Your Turn • Strike first!"
        phase = MatchPhase.PLAYING
    }

    // Animated Spin-to-Match roulette
    LaunchedEffect(phase) {
        if (phase != MatchPhase.SPINNING) return@LaunchedEffect
        val totalTicks = 18 + (0..7).random()
        repeat(totalTicks) { tick ->
            wheelIndex = (wheelIndex + 1) % MATCH_MONSTERS.size
            delay(50L + tick * 13L)
        }
        resetRound(MATCH_MONSTERS[wheelIndex])
    }

    // Track play duration in real time
    LaunchedEffect(phase) {
        if (phase != MatchPhase.PLAYING) return@LaunchedEffect
        while (phase == MatchPhase.PLAYING) {
            delay(1_000L)
            elapsedSeconds += 1
        }
    }

    // Check game finish
    fun finishIfBoardCleared() {
        if (cards.all { it.isMatched }) {
            phase = when {
                playerScore > monsterScore -> {
                    val reward = if (coinBoostActive) (monster.rewardCoins * 3) / 2 else monster.rewardCoins
                    coinsEarned += reward
                    MatchPhase.VICTORY
                }
                playerScore == monsterScore -> {
                    val reward = if (coinBoostActive) (monster.rewardCoins * 3) / 4 else monster.rewardCoins / 2
                    coinsEarned += reward
                    MatchPhase.DRAW
                }
                else -> MatchPhase.DEFEAT
            }
        }
    }

    // Resolve pair flipped by PLAYER
    LaunchedEffect(firstPickIdx, secondPickIdx, turn) {
        if (turn != DuelTurn.PLAYER) return@LaunchedEffect
        val i1 = firstPickIdx ?: return@LaunchedEffect
        val i2 = secondPickIdx ?: return@LaunchedEffect
        val c1 = cards[i1]
        val c2 = cards[i2]
        aiMemory[i1] = c1.shapeId
        aiMemory[i2] = c2.shapeId
        delay(620L)
        if (c1.shapeId == c2.shapeId) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            comboStreak += 1
            val rawBonus = 12 + (comboStreak - 1) * 6
            val bonus = if (coinBoostActive) (rawBonus * 3) / 2 else rawBonus
            coinsEarned += bonus
            playerScore += 1
            cards = cards.mapIndexed { idx, c ->
                if (idx == i1 || idx == i2) c.copy(isMatched = true, isFlipped = true, matchedByPlayer = true) else c
            }
            statusBanner = if (comboStreak >= 2) "Combo x$comboStreak! +$bonus Coins • Go again!" else "Match! +$bonus Coins • Your turn again!"
            firstPickIdx = null
            secondPickIdx = null
            finishIfBoardCleared()
        } else {
            comboStreak = 0
            cards = cards.mapIndexed { idx, c ->
                if (idx == i1 || idx == i2) c.copy(isFlipped = false) else c
            }
            firstPickIdx = null
            secondPickIdx = null
            statusBanner = "${monster.name}'s turn…"
            turn = DuelTurn.MONSTER
        }
    }

    // Smart Monster Robot Turn (keeps playing while it scores matches!)
    LaunchedEffect(turn, phase) {
        if (phase != MatchPhase.PLAYING || turn != DuelTurn.MONSTER) return@LaunchedEffect
        while (phase == MatchPhase.PLAYING && turn == DuelTurn.MONSTER) {
            delay(720L)
            val unmatched = cards.indices.filter { !cards[it].isMatched }
            if (unmatched.size < 2) {
                finishIfBoardCleared()
                break
            }

            // Try to find a known matching pair from robot memory based on difficulty
            var pick1 = -1
            var pick2 = -1
            val rememberThisTurn = Math.random() < monster.aiMemoryChance
            if (rememberThisTurn) {
                val grouped = unmatched.mapNotNull { idx ->
                    aiMemory[idx]?.let { shape -> idx to shape }
                }.groupBy({ it.second }, { it.first })
                val knownPair = grouped.values.firstOrNull { it.size >= 2 }
                if (knownPair != null) {
                    pick1 = knownPair[0]
                    pick2 = knownPair[1]
                }
            }
            if (pick1 < 0) {
                val shuffled = unmatched.shuffled()
                pick1 = shuffled[0]
                // Check if robot remembers the twin of pick1
                val knownShape = if (rememberThisTurn) aiMemory[pick1] else null
                pick2 = if (knownShape != null) {
                    unmatched.firstOrNull { it != pick1 && aiMemory[it] == knownShape } ?: shuffled[1]
                } else {
                    shuffled[1]
                }
            }

            // Flip first card
            cards = cards.mapIndexed { idx, c -> if (idx == pick1) c.copy(isFlipped = true) else c }
            aiMemory[pick1] = cards[pick1].shapeId
            delay(540L)
            // Flip second card
            cards = cards.mapIndexed { idx, c -> if (idx == pick2) c.copy(isFlipped = true) else c }
            aiMemory[pick2] = cards[pick2].shapeId
            delay(680L)

            if (cards[pick1].shapeId == cards[pick2].shapeId) {
                monsterScore += 1
                cards = cards.mapIndexed { idx, c ->
                    if (idx == pick1 || idx == pick2) c.copy(isMatched = true, isFlipped = true, matchedByPlayer = false) else c
                }
                statusBanner = "${monster.name} matched a pair! Goes again…"
                finishIfBoardCleared()
                if (phase != MatchPhase.PLAYING) break
            } else {
                cards = cards.mapIndexed { idx, c ->
                    if (idx == pick1 || idx == pick2) c.copy(isFlipped = false) else c
                }
                statusBanner = "Your Turn • Find a pair!"
                turn = DuelTurn.PLAYER
            }
        }
    }

    // Save result (including sleep penalty on loss!)
    LaunchedEffect(phase, rewardsSaved) {
        if (!rewardsSaved && (phase == MatchPhase.VICTORY || phase == MatchPhase.DRAW || phase == MatchPhase.DEFEAT)) {
            rewardsSaved = true
            val mins = when (phase) {
                MatchPhase.VICTORY -> ((elapsedSeconds / 60) + 4).coerceAtLeast(3)
                MatchPhase.DRAW -> ((elapsedSeconds / 60) + 1).coerceAtLeast(1)
                else -> if (shieldArmed) 0 else -2 // Shield protects sleep minutes on defeat
            }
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
                    Image(
                        painter = painterResource(id = R.drawable.ic_dream_coin),
                        contentDescription = "Dream Coins",
                        modifier = Modifier.size(16.dp),
                    )
                    Text("+$coinsEarned", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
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
                                text = if (phase == MatchPhase.SPINNING) "Summoning Opponent…" else "Turn-Based Memory Duel",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            DecoratedMonsterPortrait(
                                portraitRes = preview.portraitRes,
                                decorationUrl = preview.decorationUrl,
                                sizeDp = 112,
                                highlighted = phase == MatchPhase.SPINNING,
                            )
                            Text(
                                text = "${preview.name} • Lv.${preview.level}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                            Text(
                                text = "Win Reward: +${preview.rewardCoins} Coins & +4m Sleep  •  Defeat: -2m Sleep",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = { phase = MatchPhase.SPINNING },
                                enabled = phase != MatchPhase.SPINNING,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = primary),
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

            MatchPhase.VICTORY, MatchPhase.DRAW, MatchPhase.DEFEAT -> {
                val accent = when (phase) {
                    MatchPhase.VICTORY -> Color(0xFF16A34A)
                    MatchPhase.DRAW -> Color(0xFFD97706)
                    else -> Color(0xFFDC2626)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.5.dp, accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DecoratedMonsterPortrait(
                                portraitRes = monster.portraitRes,
                                decorationUrl = monster.decorationUrl,
                                sizeDp = 88,
                            )
                            Text(
                                text = when (phase) {
                                    MatchPhase.VICTORY -> "Victory vs ${monster.name}!"
                                    MatchPhase.DRAW -> "Deadlock Draw!"
                                    else -> "${monster.name} Won!"
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Final Score: You $playerScore  –  $monsterScore ${monster.name}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                            Text(
                                text = when (phase) {
                                    MatchPhase.VICTORY -> "Earned +$coinsEarned Coins & protected +4m Pure Sleep!"
                                    MatchPhase.DRAW -> "Earned +$coinsEarned Coins & +1m Pure Sleep."
                                    else -> if (shieldArmed) {
                                        "Sleep Shield Charm blocked the -2m sleep penalty!"
                                    } else {
                                        "The monster stole 2 minutes of Pure Sleep. Spin to rematch!"
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = onExit,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) { Text("Back") }
                                Button(
                                    onClick = { phase = MatchPhase.SPINNING },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1.3f).height(48.dp),
                                ) { Text("Spin Again", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            MatchPhase.PLAYING -> {
                // Scoreboard Duel Header (You vs Monster Portrait)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(
                        1.5.dp,
                        if (turn == DuelTurn.PLAYER) Color(0xFF16A34A).copy(alpha = 0.7f) else Color(0xFFDC2626).copy(alpha = 0.7f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(horizontalAlignment = Alignment.Start, modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (turn == DuelTurn.PLAYER) Color(0xFF16A34A).copy(alpha = 0.16f) else smile.mutedPill,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(12.dp))
                                    Text("YOU", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF16A34A))
                                }
                            }
                            Text(
                                text = "$playerScore",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF16A34A),
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1.4f)) {
                            Text(
                                text = if (turn == DuelTurn.PLAYER) "YOUR TURN" else "ENEMY TURN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = if (turn == DuelTurn.PLAYER) Color(0xFF16A34A) else Color(0xFFDC2626),
                            )
                            Text(
                                text = statusBanner,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "$monsterScore",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFFDC2626),
                            )
                            DecoratedMonsterPortrait(
                                portraitRes = monster.portraitRes,
                                decorationUrl = monster.decorationUrl,
                                sizeDp = 42,
                                highlighted = turn == DuelTurn.MONSTER,
                            )
                        }
                    }
                }

                // Compact Power-Up Bar (real Shop charges!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val canPeek = turn == DuelTurn.PLAYER && peekCharges > 0 && peekIndices.isEmpty() && secondPickIdx == null
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (canPeek) Color(0xFF8B5CF6).copy(alpha = 0.14f) else smile.mutedPill.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (canPeek) Color(0xFF8B5CF6).copy(alpha = 0.45f) else smile.divider),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = canPeek) {
                                val candidates = cards.indices.filter { !cards[it].isMatched && !cards[it].isFlipped && it != firstPickIdx }.shuffled().take(2)
                                if (candidates.isNotEmpty() && onConsumePowerUp("peek")) {
                                    peekIndices = candidates.toSet()
                                    statusBanner = "Peek Crystal revealed ${candidates.size} emblems!"
                                }
                            }
                            .testTag("match_peek_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = "Peek Crystal", tint = Color(0xFF8B5CF6), modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Peek ($peekCharges)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                        }
                    }
                    val canShield = !shieldArmed && shieldCharges > 0
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (shieldArmed) Color(0xFF0EA5E9).copy(alpha = 0.24f) else smile.mutedPill.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (shieldArmed || canShield) Color(0xFF0EA5E9).copy(alpha = 0.45f) else smile.divider),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = canShield) {
                                if (onConsumePowerUp("shield")) {
                                    shieldArmed = true
                                    statusBanner = "Sleep Shield armed — sleep loss blocked!"
                                }
                            }
                            .testTag("match_shield_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = "Sleep Shield", tint = Color(0xFF0EA5E9), modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (shieldArmed) "Shield ON" else "Shield ($shieldCharges)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (shieldArmed) Color(0xFF0EA5E9) else MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        }
                    }
                    val canBoost = !coinBoostActive && coinBoostCharges > 0
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (coinBoostActive) Color(0xFFD97706).copy(alpha = 0.22f) else smile.mutedPill.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (coinBoostActive || canBoost) Color(0xFFD97706).copy(alpha = 0.45f) else smile.divider),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = canBoost) {
                                if (onConsumePowerUp("coinBoost")) {
                                    coinBoostActive = true
                                    statusBanner = "Coin Charm active — +50% Dream Coins!"
                                }
                            }
                            .testTag("match_coin_boost_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Coin Boost", tint = Color(0xFFD97706), modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (coinBoostActive) "+50% ON" else "x1.5 ($coinBoostCharges)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (coinBoostActive) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.blueSoft,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenShop() }
                            .testTag("match_open_shop"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = "Open Shop", tint = primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // 4x4 3D Flip Illustrated Emblem Grid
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
                                FlipMatchTile(
                                    shapeId = card.shapeId,
                                    isFlipped = card.isFlipped || index in peekIndices,
                                    isMatched = card.isMatched,
                                    matchedByMe = card.matchedByPlayer,
                                    enabled = turn == DuelTurn.PLAYER && secondPickIdx == null && index !in peekIndices,
                                    testTag = "match_card_$index",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        cards = cards.mapIndexed { idx, c ->
                                            if (idx == index) c.copy(isFlipped = true) else c
                                        }
                                        if (firstPickIdx == null) firstPickIdx = index else secondPickIdx = index
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
