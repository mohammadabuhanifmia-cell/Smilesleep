package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaUserProfile
import com.example.data.DreamGuardStats
import com.example.data.guardianRankTitle
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.screens.dreamguard.DAWN_TARGET_MINUTES
import com.example.ui.screens.dreamguard.DreamGamePhase
import com.example.ui.screens.dreamguard.DreamGuardCanvas
import com.example.ui.screens.dreamguard.DreamGuardLeaderboardTab
import com.example.ui.screens.dreamguard.DreamGuardResultDialog
import com.example.ui.screens.dreamguard.DreamGuardRoundState
import com.example.ui.screens.dreamguard.DreamGuardUpgradesTab
import com.example.ui.screens.dreamguard.DreamMonster
import com.example.ui.screens.dreamguard.DreamOrb
import com.example.ui.screens.dreamguard.DreamTapRipple
import com.example.ui.screens.dreamguard.LanternBeam
import com.example.ui.screens.dreamguard.createInitialRound
import com.example.ui.screens.dreamguard.monsterScreenPos
import com.example.ui.screens.dreamguard.pickMonsterKind
import com.example.ui.theme.SmileTheme
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

@Composable
fun DreamGuardScreen(
    displayName: String,
    myUid: String?,
    myProfile: ArenaUserProfile?,
    isProActive: Boolean,
    cosmetics: List<ArenaCosmeticItem>,
    arenaDirectory: List<ArenaDirectoryMember>,
    stats: DreamGuardStats,
    onRecordSession: (minutesSlept: Int, coinsEarned: Int, dawnVictory: Boolean) -> Unit,
    onUpgradeDefense: (defenseId: String, cost: Int) -> Boolean,
    onBuyPowerUp: (kind: String, cost: Int) -> Boolean,
    onConsumePowerUp: (kind: String) -> Boolean,
    onLevelUpGuardian: (cost: Int) -> Boolean,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Play, 1 = Upgrades, 2 = Ranks
    var round by remember { mutableStateOf(createInitialRound(stats, startPlaying = false)) }
    val rng = remember { Random(System.currentTimeMillis()) }

    val resolvedDecoration = remember(myProfile, cosmetics) {
        myProfile?.let { CosmeticMediaSupport.resolveCosmeticSource(it.avatarDecorationId, it.avatarDecorationUrl, cosmetics) }
    }
    val resolvedDesign = remember(myProfile, cosmetics) {
        myProfile?.let { CosmeticMediaSupport.resolveCosmeticSource(it.profileDesignId, it.profileDesignUrl, cosmetics) }
    }

    // Core 60fps simulation loop while actively playing
    LaunchedEffect(round.phase, activeTab) {
        if (round.phase != DreamGamePhase.PLAYING || activeTab != 0) return@LaunchedEffect
        var lastNanos = 0L
        while (round.phase == DreamGamePhase.PLAYING && activeTab == 0) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                round = stepDreamGuardRound(round, stats, dt, rng)
            }
        }
    }

    // Persist rewards once per finished run (Victory or Defeat)
    LaunchedEffect(round.phase, round.rewardsCommitted) {
        if (!round.rewardsCommitted && (round.phase == DreamGamePhase.VICTORY || round.phase == DreamGamePhase.DEFEAT)) {
            val isWin = round.phase == DreamGamePhase.VICTORY
            val mins = if (isWin) maxOf(round.dreamMinutes, DAWN_TARGET_MINUTES) else round.dreamMinutes
            val dawnBonus = if (isWin) 45 + stats.guardianLevel * 6 else 0
            onRecordSession(mins, round.runCoins + dawnBonus, isWin)
            round = round.copy(rewardsCommitted = true)
        }
    }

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
            // Compact Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = {
                        // Save partial minutes/coins if leaving mid-game
                        if (round.phase == DreamGamePhase.PLAYING || round.phase == DreamGamePhase.PAUSED) {
                            if (!round.rewardsCommitted && (round.dreamMinutes > 0 || round.runCoins > 0)) {
                                onRecordSession(round.dreamMinutes, round.runCoins, false)
                            }
                        }
                        onDismiss()
                    },
                    modifier = Modifier.testTag("dream_guard_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Close Dream Guard",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Dream Guard",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${round.chapter.title} • ${round.chapter.subtitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = smile.amberSoft,
                    border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = "Dream Coins",
                            tint = smile.amberIcon,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "${stats.dreamCoins}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = smile.amberIcon,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Sleeping Profile Hero with Customized Avatar, Animated Zzz, and Minutes Counter
            SleepingProfileHero(
                displayName = myProfile?.displayName ?: displayName,
                avatarBase64 = myProfile?.avatarBase64,
                isPro = myProfile?.isPro == true || isProActive,
                ringStyleId = myProfile?.proRingStyle ?: "classic",
                animStyleId = myProfile?.proAnimStyle ?: "none",
                decorationUrl = resolvedDecoration,
                designUrl = resolvedDesign,
                round = round,
                stats = stats,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )

            // 3 Clean Sub-Tabs: Play | Upgrades | Ranks
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Play", "Upgrades", "Ranks").forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) primary else smile.mutedPill,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { activeTab = idx }
                            .testTag("dg_tab_${label.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Compact HP + Shield Bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Sanctuary Calm  ${round.hp.toInt()}/${round.maxHp.toInt()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (round.maxShield > 0f) "Shield ${round.shield.toInt()}/${round.maxShield.toInt()}  •  +${round.runCoins} coins"
                                    else "+${round.runCoins} run coins",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (round.shield > 0f) Color(0xFF0EA5E9) else smile.amberIcon,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (round.hp / round.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                                color = if (round.hp / round.maxHp > 0.35f) Color(0xFF22C55E) else Color(0xFFEF4444),
                                trackColor = smile.mutedPill,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        }

                        // Interactive Canvas Arena
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(1.2.dp, primary.copy(alpha = 0.25f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("dream_guard_arena"),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                DreamGuardCanvas(
                                    round = round,
                                    stats = stats,
                                    onTapNormalized = { xFrac, yFrac, w, h ->
                                        if (round.phase == DreamGamePhase.PLAYING) {
                                            round = handleArenaTap(round, stats, xFrac, yFrac, w, h)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )

                                // Ready / Paused Overlay inside Arena
                                if (round.phase == DreamGamePhase.READY || round.phase == DreamGamePhase.PAUSED) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFF0F172A).copy(alpha = 0.62f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(20.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Bedtime,
                                                contentDescription = null,
                                                tint = Color(0xFFFDE047),
                                                modifier = Modifier.size(44.dp),
                                            )
                                            Text(
                                                text = if (round.phase == DreamGamePhase.READY) "Guard Your Sleep" else "Night Paused",
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White,
                                            )
                                            Text(
                                                text = "Tap monsters to calm them & catch golden Dream Orbs. Reach ${DAWN_TARGET_MINUTES}m for the Dawn Chest!",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.85f),
                                                maxLines = 2,
                                            )
                                            Button(
                                                onClick = {
                                                    round = if (round.phase == DreamGamePhase.READY) {
                                                        createInitialRound(stats, startPlaying = true)
                                                    } else {
                                                        round.copy(phase = DreamGamePhase.PLAYING)
                                                    }
                                                },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("dg_start_resume_btn"),
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = if (round.phase == DreamGamePhase.READY) "Start Sleeping" else "Resume",
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Combo Pill
                                if (round.combo >= 3 && round.phase == DreamGamePhase.PLAYING) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFFF59E0B).copy(alpha = 0.90f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(12.dp),
                                    ) {
                                        Text(
                                            text = "${round.combo}x Combo!",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Action Controls Bar: Power-Ups + Pause/Restart
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PowerUpActionPill(
                                label = "Burst (${stats.burstCharges})",
                                icon = Icons.Rounded.Bolt,
                                accent = Color(0xFFEAB308),
                                enabled = round.phase == DreamGamePhase.PLAYING && stats.burstCharges > 0,
                                modifier = Modifier.weight(1f),
                                testTag = "dg_use_burst",
                                onClick = {
                                    if (onConsumePowerUp("burst")) {
                                        val bonusCoins = round.monsters.sumOf { it.kind.coinReward }
                                        val cleared = round.monsters.size
                                        round = round.copy(
                                            monsters = emptyList(),
                                            runCoins = round.runCoins + bonusCoins,
                                            monstersCleared = round.monstersCleared + cleared,
                                            burstFlash = 1f,
                                        )
                                    }
                                },
                            )
                            PowerUpActionPill(
                                label = "Freeze (${stats.freezeCharges})",
                                icon = Icons.Rounded.AcUnit,
                                accent = Color(0xFF0EA5E9),
                                enabled = round.phase == DreamGamePhase.PLAYING && stats.freezeCharges > 0,
                                modifier = Modifier.weight(1f),
                                testTag = "dg_use_freeze",
                                onClick = {
                                    if (onConsumePowerUp("freeze")) {
                                        round = round.copy(freezeRemainingSec = 6f)
                                    }
                                },
                            )
                            IconButton(
                                onClick = {
                                    round = when (round.phase) {
                                        DreamGamePhase.PLAYING -> round.copy(phase = DreamGamePhase.PAUSED)
                                        DreamGamePhase.PAUSED -> round.copy(phase = DreamGamePhase.PLAYING)
                                        else -> createInitialRound(stats, startPlaying = true)
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(smile.mutedPill)
                                    .testTag("dg_pause_btn"),
                            ) {
                                Icon(
                                    imageVector = when (round.phase) {
                                        DreamGamePhase.PLAYING -> Icons.Rounded.Pause
                                        DreamGamePhase.PAUSED -> Icons.Rounded.PlayArrow
                                        else -> Icons.Rounded.Refresh
                                    },
                                    contentDescription = "Pause or restart",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                1 -> Box(modifier = Modifier.weight(1f)) {
                    DreamGuardUpgradesTab(
                        stats = stats,
                        onUpgradeDefense = { id, cost -> onUpgradeDefense(id, cost) },
                        onBuyPowerUp = { kind, cost -> onBuyPowerUp(kind, cost) },
                        onLevelUpGuardian = { cost -> onLevelUpGuardian(cost) },
                    )
                }

                else -> Box(modifier = Modifier.weight(1f)) {
                    DreamGuardLeaderboardTab(
                        directory = arenaDirectory,
                        cosmetics = cosmetics,
                        myUid = myUid,
                    )
                }
            }
        }
    }

    if (round.phase == DreamGamePhase.VICTORY || round.phase == DreamGamePhase.DEFEAT) {
        val isWin = round.phase == DreamGamePhase.VICTORY
        val mins = if (isWin) maxOf(round.dreamMinutes, DAWN_TARGET_MINUTES) else round.dreamMinutes
        val dawnBonus = if (isWin) 45 + stats.guardianLevel * 6 else 0
        DreamGuardResultDialog(
            victory = isWin,
            minutesSlept = mins,
            coinsEarned = round.runCoins,
            dawnBonusCoins = dawnBonus,
            monstersCleared = round.monstersCleared,
            orbsCollected = round.orbsCollected,
            onPlayAgain = { round = createInitialRound(stats, startPlaying = true) },
            onOpenUpgrades = {
                activeTab = 1
                round = createInitialRound(stats, startPlaying = false)
            },
            onDismiss = { round = createInitialRound(stats, startPlaying = false) },
        )
    }
}

@Composable
private fun SleepingProfileHero(
    displayName: String,
    avatarBase64: String?,
    isPro: Boolean,
    ringStyleId: String,
    animStyleId: String,
    decorationUrl: String?,
    designUrl: String?,
    round: DreamGuardRoundState,
    stats: DreamGuardStats,
    modifier: Modifier = Modifier,
) {
    val zzzAnim by rememberInfiniteTransition(label = "dg_zzz").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "dg_zzz_prog",
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF312E81)),
                    ),
                ),
        ) {
            if (CosmeticMediaSupport.isValidCosmeticSource(designUrl)) {
                AnimatedCosmeticImage(
                    source = designUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.42f,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Customized Avatar with floating Zzz animation above it
                Box(
                    modifier = Modifier.size(78.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        progress = { round.minuteProgress },
                        color = Color(0xFFFDE047),
                        trackColor = Color.White.copy(alpha = 0.2f),
                        strokeWidth = 3.5.dp,
                        modifier = Modifier.size(74.dp),
                    )
                    ArenaAvatar(
                        displayName = displayName,
                        avatarBase64 = avatarBase64,
                        isPro = isPro,
                        ringStyleId = ringStyleId,
                        animStyleId = animStyleId,
                        decorationUrl = decorationUrl,
                        size = 58.dp,
                    )
                    // Floating Zzz glyphs rising gracefully while sleeping
                    listOf(0f, 0.36f, 0.72f).forEachIndexed { i, offset ->
                        val p = (zzzAnim + offset) % 1f
                        Text(
                            text = if (i == 0) "Z" else "z",
                            fontSize = (10 + i * 3).sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFEF08A),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-2 + p * 10f).dp, y = (6 - p * 22f).dp)
                                .alpha(1f - p),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Lv.${stats.guardianLevel} • ${guardianRankTitle(stats.guardianLevel)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HeroBadge(
                            text = "Slept ${round.dreamMinutes}m",
                            bg = Color(0xFFFDE047).copy(alpha = 0.22f),
                            fg = Color(0xFFFEF08A),
                        )
                        HeroBadge(
                            text = "Pure ${stats.pureSleepMinutes}m",
                            bg = Color.White.copy(alpha = 0.16f),
                            fg = Color.White,
                        )
                    }
                }

                // Prominent minutes counter (no rushing seconds)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${round.dreamMinutes}m",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFFFEF08A),
                    )
                    Text(
                        text = "/ ${DAWN_TARGET_MINUTES}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBadge(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun PowerUpActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (enabled) accent.copy(alpha = 0.16f) else smile.mutedPill,
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.55f) else smile.divider),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun stepDreamGuardRound(
    r: DreamGuardRoundState,
    stats: DreamGuardStats,
    dt: Float,
    rng: Random,
): DreamGuardRoundState {
    val nextElapsed = r.elapsedRealSec + dt
    val chapter = r.chapter
    var nextId = r.nextEntityId
    var hp = r.hp
    var shield = r.shield
    var runCoins = r.runCoins
    var cleared = r.monstersCleared
    val freezeLeft = (r.freezeRemainingSec - dt).coerceAtLeast(0f)
    val speedFactor = if (freezeLeft > 0f) 0.25f else 1.0f

    // Warm Blanket passive HP regen
    if (stats.warmBlanketLv > 0 && hp < r.maxHp) {
        hp = (hp + dt * stats.warmBlanketLv * 1.1f).coerceAtMost(r.maxHp)
    }

    // Combo decay
    val comboTimer = (r.comboTimer - dt).coerceAtLeast(0f)
    val combo = if (comboTimer <= 0f) 0 else r.combo

    // Spawn monsters
    var spawnTimer = r.spawnTimer - dt
    val monsters = r.monsters.toMutableList()
    if (spawnTimer <= 0f && monsters.size < 14) {
        spawnTimer = chapter.spawnIntervalSec * (0.85f + rng.nextFloat() * 0.3f)
        val kind = pickMonsterKind(r.dreamMinutes, rng)
        val scaledHp = kind.baseHp * chapter.hpScale
        monsters += DreamMonster(
            id = nextId++,
            kind = kind,
            angle = rng.nextFloat() * (2f * PI.toFloat()),
            dist = 1.08f,
            hp = scaledHp,
            maxHp = scaledHp,
            wobblePhase = rng.nextFloat() * 6f,
        )
    }

    // Spawn drifting golden Dream Orbs
    var orbTimer = r.orbTimer - dt
    val orbs = r.orbs.toMutableList()
    if (orbTimer <= 0f && orbs.size < 3) {
        orbTimer = 5.2f + rng.nextFloat() * 2.5f
        orbs += DreamOrb(
            id = nextId++,
            xFrac = 0.16f + rng.nextFloat() * 0.68f,
            yFrac = 0.16f + rng.nextFloat() * 0.68f,
            vx = (rng.nextFloat() - 0.5f) * 0.04f,
            vy = (rng.nextFloat() - 0.5f) * 0.04f,
            coinValue = 8 + r.dreamMinutes * 4,
            phase = rng.nextFloat() * 6f,
        )
    }

    // Move & expire orbs
    val updatedOrbs = orbs.mapNotNull { o ->
        val life = o.life - dt
        if (life <= 0f) null
        else o.copy(
            xFrac = (o.xFrac + o.vx * dt).coerceIn(0.08f, 0.92f),
            yFrac = (o.yFrac + o.vy * dt).coerceIn(0.08f, 0.92f),
            life = life,
        )
    }

    // Auto-defense: Moon Lantern fires beam at closest monster
    val beams = r.beams.mapNotNull { b ->
        val l = b.life - dt
        if (l <= 0f) null else b.copy(life = l)
    }.toMutableList()
    var lanternTimer = r.lanternTimer - dt
    val lanternCooldown = (1.35f - stats.moonLanternLv * 0.08f).coerceAtLeast(0.45f)
    if (lanternTimer <= 0f && monsters.isNotEmpty()) {
        val targetIdx = monsters.indices.minByOrNull { monsters[it].dist } ?: -1
        if (targetIdx >= 0) {
            val t = monsters[targetIdx]
            val dmg = 10f + stats.moonLanternLv * 7f + stats.guardianLevel * 2f
            val tx = 0.5f + kotlin.math.cos(t.angle) * t.dist * 0.46f
            val ty = 0.5f + kotlin.math.sin(t.angle) * t.dist * 0.46f
            beams += LanternBeam(targetX = tx, targetY = ty)
            val newHp = t.hp - dmg
            if (newHp <= 0f) {
                monsters.removeAt(targetIdx)
                runCoins += t.kind.coinReward
                cleared++
            } else {
                monsters[targetIdx] = t.copy(hp = newHp, hitFlash = 0.12f)
            }
            lanternTimer = lanternCooldown
        }
    }

    // Auto-defense: Lullaby Chime pulse wave slows & damages all
    var chimeTimer = r.chimeTimer - dt
    var chimeRing = if (r.chimeRingProgress >= 0f) r.chimeRingProgress + dt * 1.45f else -1f
    if (chimeRing > 1f) chimeRing = -1f
    if (stats.lullabyChimeLv > 0 && chimeTimer <= 0f) {
        chimeTimer = (7.2f - stats.lullabyChimeLv * 0.35f).coerceAtLeast(3.5f)
        chimeRing = 0f
        val pulseDmg = 8f + stats.lullabyChimeLv * 5f
        val iter = monsters.listIterator()
        while (iter.hasNext()) {
            val m = iter.next()
            val newHp = m.hp - pulseDmg
            if (newHp <= 0f) {
                iter.remove()
                runCoins += m.kind.coinReward
                cleared++
            } else {
                iter.set(m.copy(hp = newHp, slowTimer = 2.6f, hitFlash = 0.12f))
            }
        }
    }

    // Advance monsters toward central Dream Core
    val aliveMonsters = mutableListOf<DreamMonster>()
    for (m in monsters) {
        val slowMult = if (m.slowTimer > 0f) 0.55f else 1.0f
        val nextDist = m.dist - m.kind.speed * slowMult * speedFactor * dt
        if (nextDist <= 0.16f) {
            var incoming = m.kind.damage
            if (shield > 0f) {
                val absorbed = min(shield, incoming)
                shield -= absorbed
                incoming -= absorbed
            }
            hp -= incoming
        } else {
            aliveMonsters += m.copy(
                dist = nextDist,
                hitFlash = (m.hitFlash - dt).coerceAtLeast(0f),
                slowTimer = (m.slowTimer - dt).coerceAtLeast(0f),
            )
        }
    }

    val ripples = r.ripples.mapNotNull { rp ->
        val p = rp.progress + dt * 2.8f
        if (p >= 1f) null else rp.copy(progress = p)
    }

    val nextPhase = when {
        hp <= 0f -> DreamGamePhase.DEFEAT
        (nextElapsed / 12f).toInt() >= DAWN_TARGET_MINUTES -> DreamGamePhase.VICTORY
        else -> r.phase
    }

    return r.copy(
        phase = nextPhase,
        elapsedRealSec = nextElapsed,
        hp = hp.coerceAtLeast(0f),
        shield = shield.coerceAtLeast(0f),
        runCoins = runCoins,
        monstersCleared = cleared,
        combo = combo,
        comboTimer = comboTimer,
        freezeRemainingSec = freezeLeft,
        burstFlash = (r.burstFlash - dt * 2.2f).coerceAtLeast(0f),
        chimeRingProgress = chimeRing,
        lanternAngle = r.lanternAngle + dt * 1.45f,
        monsters = aliveMonsters,
        orbs = updatedOrbs,
        beams = beams,
        ripples = ripples,
        spawnTimer = spawnTimer,
        orbTimer = orbTimer,
        lanternTimer = lanternTimer,
        chimeTimer = chimeTimer,
        nextEntityId = nextId,
    )
}

private fun handleArenaTap(
    r: DreamGuardRoundState,
    stats: DreamGuardStats,
    xFrac: Float,
    yFrac: Float,
    arenaW: Float,
    arenaH: Float,
): DreamGuardRoundState {
    val tx = xFrac * arenaW
    val ty = yFrac * arenaH
    val cx = arenaW / 2f
    val cy = arenaH / 2f
    val radius = min(arenaW, arenaH) * 0.46f

    // 1. Check golden Dream Orbs first (generous tap hitbox)
    val orbIdx = r.orbs.indexOfFirst { orb ->
        hypot(orb.xFrac * arenaW - tx, orb.yFrac * arenaH - ty) <= min(arenaW, arenaH) * 0.085f
    }
    if (orbIdx >= 0) {
        val caught = r.orbs[orbIdx]
        return r.copy(
            orbs = r.orbs.toMutableList().apply { removeAt(orbIdx) },
            runCoins = r.runCoins + caught.coinValue,
            orbsCollected = r.orbsCollected + 1,
            ripples = r.ripples + DreamTapRipple(xFrac, yFrac, color = Color(0xFFFDE047)),
        )
    }

    // 2. Check monsters (generous touch radius for responsive feel)
    val tapDamage = 20f + stats.guardianLevel * 6f
    val hitIdx = r.monsters.indices.minByOrNull { i ->
        val (mx, my) = monsterScreenPos(r.monsters[i], cx, cy, radius)
        hypot(mx - tx, my - ty)
    }
    if (hitIdx != null) {
        val m = r.monsters[hitIdx]
        val (mx, my) = monsterScreenPos(m, cx, cy, radius)
        val hitRange = min(arenaW, arenaH) * (m.kind.radiusFrac + 0.068f)
        if (hypot(mx - tx, my - ty) <= hitRange) {
            val nextHp = m.hp - tapDamage
            val updatedList = r.monsters.toMutableList()
            val nextCombo = r.combo + 1
            return if (nextHp <= 0f) {
                updatedList.removeAt(hitIdx)
                val comboBonus = if (nextCombo >= 5) 2 else 0
                r.copy(
                    monsters = updatedList,
                    runCoins = r.runCoins + m.kind.coinReward + comboBonus,
                    monstersCleared = r.monstersCleared + 1,
                    combo = nextCombo,
                    comboTimer = 2.4f,
                    ripples = r.ripples + DreamTapRipple(xFrac, yFrac, color = Color(0xFF4ADE80)),
                )
            } else {
                updatedList[hitIdx] = m.copy(hp = nextHp, hitFlash = 0.14f)
                r.copy(
                    monsters = updatedList,
                    combo = nextCombo,
                    comboTimer = 2.4f,
                    ripples = r.ripples + DreamTapRipple(xFrac, yFrac, color = Color(0xFF93C5FD)),
                )
            }
        }
    }

    return r.copy(ripples = r.ripples + DreamTapRipple(xFrac, yFrac))
}
