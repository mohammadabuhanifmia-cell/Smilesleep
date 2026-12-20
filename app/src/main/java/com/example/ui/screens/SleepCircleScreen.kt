package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SLEEP_AVATAR_STYLES
import com.example.data.SleepCheer
import com.example.data.SleepCircleMember
import com.example.data.sleepLevelProgress
import com.example.data.sleepLevelTitle
import com.example.data.sleepXpIntoLevel
import com.example.ui.theme.SmileTheme
import java.util.Calendar

private data class AvatarVisual(
    val icon: ImageVector,
    val label: String,
    val bg: Color,
    val fg: Color,
)

private fun avatarVisualFor(style: String): AvatarVisual = when (style) {
    "star" -> AvatarVisual(Icons.Rounded.Star, "Star", Color(0xFFFFF4D9), Color(0xFFD98A00))
    "cloud" -> AvatarVisual(Icons.Rounded.CloudQueue, "Cloud", Color(0xFFE7F2FF), Color(0xFF1976D2))
    "wave" -> AvatarVisual(Icons.Rounded.Waves, "Wave", Color(0xFFE1F7F4), Color(0xFF00897B))
    "lantern" -> AvatarVisual(Icons.Rounded.Lightbulb, "Lantern", Color(0xFFFFEBEE), Color(0xFFD84315))
    "owl" -> AvatarVisual(Icons.Rounded.NightsStay, "Owl", Color(0xFFEDE7F6), Color(0xFF5E35B1))
    else -> AvatarVisual(Icons.Rounded.Bedtime, "Moon", Color(0xFFE3EDFF), Color(0xFF145CA8))
}

