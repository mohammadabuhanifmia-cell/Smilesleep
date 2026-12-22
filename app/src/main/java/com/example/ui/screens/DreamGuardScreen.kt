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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaUserProfile
import com.example.data.DreamGuardStats
import com.example.data.DreamQuizSet
import com.example.data.guardianRankTitle
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.screens.dreamguard.DreamGuardLeaderboardTab
import com.example.ui.screens.dreamguard.DreamGuardUpgradesTab
import com.example.ui.screens.dreamguard.DreamQuizMode
import com.example.ui.screens.dreamguard.MonsterMatchMode
import com.example.ui.screens.dreamguard.TacticalRadarMode
import com.example.ui.theme.SmileTheme

private enum class DreamGameMode {
    HUB,
    QUIZ,
    RADAR,
    MATCH,
}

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
    onLoadQuizSet: (forceNew: Boolean, onResult: (Result<DreamQuizSet>) -> Unit) -> Unit = { _, _ -> },
    onMarkQuizSetPlayed: (setId: String) -> Unit = {},
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Games, 1 = Upgrades, 2 = Ranks
    var activeMode by remember { mutableStateOf(DreamGameMode.HUB) }

    BackHandler {
        if (activeMode != DreamGameMode.HUB) {
            activeMode = DreamGameMode.HUB
        } else {
            onDismiss()
        }
    }

    val resolvedDecoration = remember(myProfile, cosmetics) {
        myProfile?.let { CosmeticMediaSupport.resolveCosmeticSource(it.avatarDecorationId, it.avatarDecorationUrl, cosmetics) }
    }
    val resolvedDesign = remember(myProfile, cosmetics) {
        myProfile?.let { CosmeticMediaSupport.resolveCosmeticSource(it.profileDesignId, it.profileDesignUrl, cosmetics) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (activeMode) {
            DreamGameMode.QUIZ -> {
                DreamQuizMode(
                    onLoadQuizSet = onLoadQuizSet,
                    onMarkSetPlayed = onMarkQuizSetPlayed,
                    onCompleteSession = onRecordSession,
                    onExit = { activeMode = DreamGameMode.HUB },
                )
            }

            DreamGameMode.RADAR -> {
                TacticalRadarMode(
                    onCompleteSession = onRecordSession,
                    onExit = { activeMode = DreamGameMode.HUB },
                )
            }

            DreamGameMode.MATCH -> {
                MonsterMatchMode(
                    onCompleteSession = onRecordSession,
                    onExit = { activeMode = DreamGameMode.HUB },
                )
            }

            DreamGameMode.HUB -> {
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
                            onClick = onDismiss,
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
                                text = "3 Modes • Sleep Survival Hub",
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

                    // Sleeping Profile Hero with Customized Avatar, Animated Zzz, and Sleep Minutes
                    SleepingProfileHero(
                        displayName = myProfile?.displayName ?: displayName,
                        avatarBase64 = myProfile?.avatarBase64,
                        isPro = myProfile?.isPro == true || isProActive,
                        ringStyleId = myProfile?.proRingStyle ?: "classic",
                        animStyleId = myProfile?.proAnimStyle ?: "none",
                        decorationUrl = resolvedDecoration,
                        designUrl = resolvedDesign,
                        stats = stats,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )

                    // 3 Clean Sub-Tabs: Games | Upgrades | Ranks
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Games", "Upgrades", "Ranks").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) primary else smile.mutedPill,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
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
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                item {
                                    GameModeCard(
                                        title = "Mind Quiz",
                                        subtitle = "20 unique AI questions saved & shared once per player",
                                        badgeText = "KNOWLEDGE",
                                        detailText = "Calm trivia • Check the right answer • +Coins",
                                        icon = Icons.Rounded.Psychology,
                                        gradientColors = listOf(Color(0xFF1E3A8A), Color(0xFF4F46E5)),
                                        accentColor = Color(0xFF93C5FD),
                                        monospace = false,
                                        testTag = "dg_mode_quiz",
                                        onClick = { activeMode = DreamGameMode.QUIZ },
                                    )
                                }

                                item {
                                    GameModeCard(
                                        title = "Tactical Base Defense",
                                        subtitle = "Command radar defense against incoming vectors",
                                        badgeText = "RADAR OPS",
                                        detailText = "Hex core • Auto turrets • Wave upgrades",
                                        icon = Icons.Rounded.Radar,
                                        gradientColors = listOf(Color(0xFF070D19), Color(0xFF0F253E)),
                                        accentColor = Color(0xFF38BDF8),
                                        monospace = true,
                                        testTag = "dg_mode_radar",
                                        onClick = { activeMode = DreamGameMode.RADAR },
                                    )
                                }

                                item {
                                    GameModeCard(
                                        title = "Challenge Monsters",
                                        subtitle = "Spin the reel to face 5 decorated Dream Monsters",
                                        badgeText = "MEMORY DUEL",
                                        detailText = "4x4 shape pairs • Match to strike & defeat",
                                        icon = Icons.Rounded.GridView,
                                        gradientColors = listOf(Color(0xFF3B0764), Color(0xFF7E22CE)),
                                        accentColor = Color(0xFFE9D5FF),
                                        monospace = false,
                                        testTag = "dg_mode_match",
                                        onClick = { activeMode = DreamGameMode.MATCH },
                                    )
                                }

                                item {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = smile.mutedPill.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, smile.divider),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Every mode builds your Dream Profile",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = "Earn Pure Sleep minutes and Dream Coins across all 3 games to climb the global leaderboard.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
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
        }
    }
}

@Composable
private fun GameModeCard(
    title: String,
    subtitle: String,
    badgeText: String,
    detailText: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    accentColor: Color,
    monospace: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.35f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier.size(62.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
                                letterSpacing = if (monospace) 1.sp else 0.4.sp,
                            ),
                            color = accentColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = 2,
                    )
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
                        ),
                        color = accentColor.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Play $title",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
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
                    modifier = Modifier.size(74.dp),
                    contentAlignment = Alignment.Center,
                ) {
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
                            text = "Best ${stats.bestNightMinutes}m",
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

                // Prominent Pure Sleep minutes counter
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${stats.pureSleepMinutes}m",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFFFEF08A),
                    )
                    Text(
                        text = "SLEPT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
