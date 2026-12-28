package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import com.example.data.ArenaAnnouncement
import com.example.util.CountryCatalog
import com.example.util.FormatUtils
import com.example.data.ArenaChatRoom
import com.example.data.ArenaContact
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaEventBanner
import com.example.data.ArenaMessage
import com.example.data.ArenaOutboxEntity
import com.example.data.ArenaProRingStyle
import com.example.data.ArenaStickerItem
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.example.data.ArenaCloudWallpaper
import com.example.data.ArenaUserProfile
import com.example.data.ArenaWallpaperStyle
import com.example.data.XpHistoryEntry
import com.example.data.arenaIsOnline
import com.example.data.arenaPresenceLabel
import com.example.arena.RoboModerator
import com.example.data.isRegionalLoungeChatId
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.ArenaEventInteractiveDialog
import com.example.ui.components.ArenaNameplateBanner
import com.example.ui.components.ArenaProBadgePill
import com.example.ui.components.ArenaProfileSetupDialog
import com.example.ui.components.ArenaStatusEditorDialog
import com.example.ui.components.ArenaStatusThoughtBubble
import com.example.ui.components.ArenaWallpaperStoreModal
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.components.CountryIllustrationBadge
import com.example.ui.components.serverCountryName
import com.example.ui.components.MemberCountBadge
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.theme.SmileTheme
import com.example.util.SubscriptionPricingHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatArenaScreen(
    isSignedIn: Boolean,
    myUid: String?,
    myDisplayName: String,
    isProActive: Boolean,
    profileLoaded: Boolean,
    myProfile: ArenaUserProfile?,
    contacts: List<ArenaContact>,
    events: List<ArenaEventBanner>,
    globalRoom: ArenaChatRoom?,
    dmRooms: List<ArenaChatRoom>,
    activeChatId: String?,
    activeRoomTitle: String,
    activeMemberUids: List<String>,
    activeMessages: List<ArenaMessage>,
    outbox: List<ArenaOutboxEntity>,
    wallpaperId: String,
    isOnline: Boolean,
    isBusy: Boolean,
    cosmetics: List<ArenaCosmeticItem> = emptyList(),
    cosmeticsLoaded: Boolean = true,
    arenaDirectory: List<ArenaDirectoryMember> = emptyList(),
    arenaDirectoryLoaded: Boolean = true,
    peerProfilesCache: Map<String, ArenaUserProfile> = emptyMap(),
    arenaAnnouncements: Map<String, ArenaAnnouncement> = emptyMap(),
    blockedUsers: Map<String, String> = emptyMap(),
    countryMemberCounts: Map<String, Int> = emptyMap(),
    joinedEventIds: Set<String> = emptySet(),
    userXp: Long = 0L,
    userLevel: Int = 1,
    userStreakDays: Int = 0,
    xpHistory: List<XpHistoryEntry> = emptyList(),
    todaySleepMinutes: Int = 0,
    avgSleepMinutes: Int = 0,
    followCountsByUid: Map<String, Pair<Int, Int>> = emptyMap(),
    onLoadFollowCounts: ((String) -> Unit)? = null,
    isSigningIn: Boolean = false,
    activeLoungeCountryCode: String = "",
    activeLoungeChatId: String = "lounge_us",
    activeLoungeTitle: String = "Global Lounge",
    wisdomPromoDismissed: Boolean = false,
    onDismissWisdomPromo: () -> Unit = {},
    acknowledgedLoungeCountryCode: String = "",
    onAcknowledgeLoungeRules: (String) -> Unit = {},
    onSwitchLoungeCountry: (String) -> Unit = {},
    onJoinEvent: (ArenaEventBanner) -> Unit = {},
    onSaveStatus: (emoji: String, text: String, expiresAtMs: Long, visibility: String) -> Unit = { _, _, _, _ -> },
    onSignInClick: () -> Unit,
    onOpenSubscription: () -> Unit,
    onSaveProfile: (
        handle: String,
        displayName: String,
        phoneNumber: String,
        birthDate: String,
        bio: String,
        avatarBase64: String?,
        proRingStyle: String,
        proAnimStyle: String,
        nameplateId: String?,
        nameplateUrl: String?,
        profileDesignId: String?,
        profileDesignUrl: String?,
        avatarDecorationId: String?,
        avatarDecorationUrl: String?,
        profileEffectId: String?,
        profileEffectUrl: String?,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onFindMember: (String, (Result<ArenaUserProfile?>) -> Unit) -> Unit,
    onLoadPeerProfile: (String, (ArenaUserProfile?) -> Unit) -> Unit,
    onSaveContactNickname: (ArenaUserProfile, String, (Boolean, String) -> Unit) -> Unit,
    onDeleteContact: (String) -> Unit,
    onOpenChat: (chatId: String, title: String, memberUids: List<String>) -> Unit,
    onOpenDmWithProfile: (ArenaUserProfile) -> Unit,
    onCloseChat: () -> Unit,
    onSendText: (text: String, replyTo: ArenaMessage?) -> Unit,
    onSendVoice: (base64: String, durationSec: Int, replyTo: ArenaMessage?) -> Unit = { _, _, _ -> },
    onSendSticker: (ArenaStickerItem, replyTo: ArenaMessage?) -> Unit = { _, _ -> },
    onTypingChanged: (Boolean) -> Unit = {},
    onBlockUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
    onUnblockUser: (targetUid: String) -> Unit = {},
    onReportTarget: (targetUid: String, targetName: String, chatId: String, messageId: String, messageExcerpt: String, reason: String, details: String) -> Unit = { _, _, _, _, _, _, _ -> },
    onSendChallenge: (title: String, reward: String) -> Unit,
    onEditMessage: (messageId: String, newText: String, allowEmpty: Boolean) -> Unit,
    onForwardMessage: (ArenaMessage, List<ArenaChatRoom>, List<ArenaUserProfile>) -> Unit = { _, _, _ -> },
    onTrustContact: (ArenaUserProfile) -> Unit = {},
    onOpenChangeHomeServer: () -> Unit = {},
    autoReplyEnabled: Boolean = false,
    autoReplyText: String = "",
    autoReplyImageUrl: String = "",
    onSaveAutoResponder: (enabled: Boolean, message: String, imageUrl: String, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, _, done -> done(true, "Saved") },
    onToggleReaction: (ArenaMessage, String) -> Unit,
    onDeleteForMe: (messageId: String) -> Unit,
    onDeleteForEveryone: (messageId: String) -> Unit,
    onAcceptChallenge: (ArenaMessage) -> Unit,
    onCompleteChallenge: (ArenaMessage) -> Unit,
    onSelectWallpaper: (ArenaWallpaperStyle) -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenNavDrawer: (() -> Unit)? = null,
    isAdminUser: Boolean = false,
    activeEventRoom: ArenaChatRoom? = null,
    activeArenaRoom: ArenaChatRoom? = null,
    isActiveChatLoading: Boolean = false,
    unreadCountsByChat: Map<String, Int> = emptyMap(),
    onEndEvent: (String) -> Unit = {},
    onDeleteEndedEvent: (eventId: String, chatId: String) -> Unit = { _, _ -> },
    onDeleteConversation: (String) -> Unit = {},
    friendDuels: List<com.example.data.FriendMemoryDuel> = emptyList(),
    onInviteFriendDuel: (chatId: String, guestUid: String, guestName: String) -> Unit = { _, _, _ -> },
    onOpenFriendDuel: (String) -> Unit = {},
    onCancelFriendDuel: (com.example.data.FriendMemoryDuel) -> Unit = {},
    arenaModBlockUntilMs: Long = 0L,
    arenaModPermBlocked: Boolean = false,
    arenaModUnblockRequested: Boolean = false,
    onRequestUnblock: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onSendMedia: (
        messageType: String,
        base64: String,
        name: String?,
        mime: String?,
        sizeBytes: Long,
        caption: String,
        replyTo: ArenaMessage?,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onClearRoboChat: () -> Unit = {},
    onNavigateToUpdate: () -> Unit = {},
    customWallpaperPath: String = "",
    cloudWallpapers: List<ArenaCloudWallpaper> = emptyList(),
    loungeRecentMessages: List<ArenaMessage> = emptyList(),
    onSelectWallpaperId: ((String) -> Unit)? = null,
    onPickCustomGalleryUri: (Uri) -> Unit = {},
    onOpenWisdomHub: () -> Unit = {},
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var presenceNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(10_000L)
            presenceNowMs = System.currentTimeMillis()
        }
    }

    var subTab by remember { mutableIntStateOf(0) } // 0=Chats, 1=Events, 2=Contacts
    var chatsSearchQuery by rememberSaveable { mutableStateOf("") }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showMyStatusEditor by remember { mutableStateOf(false) }
    var activeEventDialog by remember { mutableStateOf<ArenaEventBanner?>(null) }
    var inspectPeerProfile by remember { mutableStateOf<ArenaUserProfile?>(null) }
    var activeChatPeerProfile by remember { mutableStateOf<ArenaUserProfile?>(null) }
    var isChatPeerLoading by remember { mutableStateOf(false) }
    var dmToDeleteConfirm by remember { mutableStateOf<Pair<String, String>?>(null) }
    var eventRoomToDeleteConfirm by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var localAckCountryCode by remember(acknowledgedLoungeCountryCode) {
        mutableStateOf(acknowledgedLoungeCountryCode.trim().uppercase())
    }

    // Fetch live peer profile whenever entering a 1-on-1 DM room (never flash stale or wrong cached name!)
    LaunchedEffect(activeChatId, activeMemberUids, myUid, arenaDirectory, peerProfilesCache) {
        val peerUid = activeMemberUids.firstOrNull { it != myUid }
            ?: activeChatId?.takeIf { it.startsWith("dm_") }?.removePrefix("dm_")?.split("_")?.firstOrNull { it != myUid }
        val isEventChat = com.example.data.isEventChatId(activeChatId ?: "")
        val isRoboChat = RoboModerator.isRoboChatId(activeChatId)
        if (activeChatId != null && !isRegionalLoungeChatId(activeChatId) && !isEventChat && !isRoboChat && peerUid != null) {
            val immediate = peerProfilesCache[peerUid]
                ?: arenaDirectory.firstOrNull { it.userId == peerUid }?.toArenaProfile()
            if (activeChatPeerProfile?.userId != peerUid) {
                activeChatPeerProfile = immediate
                isChatPeerLoading = immediate == null
            } else if (immediate != null) {
                activeChatPeerProfile = immediate
                isChatPeerLoading = false
            }
            if (peerProfilesCache[peerUid] == null) {
                onLoadPeerProfile(peerUid) { loaded ->
                    if (loaded != null) {
                        activeChatPeerProfile = loaded
                    }
                    isChatPeerLoading = false
                }
            } else {
                isChatPeerLoading = false
            }
        } else {
            activeChatPeerProfile = null
            isChatPeerLoading = false
        }
    }

    // Active Full-Screen Conversation View
    if (isSignedIn && myUid != null && activeChatId != null && myProfile != null) {
        val resolvedTitle = remember(activeChatId, activeRoomTitle, activeChatPeerProfile, contacts, isChatPeerLoading) {
            if (RoboModerator.isRoboChatId(activeChatId)) {
                RoboModerator.ROBO_NAME
            } else {
                val contactNick = activeChatPeerProfile?.userId?.let { cid ->
                    contacts.firstOrNull { it.contactUid == cid }?.preferredName
                }
                contactNick ?: activeChatPeerProfile?.displayName ?: if (isChatPeerLoading) "" else activeRoomTitle
            }
        }
        val activeRoomTyping = remember(activeChatId, activeArenaRoom, dmRooms) {
            activeArenaRoom?.takeIf { it.id == activeChatId }?.typingByUid
                ?: dmRooms.firstOrNull { it.id == activeChatId }?.typingByUid
                ?: emptyMap()
        }
        val currentEventRoom = if (com.example.data.isEventChatId(activeChatId)) {
            activeEventRoom?.takeIf { it.id == activeChatId }
                ?: activeArenaRoom?.takeIf { it.id == activeChatId }
                ?: dmRooms.firstOrNull { it.id == activeChatId }
        } else {
            null
        }
        ArenaConversationScreen(
            chatId = activeChatId,
            roomTitle = currentEventRoom?.title?.ifBlank { resolvedTitle } ?: resolvedTitle,
            peerProfile = activeChatPeerProfile,
            myProfile = myProfile,
            myUid = myUid,
            messages = activeMessages,
            wallpaperId = wallpaperId,
            customWallpaperPath = customWallpaperPath,
            cloudWallpapers = cloudWallpapers,
            isProActive = isProActive,
            isOnline = isOnline,
            isChatLoading = isActiveChatLoading,
            isPeerProfileLoading = isChatPeerLoading,
            cosmetics = cosmetics,
            arenaDirectory = arenaDirectory,
            peerProfilesCache = peerProfilesCache,
            contacts = contacts,
            blockedUids = blockedUsers.keys,
            activeRoomTypingByUid = activeRoomTyping,
            loungeAnnouncement = arenaAnnouncements[activeChatId],
            activeLoungeCountryCode = activeLoungeCountryCode,
            activeEventRoom = currentEventRoom,
            isAdminUser = isAdminUser,
            onEndEvent = onEndEvent,
            onDeleteEndedEvent = onDeleteEndedEvent,
            onDeleteConversation = onDeleteConversation,
            onUnblockUser = onUnblockUser,
            onBlockUser = onBlockUser,
            onTrustContact = onTrustContact,
            dmRooms = dmRooms,
            onForwardMessage = onForwardMessage,
            activeDuel = friendDuels.firstOrNull { duel ->
                val otherUid = if (duel.hostUid == myUid) duel.guestUid else duel.hostUid
                duel.chatId == activeChatId &&
                    (duel.status == "invited" || duel.status == "playing") &&
                    otherUid !in blockedUsers.keys
            },
            onInviteFriendDuel = { peerUid, peerName ->
                onInviteFriendDuel(activeChatId, peerUid, peerName)
            },
            onOpenFriendDuel = onOpenFriendDuel,
            onCancelFriendDuel = onCancelFriendDuel,
            onOpenSwitchRegion = onOpenChangeHomeServer,
            onBack = onCloseChat,
            onOpenPeerProfile = { targetUid ->
                (peerProfilesCache[targetUid] ?: arenaDirectory.firstOrNull { it.userId == targetUid }?.toArenaProfile())?.let {
                    inspectPeerProfile = it
                }
                onLoadPeerProfile(targetUid) { loaded ->
                    if (loaded != null) inspectPeerProfile = loaded
                }
            },
            onSendText = onSendText,
            onSendVoice = onSendVoice,
            onSendSticker = onSendSticker,
            onTypingChanged = onTypingChanged,
            onSendChallenge = onSendChallenge,
            onEditMessage = onEditMessage,
            onToggleReaction = onToggleReaction,
            onDeleteForMe = onDeleteForMe,
            onDeleteForEveryone = onDeleteForEveryone,
            onReportMessage = { msg, reason, details ->
                onReportTarget(msg.senderUid, msg.senderName, activeChatId, msg.id, msg.text, reason, details)
            },
            onAcceptChallenge = onAcceptChallenge,
            onCompleteChallenge = onCompleteChallenge,
            onSelectWallpaper = onSelectWallpaper,
            onSelectWallpaperId = onSelectWallpaperId,
            onPickCustomGalleryUri = onPickCustomGalleryUri,
            onCopyFeedback = onShowMessage,
            arenaModBlockUntilMs = arenaModBlockUntilMs,
            arenaModPermBlocked = arenaModPermBlocked,
            arenaModUnblockRequested = arenaModUnblockRequested,
            onRequestUnblock = onRequestUnblock,
            onOpenAiAssistant = onOpenAiAssistant,
            onSendMedia = onSendMedia,
            onClearRoboChat = onClearRoboChat,
            onNavigateToUpdate = onNavigateToUpdate,
            onNavigateToArenaEvents = {
                onCloseChat()
                subTab = 1
            },
        )
        if (isRegionalLoungeChatId(activeChatId)) {
            val rulesCountryCode = remember(activeChatId, activeLoungeCountryCode, myProfile.homeServerCode) {
                if (activeChatId.startsWith("lounge_") && activeChatId.length == 9) {
                    activeChatId.substring(7, 9).uppercase()
                } else {
                    activeLoungeCountryCode
                        .ifBlank { myProfile.homeServerCode }
                        .ifBlank { "US" }
                        .uppercase()
                }
            }
            if (!localAckCountryCode.equals(rulesCountryCode, ignoreCase = true)) {
                com.example.ui.components.CountryRulesSheet(
                    countryCode = rulesCountryCode,
                    onContinue = {
                        localAckCountryCode = rulesCountryCode
                        onAcknowledgeLoungeRules(rulesCountryCode)
                    },
                )
            }
        }
    } else {
        // Main Uncrowded Chat Arena Hub
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (!isSignedIn || myUid == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.widthIn(max = 420.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_arena_hero),
                                contentDescription = "Chat Arena illustration",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(18.dp)),
                            )
                            Text(
                                text = "Welcome to Chat Arena",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Sign in with Google to create your @username, add friends by phone number, join events, and send calm sleep challenges.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onSignInClick,
                                enabled = !isSigningIn,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Signing in…", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                } else {
                                    Text("Sign In to Join Arena", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .testTag("chat_arena_hub"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Clean Header Bar
                    item(key = "arena_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Chat Arena",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                                Text(
                                    text = if (myProfile != null) {
                                        "@${myProfile.handle} • Safe Sleep Space"
                                    } else {
                                        "Safe & Calm Community Space"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            IconButton(
                                onClick = { showWallpaperDialog = true },
                                modifier = Modifier.testTag("arena_hub_wallpaper_button"),
                            ) {
                                Icon(Icons.Rounded.Palette, contentDescription = "Wallpaper", tint = primary)
                            }

                            IconButton(
                                onClick = { showAddContactDialog = true },
                                modifier = Modifier.testTag("arena_hub_add_contact"),
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = "Add contact by phone", tint = primary)
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { showProfileDialog = true }
                                    .testTag("arena_hub_profile_button"),
                            ) {
                                ArenaAvatar(
                                    displayName = myProfile?.displayName ?: myDisplayName,
                                    avatarBase64 = myProfile?.avatarBase64,
                                    isPro = isProActive,
                                    ringStyleId = myProfile?.proRingStyle ?: "classic",
                                    animStyleId = myProfile?.proAnimStyle ?: "none",
                                    decorationUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                        id = myProfile?.avatarDecorationId,
                                        directUrl = myProfile?.avatarDecorationUrl,
                                        cosmetics = cosmetics,
                                    ),
                                    size = 40.dp,
                                )
                            }

                            if (onOpenNavDrawer != null) {
                                Spacer(Modifier.width(4.dp))
                                com.example.ui.components.SmilesleepNavButton(onClick = onOpenNavDrawer)
                            }
                        }
                    }

                    // Status editor moved cleanly to Settings; status bubble displays only inside profile views.

                    // Clean official Smilesleep branded WisdomHub promo card (permanently dismissible)
                    if (!wisdomPromoDismissed) {
                        item(key = "wisdom_hub_arena_promo") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = smile.cardSurface,
                                shadowElevation = if (smile.isNight) 0.dp else 1.5.dp,
                                border = BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(onClick = onOpenWisdomHub)
                                    .testTag("arena_wisdom_hub_promo_banner"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = smile.blueSoft,
                                        border = BorderStroke(1.dp, primary.copy(alpha = 0.18f)),
                                        modifier = Modifier.size(46.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(3.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AnimatedCosmeticImage(
                                                source = com.example.claw.WISDOM_HUB_IDEA_GIF_URL,
                                                contentDescription = "WisdomHub badge",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(11.dp)),
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "Have a useful or valuable video?",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Share it in WisdomHub for the whole community!",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 16.sp,
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = smile.blueSoft,
                                        modifier = Modifier.clip(RoundedCornerShape(50)),
                                    ) {
                                        Text(
                                            text = "Open",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = primary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            maxLines = 1,
                                        )
                                    }
                                    IconButton(
                                        onClick = onDismissWisdomPromo,
                                        modifier = Modifier.testTag("arena_wisdom_hub_promo_dismiss"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss WisdomHub banner",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Mandatory First-Time Profile Banner (if missing or loading)
                    if (!profileLoaded) {
                        item(key = "profile_loading") {
                            ShimmerSkeletonBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .height(92.dp),
                                shape = RoundedCornerShape(22.dp),
                            )
                        }
                    } else if (myProfile == null) {
                        item(key = "complete_profile_banner") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = smile.blueSoft,
                                border = BorderStroke(1.2.dp, primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "Complete Your Arena Profile",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "Add your unique @username, phone number, birth date 📅, and cropped photo before chatting.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = { showProfileDialog = true },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                    ) {
                                        Text("Set Up Arena Profile", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }

                    // Arena Events live exclusively inside the dedicated Events tab so Chats stays calm and uncrowded.

                    // 3 Clean Pill Sub-Tabs
                    item(key = "arena_subtabs") {
                        val totalChatsUnread = remember(unreadCountsByChat) { unreadCountsByChat.values.sum() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("Chats", "Events", "Contacts").forEachIndexed { index, label ->
                                val selected = subTab == index
                                val tabUnread = if (index == 0) totalChatsUnread else 0
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) primary else smile.mutedPill,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { subTab = index }
                                        .testTag("arena_subtab_${label.lowercase()}"),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        if (tabUnread > 0) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color(0xFF25D366),
                                                border = if (selected) BorderStroke(1.dp, Color.White) else null,
                                            ) {
                                                Text(
                                                    text = if (tabUnread > 99) "99+" else tabUnread.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                    ),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    when (subTab) {
                        0 -> {
                            val searchQ = chatsSearchQuery.trim()
                            val mutedSubTint = if (smile.isNight) Color(0xFF8696A0) else Color(0xFF667781)
                            val waDividerColor = if (smile.isNight) Color(0xFF222D34) else Color(0xFFECEEF0)

                            // WhatsApp-style Pill Search Bar (strictly "Search")
                            item(key = "arena_chats_search_bar") {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (smile.isNight) Color(0xFF202C33) else Color(0xFFF0F2F5),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 2.dp)
                                        .height(46.dp)
                                        .testTag("arena_chats_search_bar"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 16.dp, end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = "Search chats",
                                            tint = mutedSubTint,
                                            modifier = Modifier.size(21.dp),
                                        )
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            if (chatsSearchQuery.isEmpty()) {
                                                Text(
                                                    text = "Search",
                                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                                                    color = mutedSubTint,
                                                    maxLines = 1,
                                                )
                                            }
                                            BasicTextField(
                                                value = chatsSearchQuery,
                                                onValueChange = { chatsSearchQuery = it.take(80) },
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                    fontSize = 15.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                ),
                                                cursorBrush = SolidColor(primary),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("arena_chats_search_input"),
                                            )
                                        }
                                        if (chatsSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { chatsSearchQuery = "" }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Clear search",
                                                    tint = mutedSubTint,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val currentCountryCode = (myProfile?.homeServerCode?.takeIf { it.trim().length == 2 }
                                ?: activeLoungeCountryCode.takeIf { it.trim().length == 2 }
                                ?: "US").uppercase()
                            val currentCountryName = serverCountryName(currentCountryCode)
                            val showLounge = searchQ.isEmpty() ||
                                activeLoungeTitle.contains(searchQ, ignoreCase = true) ||
                                currentCountryName.contains(searchQ, ignoreCase = true) ||
                                (globalRoom?.lastMessageText?.contains(searchQ, ignoreCase = true) == true)

                            if (showLounge) {
                                // Redesigned Illustrated Regional Country Lounge Card (zero truncation)
                                item(key = "regional_lounge_card") {
                                    val memberCount = countryMemberCounts[currentCountryCode] ?: 0
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = smile.cardSurface,
                                        border = BorderStroke(1.dp, primary.copy(alpha = 0.28f)),
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .clickable {
                                                if (myProfile == null) showProfileDialog = true
                                                else onOpenChat(activeLoungeChatId, activeLoungeTitle, emptyList())
                                            }
                                            .testTag("arena_global_lounge_card"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(142.dp),
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_lounge_card_banner),
                                                contentDescription = activeLoungeTitle,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color(0x450B1628), Color(0xD80B1628)),
                                                        ),
                                                    ),
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(16.dp),
                                                verticalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = Color(0x990F172A),
                                                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
                                                        ) {
                                                            CountryIllustrationBadge(
                                                                countryCode = currentCountryCode,
                                                                size = 18.dp,
                                                            )
                                                            Text(
                                                                text = "$currentCountryCode • $memberCount member${if (memberCount == 1) "" else "s"}",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = Color.White,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                            )
                                                        }
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.Bottom,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    val cleanLoungeTitle = remember(activeLoungeTitle, currentCountryName) {
                                                        stripLeadingFlagEmoji(activeLoungeTitle).ifBlank { "$currentCountryName Lounge" }
                                                    }
                                                    val cycleLines = remember(loungeRecentMessages, globalRoom?.lastMessageText, globalRoom?.lastMessageSenderName, currentCountryName) {
                                                        val fromMsgs = loungeRecentMessages
                                                            .filter { !it.deletedForEveryone && it.text.isNotBlank() }
                                                            .takeLast(8)
                                                            .reversed()
                                                            .map { msg ->
                                                                val who = msg.senderName.ifBlank { "Member" }
                                                                "$who: ${msg.text.replace('\n', ' ').trim()}"
                                                            }
                                                        when {
                                                            fromMsgs.size >= 2 -> fromMsgs
                                                            fromMsgs.size == 1 -> fromMsgs + listOf(
                                                                "Safe community space • Share sleep tips & du'a",
                                                            )
                                                            !globalRoom?.lastMessageText.isNullOrBlank() -> listOf(
                                                                "${globalRoom?.lastMessageSenderName?.ifBlank { "Member" } ?: "Member"}: ${globalRoom?.lastMessageText.orEmpty().trim()}",
                                                                "Peaceful community lounge in $currentCountryName",
                                                                "Say salam & support fellow sleepers tonight",
                                                            )
                                                            else -> listOf(
                                                                "Peaceful community lounge in $currentCountryName",
                                                                "Share calm sleep routines, dhikr & encouragement",
                                                            )
                                                        }
                                                    }
                                                    var cycleIndex by remember(cycleLines) { mutableIntStateOf(0) }
                                                    LaunchedEffect(cycleLines) {
                                                        if (cycleLines.size > 1) {
                                                            while (true) {
                                                                kotlinx.coroutines.delay(4500L)
                                                                cycleIndex = (cycleIndex + 1) % cycleLines.size
                                                            }
                                                        }
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = cleanLoungeTitle,
                                                            style = MaterialTheme.typography.titleLarge.copy(
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = Color.White,
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        AnimatedContent(
                                                            targetState = cycleLines.getOrElse(cycleIndex) { "" },
                                                            transitionSpec = {
                                                                fadeIn(tween(350)) togetherWith fadeOut(tween(280))
                                                            },
                                                            label = "lounge_message_cycle",
                                                        ) { line ->
                                                            Text(
                                                                text = line,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = Color.White.copy(alpha = 0.90f),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }
                                                    val loungeUnread = unreadCountsByChat[activeLoungeChatId] ?: 0
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        if (loungeUnread > 0) {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = Color(0xFF25D366),
                                                                shadowElevation = 2.dp,
                                                                modifier = Modifier.heightIn(min = 24.dp).widthIn(min = 24.dp),
                                                            ) {
                                                                Box(
                                                                    contentAlignment = Alignment.Center,
                                                                    modifier = Modifier.padding(horizontal = 6.dp),
                                                                ) {
                                                                    Text(
                                                                        text = if (loungeUnread > 99) "99+" else loungeUnread.toString(),
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                                        color = Color.White,
                                                                        maxLines = 1,
                                                                        softWrap = false,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = Color.White,
                                                        ) {
                                                            Text(
                                                                text = "Enter",
                                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                                color = Color(0xFF0E4A8A),
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            val showRobo = searchQ.isEmpty() ||
                                RoboModerator.ROBO_NAME.contains(searchQ, ignoreCase = true) ||
                                "official".contains(searchQ, ignoreCase = true)
                            if (showRobo) {
                                // Pinned Official Robo Safety & Support Chat (WhatsApp flat row style)
                                item(key = "pinned_robo_chat_card") {
                                    val roboOnline = RoboModerator.isRoboOnline(presenceNowMs)
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (myProfile == null) {
                                                        showProfileDialog = true
                                                    } else {
                                                        onOpenChat(
                                                            RoboModerator.ROBO_CHAT_ID,
                                                            RoboModerator.ROBO_NAME,
                                                            listOf(RoboModerator.ROBO_UID),
                                                        )
                                                    }
                                                }
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                                .testTag("arena_robo_chat_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(modifier = Modifier.size(52.dp)) {
                                                ArenaAvatar(
                                                    displayName = RoboModerator.ROBO_NAME,
                                                    avatarBase64 = null,
                                                    avatarUrl = RoboModerator.ROBO_LOGO_URL,
                                                    decorationUrl = RoboModerator.ROBO_DECORATION_URL,
                                                    isPro = true,
                                                    size = 52.dp,
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .size(13.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.background)
                                                        .padding(2.dp)
                                                        .clip(CircleShape)
                                                        .background(if (roboOnline) Color(0xFF25D366) else Color(0xFF94A3B8)),
                                                )
                                            }
                                            Spacer(Modifier.width(14.dp))
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Text(
                                                            text = RoboModerator.ROBO_NAME,
                                                            style = MaterialTheme.typography.titleMedium.copy(
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 16.sp,
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false),
                                                        )
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = smile.mutedPill,
                                                        ) {
                                                            Text(
                                                                text = RoboModerator.ROBO_BADGE,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    letterSpacing = 0.5.sp,
                                                                ),
                                                                color = mutedSubTint,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "Official",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                                        color = mutedSubTint,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                }
                                                Text(
                                                    text = "App updates, new events & official notices",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                                    color = mutedSubTint,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        HorizontalDivider(
                                            color = waDividerColor,
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 82.dp, end = 16.dp),
                                        )
                                    }
                                }
                            }

                            // Event Group Chats + 1-on-1 Direct Message Rooms (WhatsApp flat rows, sorted by typing & recency)
                            val eventRooms = dmRooms.filter {
                                (it.isEvent || com.example.data.isEventChatId(it.id)) &&
                                    (searchQ.isEmpty() || it.title.contains(searchQ, ignoreCase = true) || it.lastMessageText.contains(searchQ, ignoreCase = true))
                            }.sortedWith(
                                compareByDescending<ArenaChatRoom> { room ->
                                    room.typingByUid.any { (uid, ts) ->
                                        uid != myUid && uid !in blockedUsers.keys && ts > 0L && (presenceNowMs - ts) in -45_000L..10_000L
                                    }
                                }.thenByDescending { it.lastMessageAtMs },
                            )
                            if (eventRooms.isNotEmpty()) {
                                items(eventRooms, key = { "evt_${it.id}" }) { room ->
                                    val timeStr = remember(room.lastMessageAtMs) {
                                        if (room.lastMessageAtMs <= 0L) "" else SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(room.lastMessageAtMs))
                                    }
                                    val evtUnread = unreadCountsByChat[room.id] ?: 0
                                    val evtTyping = room.typingByUid.any { (uid, ts) ->
                                        uid != myUid && uid !in blockedUsers.keys &&
                                            ts > 0L && (presenceNowMs - ts) in -45_000L..10_000L
                                    }
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (myProfile == null) showProfileDialog = true
                                                    else onOpenChat(room.id, room.title, room.memberUids)
                                                }
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                                .testTag("arena_event_room_${room.id}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(CircleShape)
                                                    .background(smile.mutedPill),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (room.eventImageUrl?.startsWith("https://") == true) {
                                                    AsyncImage(
                                                        model = room.eventImageUrl,
                                                        contentDescription = room.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                } else {
                                                    Icon(
                                                        Icons.Rounded.Groups,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(26.dp),
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(14.dp))
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Text(
                                                            text = room.title,
                                                            style = MaterialTheme.typography.titleMedium.copy(
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 16.sp,
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false),
                                                        )
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = if (room.eventEnded) Color(0xFFDC2626).copy(alpha = 0.14f) else smile.mutedPill,
                                                        ) {
                                                            Text(
                                                                text = if (room.eventEnded) "ENDED" else "EVENT",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 9.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                ),
                                                                color = if (room.eventEnded) Color(0xFFDC2626) else mutedSubTint,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                                            )
                                                        }
                                                    }
                                                    if (timeStr.isNotEmpty()) {
                                                        Text(
                                                            text = timeStr,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 12.sp,
                                                                fontWeight = if (evtUnread > 0) FontWeight.SemiBold else FontWeight.Normal,
                                                            ),
                                                            color = if (evtUnread > 0) Color(0xFF25D366) else mutedSubTint,
                                                        )
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(
                                                        text = when {
                                                            room.eventEnded -> "This event has ended • ${room.memberUids.size} members"
                                                            evtTyping -> "Someone is typing…"
                                                            room.lastMessageText.isNotBlank() && room.lastMessageSenderName.isNotBlank() ->
                                                                "${room.lastMessageSenderName}: ${room.lastMessageText}"
                                                            else -> room.lastMessageText.ifBlank { "${room.memberUids.size} members • Tap to chat" }
                                                        },
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                                        color = when {
                                                            evtTyping -> Color(0xFF25D366)
                                                            evtUnread > 0 -> MaterialTheme.colorScheme.onSurface
                                                            else -> mutedSubTint
                                                        },
                                                        fontWeight = if (evtTyping || evtUnread > 0) FontWeight.SemiBold else FontWeight.Normal,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    if (evtUnread > 0) {
                                                        Spacer(Modifier.width(8.dp))
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = Color(0xFF25D366),
                                                            modifier = Modifier.heightIn(min = 22.dp).widthIn(min = 22.dp),
                                                        ) {
                                                            Box(
                                                                contentAlignment = Alignment.Center,
                                                                modifier = Modifier.padding(horizontal = 6.dp),
                                                            ) {
                                                                Text(
                                                                    text = if (evtUnread > 99) "99+" else evtUnread.toString(),
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.ExtraBold,
                                                                    ),
                                                                    color = Color.White,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                )
                                                            }
                                                        }
                                                    } else if (room.eventEnded && (isAdminUser || room.eventAdminUid == myUid)) {
                                                        IconButton(
                                                            onClick = {
                                                                eventRoomToDeleteConfirm = Triple(
                                                                    room.eventId.orEmpty(),
                                                                    room.id,
                                                                    room.title,
                                                                )
                                                            },
                                                            modifier = Modifier.testTag("arena_list_delete_event_${room.id}"),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.DeleteOutline,
                                                                contentDescription = "Delete ended event",
                                                                tint = Color(0xFFDC2626),
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        HorizontalDivider(
                                            color = waDividerColor,
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 82.dp, end = 16.dp),
                                        )
                                    }
                                }
                            }

                            val privateRooms = dmRooms.filter { room ->
                                if (room.isGlobal || isRegionalLoungeChatId(room.id) || room.isEvent || com.example.data.isEventChatId(room.id)) {
                                    return@filter false
                                }
                                val hasHistory = room.lastMessageAtMs > 0L ||
                                    room.lastMessageText.isNotBlank() ||
                                    room.typingByUid.any { (uid, ts) ->
                                        uid != myUid && ts > 0L && (presenceNowMs - ts) in -45_000L..10_000L
                                    }
                                if (!hasHistory) return@filter false
                                if (searchQ.isEmpty()) return@filter true
                                val pid = room.memberUids.firstOrNull { it != myUid }
                                    ?: room.id.removePrefix("dm_").split("_").firstOrNull { it != myUid }
                                val c = pid?.let { uid -> contacts.firstOrNull { it.contactUid == uid } }
                                val cp = pid?.let { uid -> peerProfilesCache[uid] }
                                val dm = pid?.let { uid -> arenaDirectory.firstOrNull { it.userId == uid } }
                                val nameMatch = listOfNotNull(c?.preferredName, cp?.displayName, dm?.displayName, cp?.handle, dm?.handle, room.lastMessageSenderName)
                                    .any { it.contains(searchQ, ignoreCase = true) }
                                nameMatch || room.lastMessageText.contains(searchQ, ignoreCase = true)
                            }.sortedWith(
                                compareByDescending<ArenaChatRoom> { room ->
                                    room.typingByUid.any { (uid, ts) ->
                                        uid != myUid && uid !in blockedUsers.keys && ts > 0L && (presenceNowMs - ts) in -45_000L..10_000L
                                    }
                                }.thenByDescending { it.lastMessageAtMs },
                            )
                            if (privateRooms.isEmpty() && eventRooms.isEmpty() && searchQ.isEmpty()) {
                                item(key = "empty_dms_hint") {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = smile.mutedPill.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = primary)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Find Friends & Start Chatting",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                )
                                                Text(
                                                    text = "Browse live members, or search by phone number / @username.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            TextButton(onClick = { showAddContactDialog = true }) {
                                                Text("Find", maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                }
                            } else if (privateRooms.isEmpty() && eventRooms.isEmpty() && !showLounge && !showRobo) {
                                item(key = "search_empty_chats") {
                                    Text(
                                        text = "No chats matching \"$searchQ\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = mutedSubTint,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 28.dp),
                                    )
                                }
                            } else if (privateRooms.isNotEmpty()) {
                                items(privateRooms, key = { it.id }) { room ->
                                    val peerUid = room.memberUids.firstOrNull { it != myUid }
                                        ?: room.id.removePrefix("dm_").split("_").firstOrNull { it != myUid }
                                    val contact = peerUid?.let { uid -> contacts.firstOrNull { it.contactUid == uid } }
                                    val cachedPeer = peerUid?.let { uid -> peerProfilesCache[uid] }
                                    val dirMember = peerUid?.let { uid -> arenaDirectory.firstOrNull { it.userId == uid } }
                                    val hasRealIdentity = contact != null || cachedPeer != null || dirMember != null
                                    if (!hasRealIdentity && !arenaDirectoryLoaded) {
                                        ShimmerSkeletonBox(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                                .height(70.dp),
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                    } else {
                                        val label = contact?.preferredName
                                            ?: cachedPeer?.displayName
                                            ?: dirMember?.displayName
                                            ?: if (room.lastMessageSenderUid != myUid && room.lastMessageSenderName.isNotBlank()) {
                                                room.lastMessageSenderName
                                            } else {
                                                "Member"
                                            }
                                        val avatarBase64 = cachedPeer?.avatarBase64
                                            ?: dirMember?.avatarBase64
                                            ?: contact?.avatarBase64
                                        val isPeerPro = cachedPeer?.isPro
                                            ?: dirMember?.isPro
                                            ?: contact?.isPro
                                            ?: false
                                        val decorationUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                            id = cachedPeer?.avatarDecorationId ?: dirMember?.avatarDecorationId,
                                            directUrl = cachedPeer?.avatarDecorationUrl
                                                ?: dirMember?.avatarDecorationUrl
                                                ?: contact?.avatarDecorationUrl,
                                            cosmetics = cosmetics,
                                        )
                                        val nameplateUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                            id = cachedPeer?.nameplateId ?: dirMember?.nameplateId,
                                            directUrl = cachedPeer?.nameplateUrl
                                                ?: dirMember?.nameplateUrl
                                                ?: contact?.nameplateUrl,
                                            cosmetics = cosmetics,
                                        )
                                        val hasPlate = CosmeticMediaSupport.isValidCosmeticSource(nameplateUrl)
                                        val peerLastSeen = cachedPeer?.lastSeenMs ?: dirMember?.lastSeenMs ?: 0L
                                        val isPeerOnline = arenaIsOnline(peerLastSeen, presenceNowMs)
                                        val dmUnread = unreadCountsByChat[room.id] ?: 0
                                        val isPeerTypingHere = peerUid != null && peerUid !in blockedUsers &&
                                            (room.typingByUid[peerUid] ?: 0L).let { ts ->
                                                ts > 0L && (presenceNowMs - ts) in -45_000L..10_000L
                                            }
                                        val timeStr = remember(room.lastMessageAtMs) {
                                            if (room.lastMessageAtMs <= 0L) "" else SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(room.lastMessageAtMs))
                                        }
                                        val peerBlocked = peerUid != null && peerUid in blockedUsers
                                        val sentByMe = room.lastMessageSenderUid == myUid
                                        val previewMsg = room.lastMessageText.trim()
                                        val isVoicePreview = previewMsg.contains("Voice message", ignoreCase = true) ||
                                            previewMsg.contains("Voice note", ignoreCase = true) ||
                                            previewMsg.startsWith("🎤")
                                        val isPhotoPreview = previewMsg.startsWith("📷") ||
                                            previewMsg.equals("Photo", ignoreCase = true)

                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .combinedClickable(
                                                        onClick = {
                                                            if (myProfile == null) showProfileDialog = true
                                                            else onOpenChat(room.id, label, room.memberUids)
                                                        },
                                                        onLongClick = { dmToDeleteConfirm = room.id to label },
                                                    )
                                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                                    .testTag("arena_dm_row_${room.id}"),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box {
                                                    ArenaAvatar(
                                                        displayName = label,
                                                        avatarBase64 = avatarBase64,
                                                        isPro = isPeerPro,
                                                        decorationUrl = decorationUrl,
                                                        size = 52.dp,
                                                    )
                                                    if (isPeerOnline) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.BottomEnd)
                                                                .size(13.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.background)
                                                                .padding(2.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(0xFF25D366)),
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(14.dp))
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(if (hasPlate) 5.dp else 3.dp),
                                                ) {
                                                    if (hasPlate) {
                                                        // Full-width nameplate strip across the top of the row
                                                        ArenaNameplateBanner(
                                                            displayName = label,
                                                            nameplateUrl = nameplateUrl,
                                                            isPro = isPeerPro,
                                                            showProBadge = false,
                                                            compact = true,
                                                            trailingContent = {
                                                                if (timeStr.isNotEmpty()) {
                                                                    Text(
                                                                        text = timeStr,
                                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                                            fontSize = 11.5.sp,
                                                                            fontWeight = FontWeight.SemiBold,
                                                                        ),
                                                                        color = if (dmUnread > 0) Color(0xFF25D366) else Color.White.copy(alpha = 0.90f),
                                                                        maxLines = 1,
                                                                        softWrap = false,
                                                                    )
                                                                }
                                                            },
                                                            modifier = Modifier.fillMaxWidth(),
                                                        )
                                                    } else {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.weight(1f),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            ) {
                                                                Text(
                                                                    text = label,
                                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 16.sp,
                                                                    ),
                                                                    color = MaterialTheme.colorScheme.onSurface,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f, fill = false),
                                                                )
                                                                if (peerBlocked) {
                                                                    Surface(
                                                                        shape = RoundedCornerShape(6.dp),
                                                                        color = Color(0xFFDC2626).copy(alpha = 0.14f),
                                                                    ) {
                                                                        Text(
                                                                            text = "Blocked",
                                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                            color = Color(0xFFDC2626),
                                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            if (timeStr.isNotEmpty()) {
                                                                Spacer(Modifier.width(8.dp))
                                                                Text(
                                                                    text = timeStr,
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontSize = 12.sp,
                                                                        fontWeight = if (dmUnread > 0) FontWeight.SemiBold else FontWeight.Normal,
                                                                    ),
                                                                    color = if (dmUnread > 0) Color(0xFF25D366) else mutedSubTint,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    ) {
                                                        if (!peerBlocked && !isPeerTypingHere && sentByMe && previewMsg.isNotEmpty()) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.DoneAll,
                                                                contentDescription = null,
                                                                tint = if (dmUnread == 0) Color(0xFF53BDEB) else mutedSubTint,
                                                                modifier = Modifier.size(16.dp),
                                                            )
                                                        }
                                                        if (!peerBlocked && !isPeerTypingHere && isVoicePreview) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Mic,
                                                                contentDescription = null,
                                                                tint = Color(0xFF53BDEB),
                                                                modifier = Modifier.size(16.dp),
                                                            )
                                                        } else if (!peerBlocked && !isPeerTypingHere && isPhotoPreview) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Photo,
                                                                contentDescription = null,
                                                                tint = mutedSubTint,
                                                                modifier = Modifier.size(15.dp),
                                                            )
                                                        }
                                                        Text(
                                                            text = when {
                                                                peerBlocked -> "Blocked user — tap to manage"
                                                                isPeerTypingHere -> "typing…"
                                                                else -> previewMsg.ifBlank { "Open conversation" }
                                                            },
                                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                                            color = when {
                                                                peerBlocked -> Color(0xFFDC2626)
                                                                isPeerTypingHere -> Color(0xFF25D366)
                                                                dmUnread > 0 -> MaterialTheme.colorScheme.onSurface
                                                                else -> mutedSubTint
                                                            },
                                                            fontWeight = if (isPeerTypingHere || dmUnread > 0) FontWeight.SemiBold else FontWeight.Normal,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        if (dmUnread > 0) {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = Color(0xFF25D366),
                                                                modifier = Modifier.heightIn(min = 22.dp).widthIn(min = 22.dp),
                                                            ) {
                                                                Box(
                                                                    contentAlignment = Alignment.Center,
                                                                    modifier = Modifier.padding(horizontal = 6.dp),
                                                                ) {
                                                                    Text(
                                                                        text = if (dmUnread > 99) "99+" else dmUnread.toString(),
                                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                                            fontSize = 11.sp,
                                                                            fontWeight = FontWeight.ExtraBold,
                                                                        ),
                                                                        color = Color.White,
                                                                        maxLines = 1,
                                                                        softWrap = false,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            HorizontalDivider(
                                                color = waDividerColor,
                                                thickness = 0.5.dp,
                                                modifier = Modifier.padding(start = 82.dp, end = 16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Interactive Admin Events Hub Tab
                            if (events.isEmpty()) {
                                item(key = "events_tab_empty") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = smile.cardSurface,
                                        border = BorderStroke(1.dp, smile.divider),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = smile.amberIcon, modifier = Modifier.size(34.dp))
                                            Text(
                                                text = "Calm Events Coming Soon",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            )
                                            Text(
                                                text = "Community events published by Admin appear here with interactive checklists and XP rewards.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(events, key = { "ev_list_${it.id}" }) { ev ->
                                    val joined = ev.id in joinedEventIds
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = smile.cardSurface,
                                        border = BorderStroke(1.dp, if (joined) smile.successIcon.copy(alpha = 0.45f) else smile.divider),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable {
                                                if (myProfile == null) showProfileDialog = true
                                                else activeEventDialog = ev
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (!ev.coverImageUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = ev.coverImageUrl,
                                                    contentDescription = ev.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(64.dp)
                                                        .clip(RoundedCornerShape(14.dp)),
                                                )
                                            } else {
                                                Image(
                                                    painter = painterResource(id = R.drawable.img_arena_hero),
                                                    contentDescription = ev.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(64.dp)
                                                        .clip(RoundedCornerShape(14.dp)),
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Surface(shape = RoundedCornerShape(50), color = smile.blueSoft) {
                                                        Text(
                                                            text = ev.category,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = primary,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                            maxLines = 1,
                                                            softWrap = false,
                                                        )
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = if (joined) smile.successSoft else smile.amberSoft,
                                                    ) {
                                                        Text(
                                                            text = if (joined) "JOINED" else ev.rewardLabel,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = if (joined) smile.successIcon else smile.amberIcon,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                            maxLines = 1,
                                                            softWrap = false,
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = ev.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = ev.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            item(key = "add_by_phone_cta") {
                                Button(
                                    onClick = { showAddContactDialog = true },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .height(48.dp)
                                        .testTag("arena_contacts_add_button"),
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Add Contact by Phone Number", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }

                            val savedUids = contacts.map { it.contactUid }.toSet()
                            val dmPeerUids = dmRooms
                                .filter { !it.isGlobal && !isRegionalLoungeChatId(it.id) }
                                .mapNotNull { room ->
                                    room.memberUids.firstOrNull { it != myUid }
                                        ?: room.id.removePrefix("dm_").split("_").firstOrNull { it != myUid }
                                }
                                .distinct()
                                .filter { it !in savedUids && it != myUid }

                            if (contacts.isNotEmpty()) {
                                item(key = "saved_contacts_label") {
                                    Text(
                                        text = "SAVED CONTACTS (${contacts.size})",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.7.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 18.dp),
                                    )
                                }
                                items(contacts, key = { it.contactUid }) { contact ->
                                    val cached = peerProfilesCache[contact.contactUid]
                                    val dirMember = arenaDirectory.firstOrNull { it.userId == contact.contactUid }
                                    val avatarBase64 = cached?.avatarBase64 ?: dirMember?.avatarBase64 ?: contact.avatarBase64
                                    val isPeerPro = cached?.isPro ?: dirMember?.isPro ?: contact.isPro
                                    val decorUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                        id = cached?.avatarDecorationId ?: dirMember?.avatarDecorationId,
                                        directUrl = cached?.avatarDecorationUrl ?: dirMember?.avatarDecorationUrl ?: contact.avatarDecorationUrl,
                                        cosmetics = cosmetics,
                                    )
                                    val plateUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                        id = cached?.nameplateId ?: dirMember?.nameplateId,
                                        directUrl = cached?.nameplateUrl ?: dirMember?.nameplateUrl ?: contact.nameplateUrl,
                                        cosmetics = cosmetics,
                                    )
                                    val isPeerOnline = arenaIsOnline(cached?.lastSeenMs ?: dirMember?.lastSeenMs ?: 0L)
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = smile.cardSurface,
                                        border = BorderStroke(1.dp, smile.divider),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable {
                                                val preview = cached ?: dirMember?.toArenaProfile()
                                                if (preview != null) inspectPeerProfile = preview
                                                onLoadPeerProfile(contact.contactUid) { loaded ->
                                                    if (loaded != null) {
                                                        inspectPeerProfile = loaded
                                                    } else if (preview == null) {
                                                        onShowMessage("Could not load @${contact.handle} profile right now.")
                                                    }
                                                }
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box {
                                                ArenaAvatar(
                                                    displayName = contact.preferredName,
                                                    avatarBase64 = avatarBase64,
                                                    isPro = isPeerPro,
                                                    decorationUrl = decorUrl,
                                                    size = 48.dp,
                                                )
                                                if (isPeerOnline) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .size(13.dp)
                                                            .clip(CircleShape)
                                                            .background(smile.cardSurface)
                                                            .padding(2.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xFF22C55E)),
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                ArenaNameplateBanner(
                                                    displayName = contact.preferredName,
                                                    nameplateUrl = plateUrl,
                                                    isPro = isPeerPro,
                                                    showProBadge = false,
                                                    compact = true,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                Text(
                                                    text = "@${contact.handle} • ${contact.phoneNumber}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    val immediate = cached ?: dirMember?.toArenaProfile()
                                                    if (immediate != null) {
                                                        onOpenDmWithProfile(immediate)
                                                    } else {
                                                        onLoadPeerProfile(contact.contactUid) { loaded ->
                                                            if (loaded != null) onOpenDmWithProfile(loaded)
                                                        }
                                                    }
                                                },
                                            ) {
                                                Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Message", tint = primary)
                                            }
                                        }
                                    }
                                }
                            }

                            // Show real people from active DM chats so users never see an empty screen when they already have chats
                            if (dmPeerUids.isNotEmpty()) {
                                item(key = "chat_people_label") {
                                    Text(
                                        text = "FROM YOUR CHATS (${dmPeerUids.size})",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.7.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                                    )
                                }
                                items(dmPeerUids, key = { "dm_peer_$it" }) { peerUid ->
                                    val cached = peerProfilesCache[peerUid]
                                    val dirMember = arenaDirectory.firstOrNull { it.userId == peerUid }
                                    val profile = cached ?: dirMember?.toArenaProfile()
                                    if (profile == null) {
                                        ShimmerSkeletonBox(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                                .height(72.dp),
                                            shape = RoundedCornerShape(18.dp),
                                        )
                                    } else {
                                        val decorUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                            id = profile.avatarDecorationId,
                                            directUrl = profile.avatarDecorationUrl,
                                            cosmetics = cosmetics,
                                        )
                                        val plateUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                            id = profile.nameplateId,
                                            directUrl = profile.nameplateUrl,
                                            cosmetics = cosmetics,
                                        )
                                        val isPeerOnline = arenaIsOnline(profile.lastSeenMs)
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = smile.cardSurface,
                                            border = BorderStroke(1.dp, smile.divider),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable { inspectPeerProfile = profile },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box {
                                                    ArenaAvatar(
                                                        displayName = profile.displayName,
                                                        avatarBase64 = profile.avatarBase64,
                                                        isPro = profile.isPro,
                                                        decorationUrl = decorUrl,
                                                        size = 48.dp,
                                                    )
                                                    if (isPeerOnline) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.BottomEnd)
                                                                .size(13.dp)
                                                                .clip(CircleShape)
                                                                .background(smile.cardSurface)
                                                                .padding(2.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(0xFF22C55E)),
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    ArenaNameplateBanner(
                                                        displayName = profile.displayName,
                                                        nameplateUrl = plateUrl,
                                                        isPro = profile.isPro,
                                                        showProBadge = false,
                                                        compact = true,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                    Text(
                                                        text = "@${profile.handle} • Tap to save nickname",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                IconButton(onClick = { onOpenDmWithProfile(profile) }) {
                                                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Message", tint = primary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (contacts.isEmpty() && dmPeerUids.isEmpty()) {
                                item(key = "contacts_empty") {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = smile.mutedPill.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                    ) {
                                        Text(
                                            text = "No saved contacts yet. Tap above to find a friend by their phone number or @username!",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(18.dp),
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

    if (showProfileDialog) {
        ArenaProfileSetupDialog(
            existingProfile = myProfile,
            defaultDisplayName = myDisplayName,
            isProActive = isProActive,
            isBusy = isBusy,
            isMandatoryFirstSetup = myProfile == null,
            cosmetics = cosmetics,
            cosmeticsLoaded = cosmeticsLoaded,
            userXp = userXp,
            userLevel = userLevel,
            userStreakDays = userStreakDays,
            xpHistory = xpHistory,
            todaySleepMinutes = todaySleepMinutes,
            avgSleepMinutes = avgSleepMinutes,
            followersCount = myUid?.let { followCountsByUid[it]?.first } ?: 0,
            followingCount = myUid?.let { followCountsByUid[it]?.second } ?: 0,
            autoReplyEnabled = autoReplyEnabled,
            autoReplyText = autoReplyText,
            autoReplyImageUrl = autoReplyImageUrl,
            onSaveAutoResponder = onSaveAutoResponder,
            onOpenSubscription = onOpenSubscription,
            onSaveStatus = onSaveStatus,
            onSaveProfile = onSaveProfile,
            onDismiss = { showProfileDialog = false },
        )
    }

    if (showMyStatusEditor && myProfile != null) {
        ArenaStatusEditorDialog(
            displayName = myProfile.displayName,
            avatarBase64 = myProfile.avatarBase64,
            isPro = isProActive,
            decorationUrl = CosmeticMediaSupport.resolveCosmeticSource(
                id = myProfile.avatarDecorationId,
                directUrl = myProfile.avatarDecorationUrl,
                cosmetics = cosmetics,
            ),
            initialEmoji = myProfile.statusEmoji,
            initialText = myProfile.statusText,
            initialVisibility = myProfile.statusVisibility,
            onSave = onSaveStatus,
            onDismiss = { showMyStatusEditor = false },
        )
    }

    if (showAddContactDialog) {
        AddArenaContactDialog(
            isBusy = isBusy,
            myUid = myUid.orEmpty(),
            arenaDirectory = arenaDirectory,
            contacts = contacts,
            cosmetics = cosmetics,
            onFindMember = onFindMember,
            onOpenPeerProfile = { profile, alreadySaved ->
                showAddContactDialog = false
                if (alreadySaved) {
                    onShowMessage("${profile.displayName} is already in your contacts (saved).")
                }
                inspectPeerProfile = profile
            },
            onSaveContact = { profile, nickname ->
                onSaveContactNickname(profile, nickname) { ok, _ ->
                    if (ok) {
                        showAddContactDialog = false
                        onOpenDmWithProfile(profile)
                    }
                }
            },
            onDismiss = { showAddContactDialog = false },
        )
    }

    activeEventDialog?.let { ev ->
        ArenaEventInteractiveDialog(
            event = ev,
            alreadyJoined = ev.id in joinedEventIds,
            onConfirmJoin = onJoinEvent,
            onOpenLounge = { onOpenChat(activeLoungeChatId, activeLoungeTitle, emptyList()) },
            onDismiss = { activeEventDialog = null },
        )
    }

    inspectPeerProfile?.let { peer ->
        LaunchedEffect(peer.userId) {
            if (peer.userId.isNotBlank()) {
                onLoadFollowCounts?.invoke(peer.userId)
            }
        }
        val peerFollowCounts = followCountsByUid[peer.userId]
        val savedNick = contacts.firstOrNull { it.contactUid == peer.userId }?.nickname.orEmpty()
        val isBlocked = peer.userId in blockedUsers
        ArenaPeerProfileDialog(
            peer = peer,
            cosmetics = cosmetics,
            initialNickname = savedNick,
            isMe = peer.userId == myUid,
            isBlocked = isBlocked,
            followersCount = peerFollowCounts?.first ?: 0,
            followingCount = peerFollowCounts?.second ?: 0,
            onSaveNickname = { nick ->
                onSaveContactNickname(peer, nick) { ok, _ ->
                    if (ok) inspectPeerProfile = null
                }
            },
            onDeleteContact = if (savedNick.isNotBlank()) {
                {
                    onDeleteContact(peer.userId)
                    inspectPeerProfile = null
                }
            } else null,
            onToggleBlock = {
                if (isBlocked) onUnblockUser(peer.userId)
                else onBlockUser(peer.userId, peer.displayName)
            },
            onReportUser = { reason, details ->
                onReportTarget(peer.userId, peer.displayName, "", "", "", reason, details)
            },
            onStartChat = {
                inspectPeerProfile = null
                onOpenDmWithProfile(peer)
            },
            onCopyFeedback = onShowMessage,
            onDismiss = { inspectPeerProfile = null },
        )
    }

    dmToDeleteConfirm?.let { (targetChatId, targetLabel) ->
        AlertDialog(
            onDismissRequest = { dmToDeleteConfirm = null },
            title = { Text("Delete Conversation?") },
            text = { Text("Delete your chat conversation with $targetLabel? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        dmToDeleteConfirm = null
                        onDeleteConversation(targetChatId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { dmToDeleteConfirm = null }) { Text("Cancel") }
            },
        )
    }

    eventRoomToDeleteConfirm?.let { (evtId, targetChatId, evtTitle) ->
        AlertDialog(
            onDismissRequest = { eventRoomToDeleteConfirm = null },
            title = { Text("Delete Ended Event?") },
            text = { Text("Permanently remove \"$evtTitle\" and all its messages?") },
            confirmButton = {
                Button(
                    onClick = {
                        eventRoomToDeleteConfirm = null
                        onDeleteEndedEvent(evtId, targetChatId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                ) { Text("Delete Forever", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { eventRoomToDeleteConfirm = null }) { Text("Cancel") }
            },
        )
    }

    if (showWallpaperDialog) {
        ArenaWallpaperStoreModal(
            selectedWallpaperId = wallpaperId,
            customWallpaperPath = customWallpaperPath,
            cloudWallpapers = cloudWallpapers,
            isProActive = isProActive,
            onSelectWallpaperId = { pickedId ->
                if (onSelectWallpaperId != null) {
                    onSelectWallpaperId(pickedId)
                } else {
                    onSelectWallpaper(ArenaWallpaperStyle.byId(pickedId))
                }
            },
            onPickCustomGalleryUri = onPickCustomGalleryUri,
            onDismiss = { showWallpaperDialog = false },
        )
    }
}

@Composable
private fun ArenaEventCard(
    title: String,
    subtitle: String,
    category: String,
    rewardLabel: String,
    coverImageUrl: String?,
    fallbackRes: Int,
    onClick: () -> Unit,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        shadowElevation = 2.dp,
        modifier = Modifier
            .width(292.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClick() },
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
            ) {
                if (!coverImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = coverImageUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Image(
                        painter = painterResource(id = fallbackRes),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.56f)),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(shape = RoundedCornerShape(50), color = Color(0xCC0F172A)) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = Color(0xFFD97706)) {
                        Text(
                            text = rewardLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AddArenaContactDialog(
    isBusy: Boolean,
    myUid: String,
    arenaDirectory: List<ArenaDirectoryMember>,
    contacts: List<ArenaContact>,
    cosmetics: List<ArenaCosmeticItem>,
    onFindMember: (String, (Result<ArenaUserProfile?>) -> Unit) -> Unit,
    onOpenPeerProfile: (profile: ArenaUserProfile, alreadySaved: Boolean) -> Unit,
    onSaveContact: (ArenaUserProfile, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var searchMode by remember { mutableIntStateOf(0) } // 0=Live Directory, 1=Phone/@Handle
    var query by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var foundProfile by remember { mutableStateOf<ArenaUserProfile?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val savedContactUids = remember(contacts) {
        contacts.map { it.contactUid }.toSet()
    }

    val filteredDirectory = remember(arenaDirectory, query, myUid) {
        val q = query.trim().lowercase().removePrefix("@")
        arenaDirectory
            .filter { it.userId != myUid }
            .filter {
                q.isEmpty() ||
                    it.displayName.lowercase().contains(q) ||
                    it.handle.lowercase().contains(q)
            }
            .take(50)
    }

    BackHandler(enabled = true) { onDismiss() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = tween(durationMillis = 300),
        ) + fadeIn(tween(200)),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(durationMillis = 220),
        ) + fadeOut(tween(150)),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("add_arena_contact_fullscreen"),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .widthIn(max = 600.dp)
                    .imePadding(),
            ) {
                // Full-screen slide-up top bar
                Surface(
                    color = smile.cardSurface,
                    border = BorderStroke(0.8.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("add_contact_close_button"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close contact search")
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Find & Add Friend",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                            Text(
                                text = "Tap anyone to view their full profile",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Live Search", "Phone / @Tag").forEachIndexed { idx, label ->
                            val active = searchMode == idx
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) primary else smile.mutedPill,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        searchMode = idx
                                        statusText = null
                                        foundProfile = null
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = {
                            Text(if (searchMode == 0) "Search name or @username" else "Phone or @username")
                        },
                        placeholder = {
                            Text(if (searchMode == 0) "Type to browse members..." else "+8801338602917 or @hanif")
                        },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("arena_find_contact_input"),
                    )

                    if (searchMode == 0) {
                        if (filteredDirectory.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "No matching members found. Try searching by phone number in the next tab.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(24.dp),
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(filteredDirectory, key = { it.userId }) { member ->
                                    val isAlreadySaved = member.userId in savedContactUids
                                    val serverCode = member.homeServerCode.ifBlank { member.countryCode }
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = smile.cardSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isAlreadySaved) smile.successIcon.copy(alpha = 0.45f) else smile.divider,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable {
                                                onOpenPeerProfile(member.toArenaProfile(), isAlreadySaved)
                                            }
                                            .testTag("arena_live_contact_row_${member.userId}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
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
                                                size = 46.dp,
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    Text(
                                                        text = member.displayName,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false),
                                                    )
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = "@${member.handle} • Lv. ${member.level}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    if (serverCode.isNotBlank()) {
                                                        CountryIllustrationBadge(countryCode = serverCode, size = 14.dp)
                                                    }
                                                }
                                            }
                                            if (isAlreadySaved) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = smile.successSoft,
                                                ) {
                                                    Text(
                                                        text = "Saved",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = smile.successIcon,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.ChevronRight,
                                                    contentDescription = "View profile",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                statusText = null
                                foundProfile = null
                                onFindMember(query) { res ->
                                    res.onSuccess { p ->
                                        foundProfile = p
                                        if (p == null) {
                                            statusText = "No Chat Arena member matched that number or @username yet."
                                        } else {
                                            nickname = p.displayName
                                        }
                                    }.onFailure { err ->
                                        statusText = err.message ?: "Search failed."
                                    }
                                }
                            },
                            enabled = !isBusy && query.isNotBlank(),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Find Friend", maxLines = 1, softWrap = false)
                        }

                        if (!statusText.isNullOrBlank()) {
                            Text(statusText!!, style = MaterialTheme.typography.bodySmall, color = smile.coralIcon)
                        }

                        foundProfile?.let { p ->
                            val alreadySaved = p.userId in savedContactUids
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = smile.cardSurface,
                                border = BorderStroke(1.dp, smile.divider),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenPeerProfile(p, alreadySaved) },
                                    ) {
                                        ArenaAvatar(
                                            displayName = p.displayName,
                                            avatarBase64 = p.avatarBase64,
                                            isPro = p.isPro,
                                            decorationUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                                id = p.avatarDecorationId,
                                                directUrl = p.avatarDecorationUrl,
                                                cosmetics = cosmetics,
                                            ),
                                            size = 48.dp,
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Text(p.displayName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            }
                                            Text(
                                                text = if (p.phoneNumber.isNotBlank()) "@${p.handle} • ${p.phoneNumber}" else "@${p.handle}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (alreadySaved) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = smile.successSoft,
                                            ) {
                                                Text(
                                                    text = "Saved",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = smile.successIcon,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (alreadySaved) {
                                        Text(
                                            text = "This person is already in your contacts (saved).",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = smile.successIcon,
                                        )
                                    }
                                    OutlinedTextField(
                                        value = nickname,
                                        onValueChange = { nickname = it.take(60) },
                                        label = { Text("Custom Nickname (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Button(
                                        onClick = { onSaveContact(p, nickname) },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                    ) {
                                        Text(
                                            text = if (alreadySaved) "Update & Chat" else "Save & Chat",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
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
}

@Composable
private fun ArenaPeerProfileDialog(
    peer: ArenaUserProfile,
    cosmetics: List<ArenaCosmeticItem>,
    initialNickname: String,
    isMe: Boolean,
    isBlocked: Boolean = false,
    followersCount: Int = 0,
    followingCount: Int = 0,
    onSaveNickname: (String) -> Unit,
    onDeleteContact: (() -> Unit)?,
    onToggleBlock: () -> Unit = {},
    onReportUser: (reason: String, details: String) -> Unit = { _, _ -> },
    onStartChat: () -> Unit,
    onCopyFeedback: (String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var nickname by remember(peer, initialNickname) { mutableStateOf(initialNickname) }
    var showReportDialog by remember { mutableStateOf(false) }

    val resolvedDesign = remember(peer, cosmetics) {
        CosmeticMediaSupport.resolveCosmeticSource(peer.profileDesignId, peer.profileDesignUrl, cosmetics)
    }
    val resolvedEffect = remember(peer, cosmetics) {
        CosmeticMediaSupport.resolveCosmeticSource(peer.profileEffectId, peer.profileEffectUrl, cosmetics)
    }
    val resolvedNameplate = remember(peer, cosmetics) {
        CosmeticMediaSupport.resolveCosmeticSource(peer.nameplateId, peer.nameplateUrl, cosmetics)
    }
    val resolvedDecoration = remember(peer, cosmetics) {
        CosmeticMediaSupport.resolveCosmeticSource(peer.avatarDecorationId, peer.avatarDecorationUrl, cosmetics)
    }
    val ringStyle = remember(peer.proRingStyle) { ArenaProRingStyle.byId(peer.proRingStyle) }
    val bannerGradient = remember(ringStyle, peer.isPro) {
        if (peer.isPro) {
            Brush.linearGradient(ringStyle.colors.map { Color(it).copy(alpha = 0.88f) } + listOf(Color(0xFF09090B)))
        } else {
            Brush.linearGradient(listOf(Color(0xFF27272A), Color(0xFF18181B), Color(0xFF09090B)))
        }
    }
    val serverCode = remember(peer.homeServerCode, peer.countryCode) {
        peer.homeServerCode.ifBlank { peer.countryCode }.uppercase()
    }
    val serverCountryLabel = remember(serverCode) {
        serverCode.takeIf { it.isNotBlank() }?.let { serverCountryName(it) }
    }
    var visible by remember(peer.userId) { mutableStateOf(false) }
    LaunchedEffect(peer.userId) { visible = true }

    BackHandler(enabled = true) { onDismiss() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = tween(durationMillis = 300),
        ) + fadeIn(tween(200)),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(durationMillis = 220),
        ) + fadeOut(tween(150)),
    ) {
        Surface(
            color = smile.cardSurface,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("arena_peer_profile_dialog"),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Full-card animated Profile Effect overlay (non-blocking)
                if (CosmeticMediaSupport.isValidCosmeticSource(resolvedEffect)) {
                    AnimatedCosmeticImage(
                        source = resolvedEffect,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.36f,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    // Full-bleed Discord-style Hero Banner + Overlapping Avatar (exact measured height, no bottom gap)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(208.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                                .align(Alignment.TopCenter)
                                .background(bannerGradient),
                        ) {
                            if (CosmeticMediaSupport.isValidCosmeticSource(resolvedDesign)) {
                                AnimatedCosmeticImage(
                                    source = resolvedDesign,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize(),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.22f),
                                                Color.Black.copy(alpha = 0.56f),
                                            ),
                                        ),
                                    ),
                            )
                            // Floating Close Button (48.dp touch target)
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.38f))
                                    .testTag("arena_peer_profile_close"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close profile",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            // Subtle country pill top-left
                            if (serverCountryLabel != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.Black.copy(alpha = 0.42f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f)),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(14.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
                                    ) {
                                        CountryIllustrationBadge(
                                            countryCode = serverCode,
                                            size = 18.dp,
                                        )
                                        Text(
                                            text = "Server: $serverCountryLabel",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }

                        // Overlapping Circular Avatar with Pro Ring + Anim + Animated APNG/WebP Decoration
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 18.dp)
                                .size(104.dp)
                                .clip(CircleShape)
                                .background(smile.cardSurface),
                            contentAlignment = Alignment.Center,
                        ) {
                            ArenaAvatar(
                                displayName = peer.displayName,
                                avatarBase64 = peer.avatarBase64,
                                isPro = peer.isPro,
                                ringStyleId = peer.proRingStyle,
                                animStyleId = peer.proAnimStyle,
                                decorationUrl = resolvedDecoration,
                                size = 92.dp,
                            )
                        }

                        if (peer.isPro && !CosmeticMediaSupport.isValidCosmeticSource(resolvedNameplate)) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 18.dp, bottom = 14.dp),
                            ) {
                                ArenaProBadgePill()
                            }
                        }
                    }

                    // Content Body flowing cleanly beneath overlapping avatar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Nameplate Banner or Clean Name + Handle
                        if (CosmeticMediaSupport.isValidCosmeticSource(resolvedNameplate)) {
                            ArenaNameplateBanner(
                                displayName = peer.displayName,
                                subtitle = "@${peer.handle}",
                                nameplateUrl = resolvedNameplate,
                                isPro = peer.isPro,
                                showProBadge = true,
                                compact = false,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = peer.displayName,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "@${peer.handle}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Username", "@${peer.handle}"))
                                            onCopyFeedback("Copied @${peer.handle}")
                                        },
                                        modifier = Modifier.testTag("arena_copy_peer_handle_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy username",
                                            tint = primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Presence pill + status thought bubble (bubble appears ONLY inside profile views)
                        val presenceText = arenaPresenceLabel(peer.lastSeenMs)
                        if (presenceText.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (arenaIsOnline(peer.lastSeenMs)) Color(0xFF22C55E) else MaterialTheme.colorScheme.outline),
                                )
                                Text(
                                    text = presenceText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (arenaIsOnline(peer.lastSeenMs)) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        val peerStatus = peer.activeStatus()
                        if (peerStatus != null) {
                            ArenaStatusThoughtBubble(
                                emoji = peerStatus.first,
                                text = peerStatus.second,
                                compact = false,
                            )
                        }

                        // Public Dream Guard & Automatic Sleep Monitor Stats (visible to everyone)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                Triple("PURE SLEEP", "${peer.pureSleepMinutes}m", primary),
                                Triple("DREAM COINS", "${peer.dreamCoins}", smile.amberIcon),
                                Triple("GUARDIAN", "Lv.${peer.guardianLevel}", smile.successIcon),
                            ).forEach { (label, value, tint) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = tint.copy(alpha = 0.11f),
                                    border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = tint,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.4.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                "TODAY SLEEP" to (if (peer.todaySleepMinutes > 0) FormatUtils.formatMinutesReadable(peer.todaySleepMinutes) else "—"),
                                "AVG SLEEP / DAY" to (if (peer.avgSleepMinutes > 0) FormatUtils.formatMinutesReadable(peer.avgSleepMinutes) else "—"),
                            ).forEach { (label, value) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = smile.blueSoft.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = primary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.4.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }

                        // Real Followers & Following Counts
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                "FOLLOWERS" to "$followersCount",
                                "FOLLOWING" to "$followingCount",
                            ).forEach { (label, value) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = smile.mutedPill.copy(alpha = 0.78f),
                                    border = BorderStroke(1.dp, smile.divider),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        // Rounded Tonal Member Details Card
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = smile.mutedPill.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "MEMBER INFO",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    ProfileInfoLine(Icons.Rounded.AlternateEmail, "@${peer.handle}")
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Username", "@${peer.handle}"))
                                            onCopyFeedback("Copied @${peer.handle}")
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy username",
                                            tint = primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                ProfileInfoLine(Icons.Rounded.Phone, peer.phoneNumber)
                                ProfileInfoLine(Icons.Rounded.CalendarMonth, "Date: ${peer.birthDate}")
                                if (peer.bio.isNotBlank()) {
                                    HorizontalDivider(color = smile.divider)
                                    Text(
                                        text = peer.bio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        // Custom Nickname Section for peers
                        if (!isMe) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = smile.mutedPill.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, smile.divider),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedTextField(
                                        value = nickname,
                                        onValueChange = { nickname = it.take(60) },
                                        label = { Text("Set Custom Nickname") },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        OutlinedButton(
                                            onClick = { onSaveNickname(nickname) },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.weight(1f).height(48.dp),
                                        ) {
                                            Text(
                                                text = "Save Nickname",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                        if (onDeleteContact != null) {
                                            IconButton(
                                                onClick = onDeleteContact,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(smile.coralSoft),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete contact",
                                                    tint = smile.coralIcon,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Safety controls: Block / Report
                        if (!isMe) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onToggleBlock,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isBlocked) primary.copy(alpha = 0.12f) else Color.Transparent,
                                        contentColor = if (isBlocked) primary else MaterialTheme.colorScheme.onSurface,
                                    ),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("arena_peer_block_button"),
                                ) {
                                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isBlocked) "Unblock" else "Block", fontWeight = if (isBlocked) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { showReportDialog = true },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = smile.coralIcon, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Report", color = smile.coralIcon, maxLines = 1, softWrap = false)
                                }
                            }
                        }

                        // Action Footer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(if (isMe) 1f else 0.42f)
                                    .height(48.dp),
                            ) {
                                Text("Close", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                            if (!isMe) {
                                Button(
                                    onClick = onStartChat,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                                    modifier = Modifier
                                        .weight(0.58f)
                                        .height(48.dp)
                                        .testTag("arena_peer_message_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Message", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showReportDialog) {
        ArenaReportDialog(
            targetName = peer.displayName,
            onSubmit = { reason, details ->
                showReportDialog = false
                onReportUser(reason, details)
            },
            onDismiss = { showReportDialog = false },
        )
    }
}

@Composable
private fun ProfileInfoLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

internal fun stripLeadingFlagEmoji(raw: String): String {
    var s = raw.trim()
    while (s.length >= 2) {
        val cp = s.codePointAt(0)
        // Regional indicator symbols U+1F1E6..U+1F1FF or globe emoji U+1F30D..U+1F310
        if (cp in 0x1F1E6..0x1F1FF || cp in 0x1F30D..0x1F310 || cp == 0xFE0F) {
            s = s.substring(Character.charCount(cp)).trimStart()
        } else {
            break
        }
    }
    return s
}

