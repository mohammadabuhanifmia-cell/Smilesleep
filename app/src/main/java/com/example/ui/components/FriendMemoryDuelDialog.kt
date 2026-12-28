package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.FriendMemoryDuel
import com.example.ui.screens.dreamguard.FlipMatchTile
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.delay

@Composable
fun FriendDuelInviteConfirmDialog(
    friendName: String,
    onConfirmSend: () -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = smile.cardSurface,
            border = BorderStroke(1.dp, smile.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.blueSoft,
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Text(
                    text = "Play Memory Duel?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Send a live turn-based challenge to $friendName. They will receive a reminder in chat to jump in and battle you!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text("Cancel") }
                    Button(
                        onClick = onConfirmSend,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = primary),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("friend_duel_confirm_send"),
                    ) {
                        Text("Invite & Remind", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
fun FriendMemoryDuelOverlay(
    duel: FriendMemoryDuel,
    myUid: String,
    onAcceptInvite: () -> Unit,
    onDeclineInvite: () -> Unit,
    onCancelDuel: () -> Unit = onDeclineInvite,
    onPresenceHeartbeat: (Boolean) -> Unit = {},
    onRemindOpponent: () -> Unit = {},
    onEndGameAsDraw: () -> Unit = {},
    onFlipCard: (Int) -> Unit,
    onResolvePair: () -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val haptics = LocalHapticFeedback.current

    val isHost = duel.hostUid == myUid
    val myName = if (isHost) duel.hostName else duel.guestName
    val foeName = if (isHost) duel.guestName else duel.hostName
    val foeUid = if (isHost) duel.guestUid else duel.hostUid
    val myScore = if (isHost) duel.hostScore else duel.guestScore
    val foeScore = if (isHost) duel.guestScore else duel.hostScore
    val isMyTurn = duel.turnUid == myUid
    var resolving by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(duel.id, duel.status) {
        if (duel.status == "invited" || duel.status == "playing") {
            while (true) {
                nowMs = System.currentTimeMillis()
                onPresenceHeartbeat(true)
                delay(3_000L)
            }
        }
    }

    LaunchedEffect(duel.id) {
        while (true) {
            delay(2_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    DisposableEffect(duel.id) {
        onDispose {
            onPresenceHeartbeat(false)
        }
    }

    val peerActiveAtMs = if (isHost) duel.guestActiveAtMs else duel.hostActiveAtMs
    val isOpponentActive = peerActiveAtMs > 0L && (nowMs - peerActiveAtMs) in -30_000L..8_000L
    val recentlyReminded = duel.remindedUid == foeUid && duel.remindedAtMs > 0L && (nowMs - duel.remindedAtMs) in -30_000L..10_000L

    // Turn owner resolves the pair after both players have time to see the 2nd card
    LaunchedEffect(duel.flippedIndices, duel.turnUid, duel.status) {
        if (duel.status == "playing" && duel.turnUid == myUid && duel.flippedIndices.size == 2 && !resolving) {
            resolving = true
            delay(800L)
            onResolvePair()
            resolving = false
        }
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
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
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to chat")
                    }
                    Text(
                        text = "Live Duel • $foeName",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close duel")
                    }
                }

                when (duel.status) {
                    "invited" -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = smile.cardSurface,
                                border = BorderStroke(1.2.dp, primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isHost) Icons.Rounded.HourglassTop else Icons.Rounded.SportsEsports,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(48.dp),
                                    )
                                    Text(
                                        text = if (isHost) "Waiting for $foeName…" else "$foeName challenged you!",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = if (isHost) {
                                            "We reminded $foeName in chat. As soon as they confirm, the live turn-based duel begins automatically!"
                                        } else {
                                            "Accept to start a live turn-based Memory Duel. Winner earns +45 Coins & +4m Pure Sleep!"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    if (!isHost) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    onDeclineInvite()
                                                    onDismiss()
                                                },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.weight(1f).height(48.dp),
                                            ) { Text("Decline") }
                                            Button(
                                                onClick = onAcceptInvite,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.weight(1.3f).height(48.dp).testTag("friend_duel_accept_btn"),
                                            ) { Text("Play Live", fontWeight = FontWeight.Bold) }
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isOpponentActive) Color(0xFF16A34A).copy(alpha = 0.14f) else smile.mutedPill,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isOpponentActive) Color(0xFF16A34A) else Color(0xFF94A3B8)),
                                                )
                                                Text(
                                                    text = if (isOpponentActive) "$foeName is active in game" else "$foeName is inactive",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isOpponentActive) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        if (!isOpponentActive) {
                                            OutlinedButton(
                                                onClick = onRemindOpponent,
                                                enabled = !recentlyReminded,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("friend_duel_remind_btn"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.NotificationsActive,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = if (recentlyReminded) "Reminded ✓" else "Remind $foeName",
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    onCancelDuel()
                                                    onDismiss()
                                                },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                                                border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.55f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("friend_duel_cancel_btn"),
                                            ) { Text("Cancel & Close", maxLines = 1, softWrap = false) }
                                            Button(
                                                onClick = onDismiss,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.weight(1f).height(48.dp),
                                            ) { Text("Wait in Chat", maxLines = 1, softWrap = false) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "declined" -> {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            Surface(shape = RoundedCornerShape(24.dp), color = smile.cardSurface, border = BorderStroke(1.dp, smile.divider)) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text("$foeName declined this duel.", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Button(onClick = onDismiss, shape = RoundedCornerShape(50)) { Text("Back to Chat") }
                                }
                            }
                        }
                    }

                    "finished" -> {
                        val isDraw = duel.winnerUid == "draw"
                        val iWon = duel.winnerUid == myUid
                        val accent = when {
                            iWon -> Color(0xFF16A34A)
                            isDraw -> Color(0xFFD97706)
                            else -> Color(0xFFDC2626)
                        }
                        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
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
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = accent, modifier = Modifier.size(52.dp))
                                    Text(
                                        text = when {
                                            iWon -> "You Defeated $foeName!"
                                            isDraw -> "Match Ended in a Draw!"
                                            else -> "$foeName Won!"
                                        },
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "$myName $myScore  –  $foeScore $foeName",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = accent,
                                    )
                                    Text(
                                        text = when {
                                            iWon -> "+45 Coins • +4m Pure Sleep awarded!"
                                            isDraw -> "Fair draw — no points deducted."
                                            else -> "-2m Pure Sleep. Rematch in chat anytime!"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    Button(onClick = onDismiss, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) {
                                        Text("Back to Chat", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // LIVE PLAYING SCOREBOARD
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(
                                1.5.dp,
                                if (isMyTurn) Color(0xFF16A34A) else Color(0xFFD97706),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text("YOU", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF16A34A))
                                    Text("$myScore", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFF16A34A))
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isMyTurn) Color(0xFF16A34A).copy(alpha = 0.16f) else Color(0xFFD97706).copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = if (isMyTurn) "YOUR TURN" else "${foeName.uppercase()}'S TURN",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp),
                                        color = if (isMyTurn) Color(0xFF16A34A) else Color(0xFFD97706),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(foeName.take(10).uppercase(), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFDC2626))
                                    Text("$foeScore", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFFDC2626))
                                }
                            }
                        }

                        // Opponent Live Active Status + Remind Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isOpponentActive) Color(0xFF16A34A).copy(alpha = 0.14f) else smile.mutedPill,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (isOpponentActive) Color(0xFF16A34A) else Color(0xFFD97706)),
                                    )
                                    Text(
                                        text = if (isOpponentActive) "$foeName • Active" else "$foeName • Inactive",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isOpponentActive) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (!isOpponentActive) {
                                OutlinedButton(
                                    onClick = onRemindOpponent,
                                    enabled = !recentlyReminded,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.height(48.dp).testTag("friend_duel_remind_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (recentlyReminded) "Reminded ✓" else "Remind",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        // Live Synced 4x4 3D Flip Board
                        Column(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (row in 0 until 4) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    for (col in 0 until 4) {
                                        val idx = row * 4 + col
                                        val shapeId = duel.shapes.getOrElse(idx) { idx / 2 }
                                        val ownerUid = duel.matchedByUid.getOrElse(idx) { "" }
                                        val isMatched = ownerUid.isNotBlank()
                                        val isFlipped = idx in duel.flippedIndices
                                        FlipMatchTile(
                                            shapeId = shapeId,
                                            isFlipped = isFlipped,
                                            isMatched = isMatched,
                                            matchedByMe = if (isMatched) ownerUid == myUid else null,
                                            enabled = isMyTurn && duel.flippedIndices.size < 2 && !isMatched && !isFlipped && !resolving,
                                            testTag = "friend_duel_card_$idx",
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onFlipCard(idx)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onEndGameAsDraw,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD97706)),
                            border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("friend_duel_end_game_btn"),
                        ) {
                            Text("End Game", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}
