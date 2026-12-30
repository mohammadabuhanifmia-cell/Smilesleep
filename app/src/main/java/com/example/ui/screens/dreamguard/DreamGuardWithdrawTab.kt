package com.example.ui.screens.dreamguard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DreamGuardStats
import com.example.data.WalletCard
import com.example.ui.components.MonoPalette
import com.example.ui.components.PaymentVerificationModal
import com.example.ui.components.PaymentVerificationPhase
import com.example.ui.components.rememberMonoPalette
import com.example.util.SperxPricingHelper

@Composable
fun DreamGuardWithdrawTab(
    stats: DreamGuardStats,
    isSignedIn: Boolean,
    walletCard: WalletCard?,
    onOpenWallet: () -> Unit,
    onWithdrawToSperx: (mode: String, requestedUnits: Int, onResult: (Boolean, String) -> Unit) -> Unit,
) {
    val mono = rememberMonoPalette()
    val maxSleepUnits = (stats.pureSleepMinutes / 2).coerceAtLeast(0)
    val maxCoinPacks = (stats.dreamCoins / 300).coerceAtLeast(0)

    var sleepUnits by remember(maxSleepUnits) {
        mutableIntStateOf(if (maxSleepUnits > 0) 1 else 0)
    }
    var coinPacks by remember(maxCoinPacks) {
        mutableIntStateOf(if (maxCoinPacks > 0) 1 else 0)
    }

    var verifyPhase by remember { mutableStateOf(PaymentVerificationPhase.IDLE) }
    var verifyResultMsg by remember { mutableStateOf<String?>(null) }
    var lastMode by remember { mutableStateOf<String?>(null) }
    var lastUnits by remember { mutableIntStateOf(0) }

    fun triggerWithdraw(mode: String, units: Int) {
        if (units <= 0) return
        lastMode = mode
        lastUnits = units
        verifyResultMsg = null
        verifyPhase = PaymentVerificationPhase.VERIFYING
        onWithdrawToSperx(mode, units) { ok, msg ->
            verifyResultMsg = msg
            verifyPhase = if (ok) PaymentVerificationPhase.SUCCESS else PaymentVerificationPhase.ERROR
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Connected Smilesleep Card Balance Banner
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = mono.pill,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_sperx_coin),
                                contentDescription = "Sperx balance",
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (walletCard != null) {
                                "Smilesleep •••• ${walletCard.last4}"
                            } else {
                                "Smilesleep Card"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = when {
                                !isSignedIn -> "Sign in with Google to withdraw rewards"
                                walletCard == null -> "Create your digital card first to receive Sperx"
                                else -> "Balance: ${SperxPricingHelper.formatSperx(walletCard.sperxBalance)} Sperx"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                            maxLines = 2,
                        )
                    }
                    if (walletCard == null || !isSignedIn) {
                        OutlinedButton(
                            onClick = onOpenWallet,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, mono.ink),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dg_withdraw_open_wallet_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = mono.ink,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Setup",
                                color = mono.ink,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = mono.pill,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenWallet)
                                .testTag("dg_withdraw_view_card_btn"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "View Card",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pure Sleep -> Sperx Card (2 min = 1 Sperx)
        item {
            WithdrawConversionCard(
                mono = mono,
                title = "Pure Sleep to Sperx",
                rateBadge = "2 min Pure Sleep = 1 Sperx",
                availableText = "Available: ${stats.pureSleepMinutes}m Pure Sleep (up to $maxSleepUnits Sperx)",
                spendLabel = "${sleepUnits * 2}m Pure Sleep",
                receiveLabel = "+$sleepUnits Sperx",
                unitDisplay = "$sleepUnits SPX",
                maxUnits = maxSleepUnits,
                currentUnits = sleepUnits,
                presets = listOf(1, 5, 10),
                presetMultiplier = 1,
                iconContent = {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = mono.ink,
                        modifier = Modifier.size(22.dp),
                    )
                },
                canSubmit = isSignedIn && walletCard != null && sleepUnits in 1..maxSleepUnits,
                buttonTestTag = "dg_withdraw_sleep_btn",
                onSelectUnits = { sleepUnits = it.coerceIn(0, maxSleepUnits) },
                onSubmit = { triggerWithdraw("pure_sleep", sleepUnits) },
            )
        }

        // Dream Coins -> Sperx Card (300 Coins = 10 Sperx)
        item {
            WithdrawConversionCard(
                mono = mono,
                title = "Dream Coins to Sperx",
                rateBadge = "300 Dream Coins = 10 Sperx",
                availableText = "Available: ${stats.dreamCoins} Dream Coins (up to ${maxCoinPacks * 10} Sperx)",
                spendLabel = "${coinPacks * 300} Dream Coins",
                receiveLabel = "+${coinPacks * 10} Sperx",
                unitDisplay = "${coinPacks * 10} SPX",
                maxUnits = maxCoinPacks,
                currentUnits = coinPacks,
                presets = listOf(1, 2, 5),
                presetMultiplier = 10,
                iconContent = {
                    Image(
                        painter = painterResource(id = R.drawable.ic_dream_coin),
                        contentDescription = "Dream Coin",
                        modifier = Modifier.size(24.dp),
                    )
                },
                canSubmit = isSignedIn && walletCard != null && coinPacks in 1..maxCoinPacks,
                buttonTestTag = "dg_withdraw_coins_btn",
                onSelectUnits = { coinPacks = it.coerceIn(0, maxCoinPacks) },
                onSubmit = { triggerWithdraw("dream_coins", coinPacks) },
            )
        }

        item { Spacer(modifier = Modifier.height(18.dp)) }
    }

    PaymentVerificationModal(
        phase = verifyPhase,
        title = "Transferring to Smilesleep Card",
        subtitle = "Verifying your Dream Guard balance and crediting Sperx securely.",
        successTitle = "Sperx Credited",
        successSubtitle = verifyResultMsg ?: "Your Sperx reward has been added to your digital card.",
        errorMessage = verifyResultMsg,
        primaryButtonText = "Done",
        onDismiss = { verifyPhase = PaymentVerificationPhase.IDLE },
        onRetry = lastMode?.let { mode ->
            if (lastUnits > 0) {
                { triggerWithdraw(mode, lastUnits) }
            } else {
                null
            }
        },
    )
}

