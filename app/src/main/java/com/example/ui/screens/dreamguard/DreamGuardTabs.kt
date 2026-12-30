package com.example.ui.screens.dreamguard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaDirectoryMember
import com.example.data.DreamGuardStats
import com.example.data.guardianRankTitle
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.components.rememberMonoPalette

@Composable
fun DreamGuardShopTab(
    stats: DreamGuardStats,
    onBuyPowerUp: (kind: String, cost: Int) -> Unit,
    onLevelUpGuardian: (cost: Int) -> Unit,
) {
    val mono = rememberMonoPalette()
    val guardianCost = upgradeCostFor(65, stats.guardianLevel - 1)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Shop Header Strip
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = mono.pill,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = mono.ink,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Power-Up Shop",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                        Text(
                            text = "Spend Dream Coins on boosts for Mind Quiz & Monster Duels.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                }
            }
        }

        // Guardian Level-Up Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(mono.pill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = mono.ink,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Guardian Lv. ${stats.guardianLevel}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                        Text(
                            text = "${guardianRankTitle(stats.guardianLevel)} • Prestige rank badge",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    CoinBuyButton(
                        cost = guardianCost,
                        enabled = stats.dreamCoins >= guardianCost && stats.guardianLevel < 100,
                        label = if (stats.guardianLevel >= 100) "MAX" else "$guardianCost",
                        testTag = "dg_level_up_btn",
                        onClick = { onLevelUpGuardian(guardianCost) },
                    )
                }
            }
        }

        item {
            Text(
                text = "GAME POWER-UPS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = mono.muted,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }

        item {
            PowerUpCard(
                title = "50/50 Oracle Hint",
                subtitle = "Removes 2 wrong answers in Mind Quiz",
                badge = "Mind Quiz",
                owned = stats.hint5050Charges,
                cost = 25,
                coins = stats.dreamCoins,
                icon = Icons.Rounded.Lightbulb,
                testTag = "dg_buy_hint5050",
                onBuy = { onBuyPowerUp("hint5050", 25) },
            )
        }
        item {
            PowerUpCard(
                title = "Sleep Shield Charm",
                subtitle = "Blocks 1 wrong-answer hit or defeat sleep loss",
                badge = "Both Games",
                owned = stats.shieldCharges,
                cost = 30,
                coins = stats.dreamCoins,
                icon = Icons.Rounded.Shield,
                testTag = "dg_buy_shield",
                onBuy = { onBuyPowerUp("shield", 30) },
            )
        }
        item {
            PowerUpCard(
                title = "Peek Crystal",
                subtitle = "Reveals 2 unmatched cards briefly in Monster Duels",
                badge = "Monster Duels",
                owned = stats.peekCharges,
                cost = 35,
                coins = stats.dreamCoins,
                icon = Icons.Rounded.Visibility,
                testTag = "dg_buy_peek",
                onBuy = { onBuyPowerUp("peek", 35) },
            )
        }
        item {
            PowerUpCard(
                title = "Golden Coin Charm",
                subtitle = "Grants +50% Dream Coins for an entire round",
                badge = "Both Games",
                owned = stats.coinBoostCharges,
                cost = 40,
                coins = stats.dreamCoins,
                icon = Icons.Rounded.AutoAwesome,
                testTag = "dg_buy_coin_boost",
                onBuy = { onBuyPowerUp("coinBoost", 40) },
            )
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
fun DreamGuardUpgradesTab(
    stats: DreamGuardStats,
    onUpgradeDefense: (defenseId: String, cost: Int) -> Unit,
    onBuyPowerUp: (kind: String, cost: Int) -> Unit,
    onLevelUpGuardian: (cost: Int) -> Unit,
) {
    DreamGuardShopTab(
        stats = stats,
        onBuyPowerUp = onBuyPowerUp,
        onLevelUpGuardian = onLevelUpGuardian,
    )
}

@Composable
private fun UpgradeCard(
    title: String,
    subtitle: String,
    level: Int,
    maxLevel: Int,
    cost: Int,
    coins: Int,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onBuy: () -> Unit,
) {
    val mono = rememberMonoPalette()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(mono.pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(23.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                        maxLines = 1,
                    )
                    Surface(shape = RoundedCornerShape(50), color = mono.pill) {
                        Text(
                            text = if (level == 0) "Locked" else "Lv.$level/$maxLevel",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = mono.ink,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CoinBuyButton(
                cost = cost,
                enabled = coins >= cost && level < maxLevel,
                label = if (level >= maxLevel) "MAX" else "$cost",
                testTag = testTag,
                onClick = onBuy,
            )
        }
    }
}

@Composable
private fun PowerUpCard(
    title: String,
    subtitle: String,
    badge: String,
    owned: Int,
    cost: Int,
    coins: Int,
    icon: ImageVector,
    testTag: String,
    onBuy: () -> Unit,
) {
    val mono = rememberMonoPalette()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(mono.pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = mono.ink, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(shape = RoundedCornerShape(50), color = mono.pill) {
                        Text(
                            text = "x$owned",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                            color = mono.ink,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                    color = mono.muted,
                )
            }
            CoinBuyButton(
                cost = cost,
                enabled = coins >= cost && owned < 99,
                label = "$cost",
                testTag = testTag,
                onClick = onBuy,
            )
        }
    }
}

@Composable
private fun CoinBuyButton(
    cost: Int,
    enabled: Boolean,
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val mono = rememberMonoPalette()
    Surface(
        shape = RoundedCornerShape(50),
        color = if (enabled) mono.accentBg else mono.pill,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_dream_coin),
                contentDescription = "Dream Coin",
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = if (enabled) mono.accentFg else mono.muted,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun DreamGuardLeaderboardTab(
    directory: List<ArenaDirectoryMember>,
    cosmetics: List<ArenaCosmeticItem>,
    myUid: String?,
) {
    val mono = rememberMonoPalette()
    var sortBy by remember { mutableIntStateOf(0) } // 0 = Pure Sleep, 1 = Dream Coins

    val ranked = remember(directory, sortBy) {
        directory
            .filter { it.pureSleepMinutes > 0 || it.dreamCoins > 0 }
            .sortedWith(
                if (sortBy == 0) {
                    compareByDescending<ArenaDirectoryMember> { it.pureSleepMinutes }
                        .thenByDescending { it.guardianLevel }
                        .thenByDescending { it.dreamCoins }
                } else {
                    compareByDescending<ArenaDirectoryMember> { it.dreamCoins }
                        .thenByDescending { it.pureSleepMinutes }
                },
            )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Pure Sleep", "Dream Coins").forEachIndexed { idx, label ->
                val active = sortBy == idx
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) mono.accentBg else mono.pill,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { sortBy = idx },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (active) mono.accentFg else mono.muted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        if (ranked.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = mono.muted,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = "No Dream Guardians yet",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    Text(
                        text = "Play a round of Dream Guard while signed in to claim the #1 spot on the live cloud leaderboard.",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                itemsIndexed(ranked, key = { _, m -> m.userId }) { idx, member ->
                    val isMe = member.userId == myUid
                    val rankColor = when (idx) {
                        0 -> Color(0xFFF59E0B)
                        1 -> Color(0xFF94A3B8)
                        2 -> Color(0xFFD97706)
                        else -> mono.muted
                    }
                    val deco = remember(member, cosmetics) {
                        CosmeticMediaSupport.resolveCosmeticSource(
                            member.avatarDecorationId,
                            member.avatarDecorationUrl,
                            cosmetics,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = mono.card,
                        border = BorderStroke(if (isMe) 1.5.dp else 1.dp, if (isMe) mono.ink else mono.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = rankColor,
                                modifier = Modifier.width(32.dp),
                            )
                            ArenaAvatar(
                                displayName = member.displayName,
                                avatarBase64 = member.avatarBase64,
                                isPro = member.isPro,
                                decorationUrl = deco,
                                size = 44.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMe) "${member.displayName} (You)" else member.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Lv.${member.guardianLevel} • ${guardianRankTitle(member.guardianLevel)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mono.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (sortBy != 0) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_dream_coin),
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = if (sortBy == 0) "${member.pureSleepMinutes}m" else "${member.dreamCoins}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                    )
                                }
                                Text(
                                    text = if (sortBy == 0) "Pure Sleep" else "Coins",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.muted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DreamGuardResultDialog(
    victory: Boolean,
    minutesSlept: Int,
    coinsEarned: Int,
    dawnBonusCoins: Int,
    monstersCleared: Int,
    orbsCollected: Int,
    onPlayAgain: () -> Unit,
    onOpenUpgrades: () -> Unit,
    onDismiss: () -> Unit,
) {
    val mono = rememberMonoPalette()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(mono.pill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (victory) Icons.Rounded.WbSunny else Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = mono.ink,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Text(
                    text = if (victory) "Golden Dawn Victory!" else "Restful Intermission",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (victory) {
                        "Your sanctuary stayed peaceful all night! Dawn Chest bonus unlocked."
                    } else {
                        "The nightmares woke you early — all earned sleep & coins were saved."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                    textAlign = TextAlign.Center,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = mono.pill,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ResultStatRow("Pure Sleep Earned", "+${minutesSlept}m")
                        ResultStatRow("Dream Coins", "+${coinsEarned + dawnBonusCoins}" + if (dawnBonusCoins > 0) " (incl. +$dawnBonusCoins Dawn)" else "")
                        ResultStatRow("Monsters Calmed", "$monstersCleared")
                        ResultStatRow("Dream Orbs Caught", "$orbsCollected")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = mono.pill,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenUpgrades),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Shop",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                                maxLines = 1,
                            )
                        }
                    }
                    Button(
                        onClick = onPlayAgain,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = mono.accentBg,
                            contentColor = mono.accentFg,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = "Sleep Again",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
