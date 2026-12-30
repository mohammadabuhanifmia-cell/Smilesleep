package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.Psychology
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaUserProfile
import com.example.data.DreamGuardStats
import com.example.data.DreamQuizSet
import com.example.data.WalletCard
import com.example.data.guardianRankTitle
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.components.MonoPalette
import com.example.ui.components.rememberMonoPalette
import com.example.ui.screens.dreamguard.DreamGuardLeaderboardTab
import com.example.ui.screens.dreamguard.DreamGuardShopTab
import com.example.ui.screens.dreamguard.DreamGuardWithdrawTab
import com.example.ui.screens.dreamguard.DreamQuizMode
import com.example.ui.screens.dreamguard.MonsterMatchMode

private enum class DreamGameMode {
    HUB,
    QUIZ,
    MATCH,
}

@Composable
fun DreamGuardScreen(
    displayName: String,
    myUid: String?,
    myProfile: ArenaUserProfile?,
    isProActive: Boolean,
    isSignedIn: Boolean = myUid != null,
    walletCard: WalletCard? = null,
    cosmetics: List<ArenaCosmeticItem>,
    arenaDirectory: List<ArenaDirectoryMember>,
    stats: DreamGuardStats,
    onRecordSession: (minutesSlept: Int, coinsEarned: Int, dawnVictory: Boolean) -> Unit,
    onUpgradeDefense: (defenseId: String, cost: Int) -> Boolean,
    onBuyPowerUp: (kind: String, cost: Int) -> Boolean,
    onConsumePowerUp: (kind: String) -> Boolean,
    onLevelUpGuardian: (cost: Int) -> Boolean,
    onOpenWallet: () -> Unit = {},
    onWithdrawToSperx: (mode: String, requestedUnits: Int, onResult: (Boolean, String) -> Unit) -> Unit = { _, _, cb ->
        cb(false, "Withdraw unavailable.")
    },
    onDismiss: () -> Unit,
    onLoadQuizSet: (forceNew: Boolean, onResult: (Result<DreamQuizSet>) -> Unit) -> Unit = { _, _ -> },
    onMarkQuizSetPlayed: (setId: String) -> Unit = {},
) {
    val mono = rememberMonoPalette()
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Games, 1 = Shop, 2 = Withdraw, 3 = Ranks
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
            .background(mono.bg)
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
                    hint5050Charges = stats.hint5050Charges,
                    shieldCharges = stats.shieldCharges,
                    coinBoostCharges = stats.coinBoostCharges,
                    onConsumePowerUp = onConsumePowerUp,
                    onOpenShop = {
                        activeMode = DreamGameMode.HUB
                        activeTab = 1
                    },
                )
            }

            DreamGameMode.MATCH -> {
                MonsterMatchMode(
                    onCompleteSession = onRecordSession,
                    onExit = { activeMode = DreamGameMode.HUB },
                    peekCharges = stats.peekCharges,
                    shieldCharges = stats.shieldCharges,
                    coinBoostCharges = stats.coinBoostCharges,
                    onConsumePowerUp = onConsumePowerUp,
                    onOpenShop = {
                        activeMode = DreamGameMode.HUB
                        activeTab = 1
                    },
                )
            }

            DreamGameMode.HUB -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp),
                ) {
                    // Clean Monochrome Header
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
                                tint = mono.ink,
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Dream Guard",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                            )
                            Text(
                                text = "Quiz, Duels & Sperx Rewards",
                                style = MaterialTheme.typography.labelSmall,
                                color = mono.muted,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mono.pill,
                            border = BorderStroke(1.dp, mono.divider),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_dream_coin),
                                    contentDescription = "Dream Coins",
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "${stats.dreamCoins}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = mono.ink,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Clean Monochrome Sleeping Profile Hero
                    SleepingProfileHero(
                        mono = mono,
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

                    // 4 Clean Monochrome Tabs: Games | Shop | Withdraw | Ranks
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("Games", "Shop", "Withdraw", "Ranks").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) mono.accentBg else mono.pill,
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
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) mono.accentFg else mono.muted,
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
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                item {
                                    GameModeCard(
                                        mono = mono,
                                        title = "Mind Quiz",
                                        subtitle = "20 unique AI questions saved & shared once per player",
                                        badgeText = "KNOWLEDGE",
                                        detailText = "50/50 hints • Streak bonuses • +Coins",
                                        icon = Icons.Rounded.Psychology,
                                        testTag = "dg_mode_quiz",
                                        onClick = { activeMode = DreamGameMode.QUIZ },
                                    )
                                }

                                item {
                                    GameModeCard(
                                        mono = mono,
                                        title = "Challenge Monsters",
                                        subtitle = "Spin to battle 5 illustrated Dream Monsters turn by turn",
                                        badgeText = "TURN-BASED DUEL",
                                        detailText = "3D flip emblems • Smart AI • Win coins or lose sleep",
                                        icon = Icons.Rounded.GridView,
                                        testTag = "dg_mode_match",
                                        onClick = { activeMode = DreamGameMode.MATCH },
                                    )
                                }

                                item {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = mono.card,
                                        border = BorderStroke(1.dp, mono.divider),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = mono.pill,
                                                modifier = Modifier.size(38.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AutoAwesome,
                                                        contentDescription = null,
                                                        tint = mono.ink,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Earn & convert into Sperx",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = mono.ink,
                                                )
                                                Text(
                                                    text = "Play Quiz and Monster Duels for Pure Sleep minutes and Dream Coins, then withdraw to your Smilesleep Card.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = mono.muted,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> Box(modifier = Modifier.weight(1f)) {
                            DreamGuardShopTab(
                                stats = stats,
                                onBuyPowerUp = { kind, cost -> onBuyPowerUp(kind, cost) },
                                onLevelUpGuardian = { cost -> onLevelUpGuardian(cost) },
                            )
                        }

                        2 -> Box(modifier = Modifier.weight(1f)) {
                            DreamGuardWithdrawTab(
                                stats = stats,
                                isSignedIn = isSignedIn,
                                walletCard = walletCard,
                                onOpenWallet = onOpenWallet,
                                onWithdrawToSperx = onWithdrawToSperx,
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
    mono: MonoPalette,
    title: String,
    subtitle: String,
    badgeText: String,
    detailText: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = mono.pill,
                modifier = Modifier.size(58.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = mono.ink,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = mono.pill,
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.4.sp,
                        ),
                        color = mono.ink,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                    maxLines = 2,
                )
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = mono.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = CircleShape,
                color = mono.pill,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Play $title",
                        tint = mono.ink,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepingProfileHero(
    mono: MonoPalette,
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
        shape = RoundedCornerShape(22.dp),
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (CosmeticMediaSupport.isValidCosmeticSource(designUrl)) {
                AnimatedCosmeticImage(
                    source = designUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (mono.isNight) 0.14f else 0.08f,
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
                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ArenaAvatar(
                        displayName = displayName,
                        avatarBase64 = avatarBase64,
                        isPro = isPro,
                        ringStyleId = ringStyleId,
                        animStyleId = animStyleId,
                        decorationUrl = decorationUrl,
                        size = 56.dp,
                    )
                    listOf(0f, 0.36f, 0.72f).forEachIndexed { i, offset ->
                        val p = (zzzAnim + offset) % 1f
                        Text(
                            text = if (i == 0) "Z" else "z",
                            fontSize = (10 + i * 3).sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = mono.ink,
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
                        color = mono.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Lv.${stats.guardianLevel} • ${guardianRankTitle(stats.guardianLevel)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = mono.muted,
                        maxLines = 1,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HeroBadge(
                            text = "Best ${stats.bestNightMinutes}m",
                            bg = mono.pill,
                            fg = mono.ink,
                        )
                        HeroBadge(
                            text = "Pure ${stats.pureSleepMinutes}m",
                            bg = mono.pill,
                            fg = mono.ink,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${stats.pureSleepMinutes}m",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = mono.ink,
                    )
                    Text(
                        text = "SLEPT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBadge(text: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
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