@Composable
private fun WithdrawConversionCard(
    mono: MonoPalette,
    title: String,
    rateBadge: String,
    availableText: String,
    spendLabel: String,
    receiveLabel: String,
    unitDisplay: String,
    maxUnits: Int,
    currentUnits: Int,
    presets: List<Int>,
    presetMultiplier: Int,
    iconContent: @Composable () -> Unit,
    canSubmit: Boolean,
    buttonTestTag: String,
    onSelectUnits: (Int) -> Unit,
    onSubmit: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = mono.pill,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) { iconContent() }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                    Surface(
                        shape = CircleShape,
                        color = mono.pill,
                    ) {
                        Text(
                            text = rateBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                            color = mono.ink,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Text(
                text = availableText,
                style = MaterialTheme.typography.bodySmall,
                color = mono.muted,
            )

            HorizontalDivider(color = mono.divider)

            // Amount Stepper + Full-Width Preset Pills on 2 clean rows so MAX never wraps
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        enabled = currentUnits > 1,
                        onClick = { onSelectUnits((currentUnits - 1).coerceAtLeast(1)) },
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = mono.pill,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Decrease withdraw amount",
                                    tint = if (currentUnits > 1) mono.ink else mono.muted.copy(alpha = 0.45f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = if (maxUnits == 0) "0 SPX" else unitDisplay,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = mono.ink,
                        maxLines = 1,
                        softWrap = false,
                    )

                    IconButton(
                        enabled = currentUnits < maxUnits,
                        onClick = { onSelectUnits((currentUnits + 1).coerceAtMost(maxUnits)) },
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = mono.pill,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Increase withdraw amount",
                                    tint = if (currentUnits < maxUnits) mono.ink else mono.muted.copy(alpha = 0.45f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presets.forEach { units ->
                        val enabled = maxUnits >= units
                        val selected = currentUnits == units && maxUnits > 0
                        Surface(
                            shape = CircleShape,
                            color = if (selected) mono.accentBg else mono.pill,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable(enabled = enabled) { onSelectUnits(units) },
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${units * presetMultiplier}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        selected -> mono.accentFg
                                        enabled -> mono.ink
                                        else -> mono.muted.copy(alpha = 0.45f)
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (currentUnits == maxUnits && maxUnits > 0) mono.accentBg else mono.pill,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = maxUnits > 0) { onSelectUnits(maxUnits) },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "MAX",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = when {
                                    currentUnits == maxUnits && maxUnits > 0 -> mono.accentFg
                                    maxUnits > 0 -> mono.ink
                                    else -> mono.muted.copy(alpha = 0.45f)
                                },
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            // Summary strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = mono.pill,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (currentUnits > 0) spendLabel else "Not enough balance",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = mono.muted,
                    )
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = mono.muted,
                        modifier = Modifier.size(16.dp),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_sperx_coin),
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (currentUnits > 0) receiveLabel else "0 Sperx",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                    }
                }
            }

            Button(
                onClick = onSubmit,
                enabled = canSubmit,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = mono.accentBg,
                    contentColor = mono.accentFg,
                    disabledContainerColor = mono.pill,
                    disabledContentColor = mono.muted,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(buttonTestTag),
            ) {
                Text(
                    text = if (maxUnits <= 0) "Earn More to Withdraw" else "Withdraw $receiveLabel to Card",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
