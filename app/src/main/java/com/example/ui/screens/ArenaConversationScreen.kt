package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ARENA_REACTIONS
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaMessage
import com.example.data.ArenaUserProfile
import com.example.data.ArenaWallpaperStyle
import com.example.data.isRegionalLoungeChatId
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.ArenaDoodleWallpaperCanvas
import com.example.ui.components.ArenaMessageActionSheet
import com.example.ui.components.ArenaMessageStatusTicks
import com.example.ui.components.ArenaNameplateBanner
import com.example.ui.components.ArenaProBadgePill
import com.example.ui.components.ArenaWallpaperPickerDialog
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.theme.SmileTheme
import com.example.util.SubscriptionPricingHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArenaConversationScreen(
    chatId: String,
    roomTitle: String,
    peerProfile: ArenaUserProfile?,
    myUid: String,
    messages: List<ArenaMessage>,
    wallpaperId: String,
    isProActive: Boolean,
    isOnline: Boolean,
    isPeerProfileLoading: Boolean = false,
    cosmetics: List<ArenaCosmeticItem> = emptyList(),
    arenaDirectory: List<ArenaDirectoryMember> = emptyList(),
    activeLoungeCountryCode: String = "BD",
    onOpenSwitchRegion: () -> Unit = {},
    onBack: () -> Unit,
    onOpenPeerProfile: (String) -> Unit,
    onSendText: (text: String, replyTo: ArenaMessage?) -> Unit,
    onSendChallenge: (title: String, reward: String) -> Unit = { _, _ -> },
    onEditMessage: (messageId: String, newText: String) -> Unit,
    onToggleReaction: (ArenaMessage, String) -> Unit,
    onDeleteForMe: (messageId: String) -> Unit,
    onDeleteForEveryone: (messageId: String) -> Unit,
    onAcceptChallenge: (ArenaMessage) -> Unit,
    onCompleteChallenge: (ArenaMessage) -> Unit,
    onSelectWallpaper: (ArenaWallpaperStyle) -> Unit,
    onCopyFeedback: (String) -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val wallpaper = remember(wallpaperId) { ArenaWallpaperStyle.byId(wallpaperId) }
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ArenaMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ArenaMessage?>(null) }
    var actionTargetMsg by remember { mutableStateOf<ArenaMessage?>(null) }
    var showEmojiTray by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showLoungeSheet by remember { mutableStateOf(false) }

    val isGlobal = isRegionalLoungeChatId(chatId)
    val loungeCountryInfo = remember(activeLoungeCountryCode) {
        SubscriptionPricingHelper.pricingFor(activeLoungeCountryCode)
    }
    val loungeMembers = remember(arenaDirectory, activeLoungeCountryCode) {
        arenaDirectory.filter { it.countryCode.equals(activeLoungeCountryCode, ignoreCase = true) }
    }

    // Group messages with clean date separator headers
    val timelineItems = remember(messages) { buildTimelineEntries(messages) }

    LaunchedEffect(messages.size) {
        if (timelineItems.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(timelineItems.lastIndex) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .testTag("arena_conversation_screen"),
    ) {
        // Calm WhatsApp-style Top App Bar
        Surface(
            color = smile.cardSurface,
            shadowElevation = 2.dp,
            border = BorderStroke(0.5.dp, smile.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("arena_chat_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Chat Arena",
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            if (isGlobal) showLoungeSheet = true
                            else peerProfile?.userId?.let(onOpenPeerProfile)
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("arena_conversation_header"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isGlobal) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(smile.blueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = loungeCountryInfo.flagEmoji, fontSize = 20.sp)
                        }
                    } else if (isPeerProfileLoading && peerProfile == null) {
                        ShimmerSkeletonBox(
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                        )
                    } else {
                        ArenaAvatar(
                            displayName = roomTitle,
                            avatarBase64 = peerProfile?.avatarBase64,
                            isPro = peerProfile?.isPro == true,
                            ringStyleId = peerProfile?.proRingStyle ?: "classic",
                            animStyleId = peerProfile?.proAnimStyle ?: "none",
                            decorationUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                id = peerProfile?.avatarDecorationId,
                                directUrl = peerProfile?.avatarDecorationUrl,
                                cosmetics = cosmetics,
                            ),
                            size = 42.dp,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (!isGlobal && isPeerProfileLoading && peerProfile == null) {
                            ShimmerSkeletonBox(
                                modifier = Modifier
                                    .width(132.dp)
                                    .height(16.dp),
                                shape = RoundedCornerShape(6.dp),
                            )
                            Spacer(Modifier.height(5.dp))
                            ShimmerSkeletonBox(
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(11.dp),
                                shape = RoundedCornerShape(5.dp),
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = roomTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (peerProfile?.isPro == true) {
                                    ArenaProBadgePill(compact = true)
                                }
                            }
                            val peerStatus = peerProfile?.activeStatus()
                            Text(
                                text = when {
                                    isGlobal -> "${loungeMembers.size} member${if (loungeMembers.size == 1) "" else "s"} • Tap for info & settings"
                                    peerStatus != null -> "${peerStatus.first.ifBlank { "💭" }} ${peerStatus.second}"
                                    peerProfile != null -> "@${peerProfile.handle} • Tap for profile & nickname"
                                    else -> "Private Smilesleep Chat"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { showWallpaperDialog = true },
                    modifier = Modifier.testTag("arena_wallpaper_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = "Chat wallpaper",
                        tint = primary,
                    )
                }
            }
        }

        // Chat Canvas with Doodle Wallpaper + Bubbles
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            ArenaDoodleWallpaperCanvas(wallpaper = wallpaper)

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "safe_space_notice") {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (smile.isNight) Color(0xCC1E293B) else Color(0xEBFDF4DC),
                            border = BorderStroke(0.5.dp, smile.divider),
                            modifier = Modifier.widthIn(max = 340.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = smile.amberIcon,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (isGlobal) {
                                        "Smilesleep Safe Lounge — Kind sleep support, dhikr, & healthy nightly challenges."
                                    } else {
                                        "Private Smilesleep Chat — Only you and $roomTitle can view these messages."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                items(
                    items = timelineItems,
                    key = { entry ->
                        when (entry) {
                            is ArenaTimelineItem.DateHeader -> "date_${entry.label}"
                            is ArenaTimelineItem.MsgItem -> entry.message.id
                        }
                    },
                ) { entry ->
                    when (entry) {
                        is ArenaTimelineItem.DateHeader -> {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (smile.isNight) Color(0xD91A2538) else Color(0xEFFFFFFF),
                                    shadowElevation = 1.dp,
                                ) {
                                    Text(
                                        text = entry.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                        is ArenaTimelineItem.MsgItem -> {
                            val msg = entry.message
                            val isOwn = msg.senderUid == myUid
                            ArenaMessageBubble(
                                message = msg,
                                isOwn = isOwn,
                                isGlobalRoom = isGlobal,
                                peerUid = peerProfile?.userId,
                                myUid = myUid,
                                onLongOrClick = { actionTargetMsg = msg },
                                onSenderClick = { onOpenPeerProfile(msg.senderUid) },
                                onAcceptChallenge = { onAcceptChallenge(msg) },
                                onCompleteChallenge = { onCompleteChallenge(msg) },
                            )
                        }
                    }
                }
            }
        }

        // Reply or Edit Context Banner above Composer
        if (replyingTo != null || editingMessage != null) {
            Surface(
                color = smile.cardSurface,
                border = BorderStroke(0.5.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(primary),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editingMessage != null) {
                                "Editing message"
                            } else {
                                "Replying to ${replyingTo?.senderName}"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = primary,
                        )
                        Text(
                            text = editingMessage?.text ?: replyingTo?.text.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            replyingTo = null
                            if (editingMessage != null) {
                                editingMessage = null
                                inputText = ""
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel")
                    }
                }
            }
        }

        // Quick Calm Emoji Strip
        if (showEmojiTray) {
            Surface(
                color = smile.cardSurface,
                border = BorderStroke(0.5.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    (ARENA_REACTIONS + listOf("✨", "🕌", "😴")).forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 22.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { inputText += emoji }
                                .padding(6.dp),
                        )
                    }
                }
            }
        }

        // WhatsApp-style Calm Rounded Composer Pill + Circular Send Button
        Surface(
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    shadowElevation = 2.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { showEmojiTray = !showEmojiTray }) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEmotions,
                                contentDescription = "Toggle emojis",
                                tint = if (showEmojiTray) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = "Message",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                maxLines = 5,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 10.dp)
                                    .testTag("arena_message_input"),
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = primary,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .clickable {
                            val clean = inputText.trim()
                            if (clean.isEmpty()) return@clickable
                            val editTarget = editingMessage
                            if (editTarget != null) {
                                onEditMessage(editTarget.id, clean)
                                editingMessage = null
                            } else {
                                onSendText(clean, replyingTo)
                                replyingTo = null
                            }
                            inputText = ""
                        }
                        .testTag("arena_send_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }

    actionTargetMsg?.let { target ->
        ArenaMessageActionSheet(
            message = target,
            isOwnMessage = target.senderUid == myUid,
            onReact = { emoji -> onToggleReaction(target, emoji) },
            onReply = {
                editingMessage = null
                replyingTo = target
            },
            onEdit = {
                replyingTo = null
                editingMessage = target
                inputText = target.text
            },
            onCopy = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Message", target.text))
                onCopyFeedback("Message copied")
            },
            onDeleteForMe = { onDeleteForMe(target.id) },
            onDeleteForEveryone = { onDeleteForEveryone(target.id) },
            onDismiss = { actionTargetMsg = null },
        )
    }

    if (showWallpaperDialog) {
        ArenaWallpaperPickerDialog(
            selectedWallpaperId = wallpaperId,
            isProActive = isProActive,
            onSelectWallpaper = onSelectWallpaper,
            onDismiss = { showWallpaperDialog = false },
        )
    }

    if (showLoungeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLoungeSheet = false },
            sheetState = sheetState,
            containerColor = smile.cardSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(smile.blueSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = loungeCountryInfo.flagEmoji, fontSize = 26.sp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${loungeCountryInfo.countryName} Lounge",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        Text(
                            text = "${loungeMembers.size} active member${if (loungeMembers.size == 1) "" else "s"} • Safe community space",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            showLoungeSheet = false
                            onOpenSwitchRegion()
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Switch Region", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            showLoungeSheet = false
                            showWallpaperDialog = true
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Wallpaper", maxLines = 1, softWrap = false)
                    }
                }

                HorizontalDivider(color = smile.divider)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Members in ${loungeCountryInfo.countryName} (${loungeMembers.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }

                if (loungeMembers.isEmpty()) {
                    Text(
                        text = "Be the first member to say salam in ${loungeCountryInfo.countryName} Lounge!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(loungeMembers, key = { it.userId }) { member ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = smile.mutedPill.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        showLoungeSheet = false
                                        onOpenPeerProfile(member.userId)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ArenaAvatar(
                                        displayName = member.displayName,
                                        avatarBase64 = member.avatarBase64,
                                        isPro = member.isPro,
                                        decorationUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                            id = member.avatarDecorationId,
                                            directUrl = member.avatarDecorationUrl,
                                            cosmetics = cosmetics,
                                        ),
                                        size = 42.dp,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        ArenaNameplateBanner(
                                            displayName = member.displayName,
                                            nameplateUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                                id = member.nameplateId,
                                                directUrl = member.nameplateUrl,
                                                cosmetics = cosmetics,
                                            ),
                                            isPro = member.isPro,
                                            compact = true,
                                        )
                                        Text(
                                            text = "@${member.handle} • Lv. ${member.level}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    if (member.isPro) ArenaProBadgePill(compact = true)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArenaMessageBubble(
    message: ArenaMessage,
    isOwn: Boolean,
    isGlobalRoom: Boolean,
    peerUid: String?,
    myUid: String,
    onLongOrClick: () -> Unit,
    onSenderClick: () -> Unit,
    onAcceptChallenge: () -> Unit,
    onCompleteChallenge: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val ownBubbleBg = if (smile.isNight) Color(0xFF1A3A63) else Color(0xFFD9ECFF)
    val peerBubbleBg = if (smile.isNight) Color(0xFF192436) else Color.White
    val bubbleShape = if (isOwn) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    }
    val timeLabel = remember(message.createdAt) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.createdAt))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isOwn) Alignment.End else Alignment.Start,
    ) {
        Surface(
            shape = bubbleShape,
            color = if (isOwn) ownBubbleBg else peerBubbleBg,
            border = BorderStroke(0.6.dp, smile.divider),
            shadowElevation = 1.dp,
            modifier = Modifier
                .widthIn(min = 96.dp, max = 305.dp)
                .clip(bubbleShape)
                .combinedClickable(
                    onClick = onLongOrClick,
                    onLongClick = onLongOrClick,
                ),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (!isOwn && isGlobalRoom) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSenderClick() }
                            .padding(bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ArenaAvatar(
                            displayName = message.senderName,
                            avatarBase64 = message.senderAvatarBase64,
                            isPro = message.senderIsPro,
                            ringStyleId = message.senderProRingStyle ?: "classic",
                            animStyleId = message.senderProAnimStyle ?: "none",
                            decorationUrl = message.senderAvatarDecorationUrl,
                            size = 28.dp,
                        )
                        ArenaNameplateBanner(
                            displayName = message.senderName,
                            nameplateUrl = message.senderNameplateUrl,
                            isPro = message.senderIsPro,
                            compact = true,
                        )
                    }
                }

                // Quoted Reply preview
                if (!message.deletedForEveryone && !message.replyToText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = primary.copy(alpha = 0.09f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                    ) {
                        Row(modifier = Modifier.padding(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(26.dp)
                                    .background(primary, RoundedCornerShape(3.dp)),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = message.replyToSenderName ?: "Reply",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = primary,
                                )
                                Text(
                                    text = message.replyToText,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (message.deletedForEveryone) {
                    Text(
                        text = "This message was deleted",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (message.messageType == "CHALLENGE") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.amberSoft.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = smile.amberIcon,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "SLEEP CHALLENGE • ${message.challengeReward ?: "+35 XP"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = smile.amberIcon,
                                )
                            }
                            Text(
                                text = message.challengeTitle ?: message.text,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            val st = message.challengeStatus ?: "INVITED"
                            when (st) {
                                "INVITED" -> Button(
                                    onClick = onAcceptChallenge,
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(38.dp),
                                ) {
                                    Text("Accept Challenge", maxLines = 1, softWrap = false, fontSize = 12.sp)
                                }
                                "ACCEPTED" -> OutlinedButton(
                                    onClick = onCompleteChallenge,
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(38.dp),
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Mark Completed", maxLines = 1, softWrap = false, fontSize = 12.sp)
                                }
                                else -> Text(
                                    text = "Completed ✓ (+35 XP)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = smile.successIcon,
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                // Footer row: Edited + Time + Ticks
                Row(
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (message.isEdited && !message.deletedForEveryone) {
                        Text(
                            text = "edited",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontStyle = FontStyle.Italic,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isOwn && !message.deletedForEveryone) {
                        ArenaMessageStatusTicks(
                            state = message.deliveryStateForSender(if (isGlobalRoom) null else peerUid),
                            tintDefault = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Reaction Pills below Bubble
        if (message.reactions.isNotEmpty() && !message.deletedForEveryone) {
            val counts = remember(message.reactions) {
                message.reactions.values.groupingBy { it }.eachCount()
            }
            Row(
                modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                counts.forEach { (emoji, count) ->
                    val mine = message.reactions[myUid] == emoji
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (mine) smile.blueSoft else smile.cardSurface,
                        border = BorderStroke(0.8.dp, if (mine) primary else smile.divider),
                        shadowElevation = 1.dp,
                    ) {
                        Text(
                            text = if (count > 1) "$emoji $count" else emoji,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

private sealed interface ArenaTimelineItem {
    data class DateHeader(val label: String) : ArenaTimelineItem
    data class MsgItem(val message: ArenaMessage) : ArenaTimelineItem
}

private fun buildTimelineEntries(messages: List<ArenaMessage>): List<ArenaTimelineItem> {
    if (messages.isEmpty()) return emptyList()
    val out = mutableListOf<ArenaTimelineItem>()
    val todayCal = Calendar.getInstance()
    val yestCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val fmt = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
    var lastDayKey = ""
    for (msg in messages) {
        val c = Calendar.getInstance().apply { timeInMillis = msg.createdAt }
        val dayKey = "${c.get(Calendar.YEAR)}_${c.get(Calendar.DAY_OF_YEAR)}"
        if (dayKey != lastDayKey) {
            lastDayKey = dayKey
            val label = when {
                c.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                    c.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR) -> "Today"
                c.get(Calendar.YEAR) == yestCal.get(Calendar.YEAR) &&
                    c.get(Calendar.DAY_OF_YEAR) == yestCal.get(Calendar.DAY_OF_YEAR) -> "Yesterday"
                else -> fmt.format(Date(msg.createdAt))
            }
            out += ArenaTimelineItem.DateHeader(label)
        }
        out += ArenaTimelineItem.MsgItem(msg)
    }
    return out
}