private fun todayEpochDay(): Long {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.YEAR).toLong() * 1000L + cal.get(Calendar.DAY_OF_YEAR).toLong()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepCircleScreen(
    isSignedIn: Boolean,
    currentUserUid: String?,
    members: List<SleepCircleMember>,
    myCheers: List<SleepCheer>,
    lastDailyCheckInDay: Long,
    isBusy: Boolean,
    errorMessage: String?,
    onSignInClick: () -> Unit,
    onJoinCircle: (avatarStyle: String, statusNote: String) -> Unit,
    onDailyCheckIn: () -> Unit,
    onUpdateProfile: (avatarStyle: String, statusNote: String) -> Unit,
    onSendCheer: (SleepCircleMember, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val context = LocalContext.current

    val myMember = remember(members, currentUserUid) {
        if (currentUserUid == null) null else members.firstOrNull { it.userId == currentUserUid }
    }
    val myRank = remember(members, currentUserUid) {
        val idx = if (currentUserUid == null) -1 else members.indexOfFirst { it.userId == currentUserUid }
        if (idx >= 0) idx + 1 else 0
    }
    val checkedInToday = lastDailyCheckInDay == todayEpochDay()

    var showEditDialog by remember { mutableStateOf(false) }
    var draftAvatar by remember(myMember?.avatarStyle) { mutableStateOf(myMember?.avatarStyle ?: "moon") }
    var draftNote by remember(myMember?.statusNote) { mutableStateOf(myMember?.statusNote ?: "Ready for deep sleep") }

    val shareApp: () -> Unit = {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Join me on Smilesleep Sleep Circle!")
            putExtra(
                Intent.EXTRA_TEXT,
                "Join me in Smilesleep — calming sleep sounds, Nightly Reads, smart alarms, and our real Sleep Circle XP leaderboard! Let's sleep better together.",
            )
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Invite friends to Smilesleep"))
        }
    }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Dreamy Illustrated Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sleep_circle_hero),
                        contentDescription = "Sleep Circle twilight lantern illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x45091933),
                                        Color(0xCC091933),
                                    ),
                                ),
                            ),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.35f),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onDismiss() }
                                .testTag("sleep_circle_back_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { shareApp() }
                                .testTag("sleep_circle_share_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share app",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Invite",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFFFD54F).copy(alpha = 0.92f),
                        ) {
                            Text(
                                text = if (members.isEmpty()) "REAL COMMUNITY • BE FIRST" else "${members.size} REAL SLEEPER${if (members.size == 1) "" else "S"}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                ),
                                color = Color(0xFF3E2723),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Sleep Circle",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            ),
                        )
                        Text(
                            text = "Earn XP, keep streaks & climb the live leaderboard",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.92f),
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = smile.alertBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = smile.alertText,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }

            // Guest Sign-In Gate
            if (!isSignedIn) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        shadowElevation = if (smile.isNight) 0.dp else 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(smile.blueSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Join Real Sleepers Worldwide",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Sign in with Google to earn XP from every sleep session, climb the live leaderboard, send Good Night cheers, and unlock crown alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(16.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFDADCE0)),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSignInClick() }
                                    .testTag("circle_google_signin_button"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    GoogleLogoIcon(size = 20.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Continue with Google",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFF1F1F1F),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = shareApp,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Share Smilesleep App", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            } else if (myMember == null) {
                // Signed in, not yet joined -> Pick Avatar + Join (+20 XP)
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.5.dp, primary.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Choose Your Night Emblem",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Join the live leaderboard with real people. Zero bots, zero fake profiles — earn +20 XP right away!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SLEEP_AVATAR_STYLES.forEach { style ->
                                    val visual = avatarVisualFor(style)
                                    val selected = draftAvatar == style
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) primary.copy(alpha = 0.14f) else smile.mutedPill,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) primary else smile.divider,
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { draftAvatar = style },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(visual.icon, contentDescription = visual.label, tint = visual.fg, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = visual.label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = draftNote,
                                onValueChange = { draftNote = it.take(100) },
                                label = { Text("Your nightly vibe") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = { onJoinCircle(draftAvatar, draftNote) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("join_sleep_circle_button"),
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(20.dp))
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Join Sleep Circle (+20 XP)", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            } else {
                // Joined! Show Personal XP Card
                item {
                    val progressTarget = sleepLevelProgress(myMember.xp)
                    val animatedProgress by animateFloatAsState(
                        targetValue = progressTarget,
                        animationSpec = tween(700),
                        label = "xp_progress",
                    )
                    val avatarVis = avatarVisualFor(myMember.avatarStyle)

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = if (myRank == 1) Color(0xFFFFC107) else primary.copy(alpha = 0.28f),
                        ),
                        shadowElevation = if (smile.isNight) 0.dp else 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (myRank == 1 && members.size >= 2) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_rank_crown),
                                        contentDescription = "First place crown illustration",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.horizontalGradient(listOf(Color(0xBB10203A), Color(0x3310203A)))),
                                    )
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(30.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "You're #1 on the Leaderboard!",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                            )
                                            Text(
                                                text = "Crown holder across ${members.size} real sleepers",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.9f),
                                            )
                                        }
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(avatarVis.bg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(avatarVis.icon, contentDescription = avatarVis.label, tint = avatarVis.fg, modifier = Modifier.size(28.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = myMember.displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Lv.${myMember.level} ${sleepLevelTitle(myMember.level)} • Rank #$myRank",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "\"${myMember.statusNote}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = smile.mutedPill,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            draftAvatar = myMember.avatarStyle
                                            draftNote = myMember.statusNote
                                            showEditDialog = true
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = primary, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${myMember.xp} XP total",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${sleepXpIntoLevel(myMember.xp)} / 100 to Lv.${myMember.level + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    color = if (myRank == 1) Color(0xFFFFB300) else primary,
                                    trackColor = smile.blueSoft,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(9.dp)
                                        .clip(RoundedCornerShape(50)),
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StatMiniPill(Icons.Rounded.LocalFireDepartment, "${myMember.streakDays}d streak", smile.amberSoft, smile.amberIcon)
                                StatMiniPill(Icons.Rounded.Bedtime, "${myMember.sessionsCompleted} nights", smile.blueSoft, primary)
                                StatMiniPill(Icons.Rounded.WbTwilight, "${myMember.totalMinutes} min", smile.successSoft, smile.successIcon)
                            }

                            Button(
                                onClick = onDailyCheckIn,
                                enabled = !checkedInToday && !isBusy,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (checkedInToday) smile.successIcon else primary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("circle_checkin_button"),
                            ) {
                                Icon(
                                    imageVector = if (checkedInToday) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (checkedInToday) "Checked in today (+15 XP)" else "Daily Check-In (+15 XP)",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            // How to Earn XP Strip
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.mutedPill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "How to earn XP",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            XpHintPill("Complete Sleep +25")
                            XpHintPill("Daily Check-In +15")
                            XpHintPill("Suggest Music +15")
                            XpHintPill("Read Nightly +10")
                            XpHintPill("Send Cheer +5")
                        }
                    }
                }
            }

            // Real Cheers Inbox
            if (myCheers.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Sweet Dreams Cheers (${myCheers.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        myCheers.take(5).forEach { cheer ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = smile.cardSurface,
                                border = BorderStroke(1.dp, smile.divider),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(smile.coralSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = smile.coralIcon, modifier = Modifier.size(19.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cheer.senderName,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = cheer.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Leaderboard Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Live Leaderboard",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "100% real users",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = smile.successIcon,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            // Honest empty / pioneer state when 0 or 1 real users have joined
            if (members.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = smile.amberIcon, modifier = Modifier.size(42.dp))
                            Text(
                                text = "Nobody in the Circle Yet",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "No fake users here — only real people. Join first to claim the #1 spot and share Smilesleep with friends!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            OutlinedButton(onClick = shareApp, shape = RoundedCornerShape(50)) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share App Link", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            } else {
                // Top Podium (when at least 2 real users joined)
                if (members.size >= 2) {
                    item {
                        TopPodiumRow(
                            topMembers = members.take(3),
                            currentUserUid = currentUserUid,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                itemsIndexed(members, key = { _, m -> m.userId }) { index, member ->
                    val rank = index + 1
                    val isMe = member.userId == currentUserUid
                    LeaderboardMemberRow(
                        rank = rank,
                        member = member,
                        isMe = isMe,
                        canCheer = isSignedIn && !isMe,
                        onCheer = { onSendCheer(member, "Sweet dreams tonight!") },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                if (members.size == 1) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = smile.blueSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "You're the pioneer of Sleep Circle!",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = primary,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Share Smilesleep with friends so real sleepers appear here and you can cheer each other every night.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Button(onClick = shareApp, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Invite Friends", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Update Your Circle Card") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SLEEP_AVATAR_STYLES.forEach { style ->
                            val visual = avatarVisualFor(style)
                            val selected = draftAvatar == style
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) primary.copy(alpha = 0.16f) else smile.mutedPill,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else smile.divider),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { draftAvatar = style },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(visual.icon, contentDescription = visual.label, tint = visual.fg, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(visual.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = draftNote,
                        onValueChange = { draftNote = it.take(100) },
                        label = { Text("Nightly status note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(draftAvatar, draftNote)
                        showEditDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun StatMiniPill(icon: ImageVector, label: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun XpHintPill(label: String) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun TopPodiumRow(
    topMembers: List<SleepCircleMember>,
    currentUserUid: String?,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        topMembers.getOrNull(1)?.let { m ->
            PodiumCard(2, m, m.userId == currentUserUid, 118.dp, Color(0xFFB0BEC5), Modifier.weight(1f))
        }
        topMembers.getOrNull(0)?.let { m ->
            PodiumCard(1, m, m.userId == currentUserUid, 138.dp, Color(0xFFFFC107), Modifier.weight(1.1f))
        }
        topMembers.getOrNull(2)?.let { m ->
            PodiumCard(3, m, m.userId == currentUserUid, 108.dp, Color(0xFFD7905D), Modifier.weight(1f))
        }
    }
}

@Composable
private fun PodiumCard(
    rank: Int,
    member: SleepCircleMember,
    isMe: Boolean,
    height: androidx.compose.ui.unit.Dp,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val avatar = avatarVisualFor(member.avatarStyle)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = smile.cardSurface,
        border = BorderStroke(if (rank == 1 || isMe) 2.dp else 1.dp, accent.copy(alpha = if (rank == 1) 0.9f else 0.5f)),
        shadowElevation = if (rank == 1 && !smile.isNight) 6.dp else 2.dp,
        modifier = modifier.height(height),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(shape = RoundedCornerShape(50), color = accent.copy(alpha = 0.2f)) {
                Text(
                    text = if (rank == 1) "👑 #1" else "#$rank",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (rank == 1) Color(0xFF9C6B00) else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(if (rank == 1) 46.dp else 38.dp)
                    .clip(CircleShape)
                    .background(avatar.bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(avatar.icon, contentDescription = null, tint = avatar.fg, modifier = Modifier.size(if (rank == 1) 24.dp else 20.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = member.displayName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${member.xp} XP",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun LeaderboardMemberRow(
    rank: Int,
    member: SleepCircleMember,
    isMe: Boolean,
    canCheer: Boolean,
    onCheer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val avatar = avatarVisualFor(member.avatarStyle)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isMe) smile.blueSoft else smile.cardSurface,
        border = BorderStroke(if (isMe) 1.5.dp else 1.dp, if (isMe) primary.copy(alpha = 0.45f) else smile.divider),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (rank == 1) Color(0xFFD98A00) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(30.dp),
                maxLines = 1,
                softWrap = false,
            )
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(avatar.bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(avatar.icon, contentDescription = null, tint = avatar.fg, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = member.displayName + if (isMe) " (You)" else "",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(shape = RoundedCornerShape(50), color = primary.copy(alpha = 0.14f)) {
                        Text(
                            text = "Lv.${member.level}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    text = member.statusNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${member.xp} XP • ${member.streakDays}d streak • ${member.totalMinutes} min",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (canCheer) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = smile.coralSoft,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onCheer() }
                        .testTag("cheer_member_${member.userId}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Send sweet dreams cheer",
                            tint = smile.coralIcon,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
