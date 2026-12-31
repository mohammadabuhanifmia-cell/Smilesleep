package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.Image
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URL
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ARENA_REACTIONS
import com.example.data.ARENA_REPORT_REASONS
import com.example.data.ArenaAnnouncement
import com.example.data.ArenaContact
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaMessage
import com.example.data.ArenaStickerItem
import com.example.data.ArenaUserProfile
import com.example.data.ArenaWallpaperStyle
import com.example.data.FriendMemoryDuel
import com.example.data.arenaIsOnline
import com.example.data.arenaPresenceLabel
import com.example.data.isEventChatId
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.example.arena.RoboModerator
import com.example.data.ArenaCloudWallpaper
import com.example.data.isRegionalLoungeChatId
import com.example.ui.components.AnimatedBundledOrRemoteGif
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.ArenaDoodleWallpaperCanvas
import com.example.ui.components.ArenaEmojiStickerPicker
import com.example.ui.components.ArenaMessageActionSheet
import com.example.ui.components.ArenaMessageStatusTicks
import com.example.ui.components.ArenaNameplateBanner
import com.example.ui.components.ArenaVoiceNoteBubble
import com.example.ui.components.ArenaWallpaperStoreModal
import com.example.ui.components.ArenaWhatsAppLinkPreviewCard
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.components.CountryIllustrationBadge
import com.example.ui.components.extractFirstArenaUrl
import com.example.ui.components.serverCountryName
import com.example.ui.components.ForwardMessageModal
import com.example.ui.components.FriendDuelInviteConfirmDialog
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.components.VoiceNoteRecorderBar
import com.example.ui.theme.SmileTheme
import com.example.util.SubscriptionPricingHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArenaConversationScreen(
    chatId: String,
    roomTitle: String,
    peerProfile: ArenaUserProfile?,
    myProfile: ArenaUserProfile? = null,
    myUid: String,
    messages: List<ArenaMessage>,
    wallpaperId: String,
    isProActive: Boolean,
    isOnline: Boolean,
    isChatLoading: Boolean = false,
    isPeerProfileLoading: Boolean = false,
    cosmetics: List<ArenaCosmeticItem> = emptyList(),
    arenaDirectory: List<ArenaDirectoryMember> = emptyList(),
    peerProfilesCache: Map<String, ArenaUserProfile> = emptyMap(),
    contacts: List<ArenaContact> = emptyList(),
    blockedUids: Set<String> = emptySet(),
    activeRoomTypingByUid: Map<String, Long> = emptyMap(),
    loungeAnnouncement: ArenaAnnouncement? = null,
    activeLoungeCountryCode: String = "BD",
    onOpenSwitchRegion: () -> Unit = {},
    onBack: () -> Unit,
    onOpenPeerProfile: (String) -> Unit,
    onSendText: (text: String, replyTo: ArenaMessage?) -> Unit,
    onSendVoice: (base64: String, durationSec: Int, replyTo: ArenaMessage?) -> Unit = { _, _, _ -> },
    onSendSticker: (ArenaStickerItem, replyTo: ArenaMessage?) -> Unit = { _, _ -> },
    onTypingChanged: (Boolean) -> Unit = {},
    onSendChallenge: (title: String, reward: String) -> Unit = { _, _ -> },
    onEditMessage: (messageId: String, newText: String, allowEmpty: Boolean) -> Unit,
    onToggleReaction: (ArenaMessage, String) -> Unit,
    onDeleteForMe: (messageId: String) -> Unit,
    onDeleteForEveryone: (messageId: String) -> Unit,
    onReportMessage: (ArenaMessage, reason: String, details: String) -> Unit = { _, _, _ -> },
    onAcceptChallenge: (ArenaMessage) -> Unit,
    onCompleteChallenge: (ArenaMessage) -> Unit,
    onSelectWallpaper: (ArenaWallpaperStyle) -> Unit,
    onCopyFeedback: (String) -> Unit,
    activeEventRoom: com.example.data.ArenaChatRoom? = null,
    isAdminUser: Boolean = false,
    onEndEvent: (String) -> Unit = {},
    onDeleteEndedEvent: (eventId: String, chatId: String) -> Unit = { _, _ -> },
    onDeleteConversation: (String) -> Unit = {},
    onUnblockUser: (String) -> Unit = {},
    onBlockUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
    onTrustContact: (ArenaUserProfile) -> Unit = {},
    dmRooms: List<com.example.data.ArenaChatRoom> = emptyList(),
    onForwardMessage: (ArenaMessage, List<com.example.data.ArenaChatRoom>, List<ArenaUserProfile>) -> Unit = { _, _, _ -> },
    activeDuel: FriendMemoryDuel? = null,
    onInviteFriendDuel: (peerUid: String, peerName: String) -> Unit = { _, _ -> },
    onOpenFriendDuel: (String) -> Unit = {},
    onCancelFriendDuel: (FriendMemoryDuel) -> Unit = {},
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
    onNavigateToArenaEvents: () -> Unit = {},
    customWallpaperPath: String = "",
    cloudWallpapers: List<ArenaCloudWallpaper> = emptyList(),
    onSelectWallpaperId: ((String) -> Unit)? = null,
    onPickCustomGalleryUri: (Uri) -> Unit = {},
    onOpenSendGift: (ArenaUserProfile?) -> Unit = {},
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val wallpaper = remember(wallpaperId) { ArenaWallpaperStyle.byId(wallpaperId) }
    val listState = remember(chatId) { androidx.compose.foundation.lazy.LazyListState() }
    val coroutineScope = rememberCoroutineScope()

    var selectedMessageIds by remember(chatId) { mutableStateOf<Set<String>>(emptySet()) }
    var reactionTargetMsg by remember(chatId) { mutableStateOf<ArenaMessage?>(null) }
    var chatBoxTopInRoot by remember { mutableFloatStateOf(0f) }
    var chatBoxSize by remember { mutableStateOf(IntSize.Zero) }
    val messageBoundsInRoot = remember(chatId) { mutableStateMapOf<String, Rect>() }
    var showSelectionMoreMenu by remember { mutableStateOf(false) }
    var showDeleteSelectedDialog by remember { mutableStateOf(false) }
    var showEmojiTray by remember { mutableStateOf(false) }
    val starPrefs = remember(context) {
        context.getSharedPreferences("smilesleep_starred_msgs", Context.MODE_PRIVATE)
    }
    var starredMsgIds by remember(chatId) {
        mutableStateOf(starPrefs.getStringSet("stars_$chatId", emptySet())?.toSet() ?: emptySet())
    }

    BackHandler {
        when {
            selectedMessageIds.isNotEmpty() -> {
                selectedMessageIds = emptySet()
                showSelectionMoreMenu = false
            }
            showEmojiTray -> {
                showEmojiTray = false
                reactionTargetMsg = null
            }
            else -> onBack()
        }
    }

    var inputText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ArenaMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ArenaMessage?>(null) }
    var reportTargetMsg by remember { mutableStateOf<ArenaMessage?>(null) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var announcementExpanded by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showLoungeSheet by remember { mutableStateOf(false) }
    var showEventMembersSheet by remember { mutableStateOf(false) }
    var showEndEventConfirm by remember { mutableStateOf(false) }
    var showDeleteEventConfirm by remember { mutableStateOf(false) }
    var showDeleteChatConfirm by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showDuelInviteConfirm by remember { mutableStateOf(false) }
    var showRoboProfileDialog by remember { mutableStateOf(false) }
    var showClearRoboConfirm by remember { mutableStateOf(false) }
    var pendingMediaDraft by remember { mutableStateOf<ArenaMediaDraft?>(null) }
    var fullscreenImageMsg by remember { mutableStateOf<ArenaMessage?>(null) }
    var forwardTargetMsg by remember { mutableStateOf<ArenaMessage?>(null) }
    // Track newly arrived unread incoming messages for WhatsApp-style green highlight fade
    val initialMsgIds = remember(chatId) { mutableSetOf<String>() }
    var initialIdsCaptured by remember(chatId) { mutableStateOf(false) }
    val highlightedMsgIds = remember(chatId) { mutableStateMapOf<String, Boolean>() }
    LaunchedEffect(messages, chatId) {
        if (!initialIdsCaptured) {
            if (messages.isNotEmpty() || !isChatLoading) {
                initialMsgIds.addAll(messages.map { it.id })
                initialIdsCaptured = true
            }
        } else {
            val freshIncoming = messages.filter {
                it.id !in initialMsgIds &&
                    it.senderUid != myUid &&
                    !highlightedMsgIds.containsKey(it.id)
            }
            freshIncoming.forEach { msg ->
                initialMsgIds.add(msg.id)
                highlightedMsgIds[msg.id] = true
                coroutineScope.launch {
                    kotlinx.coroutines.delay(2400L)
                    highlightedMsgIds[msg.id] = false
                }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            showEmojiTray = false
            isRecordingVoice = true
        } else {
            onCopyFeedback("Microphone permission is needed for voice notes.")
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val draft = prepareImageMediaDraft(context, uri)
                if (draft != null) {
                    pendingMediaDraft = draft
                } else {
                    onCopyFeedback("Could not read selected image.")
                }
            }
        }
    }

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val result = prepareFileMediaDraft(context, uri)
                if (result.draft != null) {
                    pendingMediaDraft = result.draft
                } else {
                    onCopyFeedback(result.errorMessage ?: "Could not attach selected file.")
                }
            }
        }
    }

    val isGlobal = isRegionalLoungeChatId(chatId)
    val isEventChat = activeEventRoom != null || com.example.data.isEventChatId(chatId)
    val isEventEnded = isEventChat && activeEventRoom?.eventEnded == true
    val canEndEvent = isEventChat && !isEventEnded && (isAdminUser || activeEventRoom?.eventAdminUid == myUid)
    val canDeleteEvent = isEventChat && isEventEnded && (isAdminUser || activeEventRoom?.eventAdminUid == myUid)
    val isRoboChat = RoboModerator.isRoboChatId(chatId)
    val isPrivateDm = !isGlobal && !isEventChat && !isRoboChat
    val dmPeerUid = remember(peerProfile, chatId, myUid, isPrivateDm) {
        if (!isPrivateDm) null
        else peerProfile?.userId ?: chatId.removePrefix("dm_").split("_").firstOrNull { it.isNotBlank() && it != myUid }
    }
    val isPeerBlocked = dmPeerUid != null && dmPeerUid in blockedUids
    val loungeCode = remember(activeLoungeCountryCode) {
        activeLoungeCountryCode.ifBlank { "BD" }.uppercase()
    }
    val loungeCountryName = remember(loungeCode) { serverCountryName(loungeCode) }
    val loungeMembers = remember(arenaDirectory, activeLoungeCountryCode) {
        arenaDirectory.filter {
            it.homeServerCode.ifBlank { it.countryCode }.equals(activeLoungeCountryCode, ignoreCase = true)
        }
    }
    val imeVisible = androidx.compose.foundation.layout.WindowInsets.isImeVisible

    val visibleMessages = remember(messages, blockedUids, searchQuery) {
        val unblocked = if (blockedUids.isEmpty()) messages else messages.filter { it.senderUid !in blockedUids }
        val q = searchQuery.trim()
        if (q.isEmpty()) unblocked else unblocked.filter {
            it.text.contains(q, ignoreCase = true) ||
                it.senderName.contains(q, ignoreCase = true) ||
                it.challengeTitle.orEmpty().contains(q, ignoreCase = true)
        }
    }

    val selectedMessages = remember(visibleMessages, selectedMessageIds) {
        if (selectedMessageIds.isEmpty()) emptyList()
        else visibleMessages.filter { it.id in selectedMessageIds }
    }
    val singleSelectedMessage = selectedMessages.singleOrNull()
    val newest10MsgIds = remember(messages) {
        messages.sortedByDescending { it.createdAt }.take(10).map { it.id }.toSet()
    }

    var presenceNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(chatId) {
        while (true) {
            kotlinx.coroutines.delay(10_000L)
            presenceNowMs = System.currentTimeMillis()
        }
    }

    // Clock-skew-proof real-time typing tracker: tracks both wall-clock closeness and local monotonic observation
    DisposableEffect(chatId) {
        onDispose { onTypingChanged(false) }
    }
    var typingNowWallMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var typingNowMonoMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var hasSeenInitialTypingSnapshot by remember(chatId) { mutableStateOf(false) }
    val observedTypingByUid = remember(chatId) { mutableStateMapOf<String, Pair<Long, Long>>() }

    LaunchedEffect(activeRoomTypingByUid, chatId) {
        val nowWall = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime()
        typingNowWallMs = nowWall
        typingNowMonoMs = nowMono
        val activeUids = activeRoomTypingByUid.keys
        observedTypingByUid.keys.toList().forEach { k ->
            if (k !in activeUids) observedTypingByUid.remove(k)
        }
        activeRoomTypingByUid.forEach { (uid, remoteTs) ->
            if (remoteTs <= 0L) {
                observedTypingByUid.remove(uid)
            } else {
                val prev = observedTypingByUid[uid]
                if (!hasSeenInitialTypingSnapshot) {
                    // On initial room open, accept recent timestamps (within ±5m to accommodate minor clock skew)
                    if (kotlin.math.abs(nowWall - remoteTs) <= 300_000L) {
                        observedTypingByUid[uid] = remoteTs to nowMono
                    } else if (prev != null && prev.first != remoteTs) {
                        observedTypingByUid[uid] = remoteTs to nowMono
                    }
                } else {
                    // While live in chat, any new or updated typing timestamp triggers immediately regardless of device clock skew
                    if (prev == null || prev.first != remoteTs) {
                        observedTypingByUid[uid] = remoteTs to nowMono
                    }
                }
            }
        }
        hasSeenInitialTypingSnapshot = true
        if (activeRoomTypingByUid.isNotEmpty()) {
            while (true) {
                kotlinx.coroutines.delay(500L)
                typingNowWallMs = System.currentTimeMillis()
                typingNowMonoMs = SystemClock.elapsedRealtime()
            }
        }
    }

    val activeTypers = remember(activeRoomTypingByUid, myUid, blockedUids, typingNowWallMs, typingNowMonoMs, isGlobal) {
        if (isGlobal) emptyMap()
        else activeRoomTypingByUid.filter { (uid, ts) ->
            if (uid == myUid || uid in blockedUids || ts <= 0L) {
                false
            } else {
                val obs = observedTypingByUid[uid]
                val monoFresh = obs != null && obs.first == ts && (typingNowMonoMs - obs.second) in 0L..10_500L
                val wallFresh = (typingNowWallMs - ts) in -45_000L..10_500L
                monoFresh || wallFresh
            }
        }
    }
    val isPeerTyping = remember(activeTypers, dmPeerUid, isGlobal) {
        if (isGlobal) false else if (dmPeerUid != null) dmPeerUid in activeTypers else activeTypers.isNotEmpty()
    }
    val typingIndicatorLabel = remember(activeTypers, isEventChat, isPrivateDm, contacts, peerProfilesCache, arenaDirectory) {
        if (activeTypers.isEmpty()) ""
        else if (isPrivateDm) "typing…"
        else if (isEventChat) {
            val names = activeTypers.keys.map { uid ->
                contacts.firstOrNull { it.contactUid == uid }?.preferredName
                    ?: peerProfilesCache[uid]?.displayName
                    ?: arenaDirectory.firstOrNull { it.userId == uid }?.displayName
                    ?: "Member"
            }.distinct()
            when {
                names.size == 1 -> "${names.first()} is typing…"
                names.size == 2 -> "${names[0]} & ${names[1]} are typing…"
                else -> "${names.size} members are typing…"
            }
        } else ""
    }

    // Group messages with clean date separator headers (reversed for bottom-anchored LazyColumn)
    val timelineItems = remember(visibleMessages) { buildTimelineEntries(visibleMessages) }
    val reversedTimeline = remember(timelineItems) { timelineItems.asReversed() }
    val showJumpToBottom by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }
    var lastNewestMsgId by remember(chatId) { mutableStateOf(visibleMessages.lastOrNull()?.id) }

    LaunchedEffect(visibleMessages.lastOrNull()?.id, searchQuery) {
        val newest = visibleMessages.lastOrNull()
        val newestId = newest?.id
        if (searchQuery.isBlank() && newestId != null && newestId != lastNewestMsgId) {
            lastNewestMsgId = newestId
            if (newest.senderUid == myUid || listState.firstVisibleItemIndex <= 2) {
                runCatching { listState.scrollToItem(0) }
            }
        }
    }

    val density = LocalDensity.current
    var stableViewportHeightPx by remember { mutableLongStateOf(0L) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onSizeChanged { sz ->
                if (sz.height.toLong() > stableViewportHeightPx) {
                    stableViewportHeightPx = sz.height.toLong()
                }
            }
            .testTag("arena_conversation_screen"),
    ) {
        // Fixed full-viewport wallpaper layer outside imePadding so keyboard open/close NEVER shifts or squishes it
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .let { mod ->
                    if (stableViewportHeightPx > 0L) {
                        mod.height(with(density) { stableViewportHeightPx.toInt().toDp() })
                    } else {
                        mod.fillMaxSize()
                    }
                },
        ) {
            ArenaDoodleWallpaperCanvas(
                wallpaper = wallpaper,
                wallpaperId = wallpaperId,
                customWallpaperPath = customWallpaperPath,
                cloudWallpapers = cloudWallpapers,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
        ) {
        // Calm WhatsApp-style Top App Bar (switches to contextual action bar when a message is selected)
        Surface(
            color = smile.cardSurface,
            shadowElevation = 2.dp,
            border = BorderStroke(0.5.dp, smile.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (selectedMessages.isNotEmpty()) {
                val singleSel = singleSelectedMessage
                val nonDeletedSelected = selectedMessages.filter { !it.deletedForEveryone }
                val allStarred = nonDeletedSelected.isNotEmpty() && nonDeletedSelected.all { it.id in starredMsgIds }
                val copyableMessages = nonDeletedSelected.filter { it.text.isNotBlank() }
                val isOwnSingle = singleSel != null && singleSel.senderUid == myUid
                val hasDownloadableMedia = singleSel != null &&
                    (singleSel.messageType == "IMAGE" || singleSel.messageType == "FILE") &&
                    (!singleSel.mediaBase64.isNullOrBlank() || !singleSel.mediaUrl.isNullOrBlank())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp)
                        .testTag("arena_selection_action_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            selectedMessageIds = emptySet()
                            showSelectionMoreMenu = false
                        },
                        modifier = Modifier.testTag("arena_selection_close"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Clear selection",
                        )
                    }
                    Text(
                        text = "${selectedMessages.size}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    if (singleSel != null && !singleSel.deletedForEveryone) {
                        IconButton(
                            onClick = {
                                editingMessage = null
                                replyingTo = singleSel
                                selectedMessageIds = emptySet()
                            },
                            modifier = Modifier.testTag("arena_selection_reply"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = "Reply",
                            )
                        }
                    }
                    if (nonDeletedSelected.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val ids = nonDeletedSelected.map { it.id }.toSet()
                                val next = if (allStarred) starredMsgIds - ids else starredMsgIds + ids
                                starredMsgIds = next
                                starPrefs.edit().putStringSet("stars_$chatId", next).apply()
                                onCopyFeedback(if (allStarred) "Star removed" else if (ids.size > 1) "${ids.size} messages starred" else "Message starred")
                                selectedMessageIds = emptySet()
                            },
                            modifier = Modifier.testTag("arena_selection_star"),
                        ) {
                            Icon(
                                imageVector = if (allStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = if (allStarred) "Unstar selected" else "Star selected",
                                tint = if (allStarred) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    IconButton(
                        onClick = { showDeleteSelectedDialog = true },
                        modifier = Modifier.testTag("arena_selection_delete"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete selected",
                        )
                    }
                    if (singleSel != null && !singleSel.deletedForEveryone) {
                        IconButton(
                            onClick = {
                                forwardTargetMsg = singleSel
                                selectedMessageIds = emptySet()
                            },
                            modifier = Modifier.testTag("arena_selection_forward"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                                contentDescription = "Forward",
                            )
                        }
                    }
                    val hasMoreActions = copyableMessages.isNotEmpty() ||
                        (isOwnSingle && singleSel != null && !singleSel.deletedForEveryone && singleSel.messageType == "TEXT") ||
                        hasDownloadableMedia ||
                        (!isOwnSingle && singleSel != null && !singleSel.deletedForEveryone)
                    if (hasMoreActions) {
                        Box {
                            IconButton(
                                onClick = { showSelectionMoreMenu = true },
                                modifier = Modifier.testTag("arena_selection_more"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "More message options",
                                )
                            }
                            DropdownMenu(
                                expanded = showSelectionMoreMenu,
                                onDismissRequest = { showSelectionMoreMenu = false },
                            ) {
                                if (copyableMessages.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Copy") },
                                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            val joined = copyableMessages.joinToString("\n") { it.text }
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Message", joined))
                                            onCopyFeedback(if (copyableMessages.size > 1) "${copyableMessages.size} messages copied" else "Message copied")
                                            showSelectionMoreMenu = false
                                            selectedMessageIds = emptySet()
                                        },
                                    )
                                }
                                if (isOwnSingle && singleSel != null && !singleSel.deletedForEveryone && singleSel.messageType == "TEXT") {
                                    DropdownMenuItem(
                                        text = { Text("Edit") },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            replyingTo = null
                                            editingMessage = singleSel
                                            inputText = singleSel.text
                                            showSelectionMoreMenu = false
                                            selectedMessageIds = emptySet()
                                        },
                                    )
                                }
                                if (hasDownloadableMedia && singleSel != null) {
                                    DropdownMenuItem(
                                        text = { Text("Save Media") },
                                        leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            val target = singleSel
                                            showSelectionMoreMenu = false
                                            selectedMessageIds = emptySet()
                                            coroutineScope.launch {
                                                saveArenaMediaToDevice(context, target, onCopyFeedback)
                                            }
                                        },
                                    )
                                }
                                if (!isOwnSingle && singleSel != null && !singleSel.deletedForEveryone) {
                                    DropdownMenuItem(
                                        text = { Text("Report", color = Color(0xFFDC2626)) },
                                        leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            reportTargetMsg = singleSel
                                            showSelectionMoreMenu = false
                                            selectedMessageIds = emptySet()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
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
                            when {
                                isRoboChat -> showRoboProfileDialog = true
                                isGlobal -> showLoungeSheet = true
                                isEventChat -> showEventMembersSheet = true
                                else -> peerProfile?.userId?.let(onOpenPeerProfile)
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("arena_conversation_header"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isGlobal) {
                        CountryIllustrationBadge(
                            countryCode = loungeCode,
                            size = 42.dp,
                        )
                    } else if (isEventChat) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(smile.mutedPill),
                            contentAlignment = Alignment.Center,
                        ) {
                            val coverUrl = activeEventRoom?.eventImageUrl.orEmpty()
                            if (coverUrl.startsWith("https://")) {
                                coil.compose.AsyncImage(
                                    model = coverUrl,
                                    contentDescription = roomTitle,
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = primary)
                            }
                        }
                    } else if (isRoboChat) {
                        val roboOnline = RoboModerator.isRoboOnline(presenceNowMs)
                        Box {
                            ArenaAvatar(
                                displayName = RoboModerator.ROBO_NAME,
                                avatarBase64 = null,
                                avatarUrl = RoboModerator.ROBO_LOGO_URL,
                                decorationUrl = RoboModerator.ROBO_DECORATION_URL,
                                isPro = true,
                                size = 42.dp,
                            )
                            if (roboOnline) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(smile.cardSurface)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E)),
                                )
                            }
                        }
                    } else if (isPeerProfileLoading && peerProfile == null) {
                        ShimmerSkeletonBox(
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                        )
                    } else {
                        Box {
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
                            val peerLastSeen = peerProfile?.lastSeenMs
                                ?: peerProfile?.userId?.let { pid -> arenaDirectory.firstOrNull { it.userId == pid }?.lastSeenMs }
                                ?: 0L
                            if (arenaIsOnline(peerLastSeen, presenceNowMs)) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(smile.cardSurface)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E)),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (!isGlobal && !isEventChat && !isRoboChat && isPeerProfileLoading && peerProfile == null) {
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
                                    text = when {
                                        isRoboChat -> RoboModerator.ROBO_NAME
                                        isGlobal -> stripLeadingFlagEmoji(roomTitle).ifBlank { "$loungeCountryName Lounge" }
                                        else -> roomTitle
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (isRoboChat) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = smile.mutedPill,
                                    ) {
                                        Text(
                                            text = RoboModerator.ROBO_BADGE,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.5.sp,
                                            ),
                                            color = primary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            val peerLastSeen = peerProfile?.lastSeenMs
                                ?: peerProfile?.userId?.let { pid -> arenaDirectory.firstOrNull { it.userId == pid }?.lastSeenMs }
                                ?: 0L
                            val presenceText = if (isRoboChat) {
                                RoboModerator.roboPresenceLabel(presenceNowMs)
                            } else {
                                arenaPresenceLabel(peerLastSeen, presenceNowMs)
                            }
                            val evtCount = activeEventRoom?.memberUids?.size ?: 0
                            val showLiveTyping = typingIndicatorLabel.isNotEmpty()
                            val subtitleText = when {
                                isGlobal -> "${loungeMembers.size} member${if (loungeMembers.size == 1) "" else "s"} • Tap for info"
                                isEventChat && isEventEnded -> "This event has ended • $evtCount members"
                                isEventChat && showLiveTyping -> typingIndicatorLabel
                                isEventChat -> "$evtCount member${if (evtCount == 1) "" else "s"} • Tap for members"
                                isRoboChat && showLiveTyping -> "typing…"
                                isRoboChat -> presenceText
                                isPeerTyping -> typingIndicatorLabel.ifEmpty { "typing…" }
                                presenceText.isNotEmpty() -> presenceText
                                peerProfile != null -> "@${peerProfile.handle}"
                                else -> "Private Smilesleep Chat"
                            }
                            val subtitleColor = when {
                                isEventChat && isEventEnded -> Color(0xFFDC2626)
                                showLiveTyping -> Color(0xFF25D366)
                                isRoboChat && RoboModerator.isRoboOnline(presenceNowMs) -> Color(0xFF16A34A)
                                !isGlobal && !isEventChat && !isRoboChat && arenaIsOnline(peerLastSeen, presenceNowMs) -> Color(0xFF16A34A)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            AnimatedContent(
                                targetState = subtitleText to subtitleColor,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(180))
                                },
                                label = "presence_crossfade",
                            ) { (label, color) ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = color,
                                    fontWeight = if (showLiveTyping || label == "Online") FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (canEndEvent) {
                    TextButton(
                        onClick = { showEndEventConfirm = true },
                        modifier = Modifier.testTag("arena_end_event_button"),
                    ) {
                        Text(
                            text = "End",
                            color = Color(0xFFDC2626),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                } else if (canDeleteEvent) {
                    IconButton(
                        onClick = { showDeleteEventConfirm = true },
                        modifier = Modifier.testTag("arena_delete_event_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete event",
                            tint = Color(0xFFDC2626),
                        )
                    }
                } else if (isRoboChat) {
                    IconButton(
                        onClick = { showClearRoboConfirm = true },
                        modifier = Modifier.testTag("arena_clear_robo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear Robo chat and start fresh",
                            tint = primary,
                        )
                    }
                } else if (isPrivateDm) {
                    IconButton(
                        onClick = { showDeleteChatConfirm = true },
                        modifier = Modifier.testTag("arena_delete_dm_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete conversation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                IconButton(
                    onClick = {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar) searchQuery = ""
                    },
                    modifier = Modifier.testTag("arena_chat_search_toggle"),
                ) {
                    Icon(
                        imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search messages",
                        tint = if (showSearchBar) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
        }

        // Luxury Event Banner right inside Event Group Chat (hides automatically when keyboard opens)
        AnimatedVisibility(
            visible = isEventChat && !imeVisible,
            enter = fadeIn(tween(180)) + androidx.compose.animation.expandVertically(tween(200)),
            exit = fadeOut(tween(140)) + androidx.compose.animation.shrinkVertically(tween(180)),
        ) {
            val evtMemberCount = activeEventRoom?.memberUids?.size ?: 1
            val evtCoverUrl = activeEventRoom?.eventImageUrl
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    1.dp,
                    if (isEventEnded) Color(0xFFDC2626).copy(alpha = 0.35f) else Color(0xFFD97706).copy(alpha = 0.45f),
                ),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .height(112.dp)
                    .clickable { showEventMembersSheet = true }
                    .testTag("arena_luxury_event_banner"),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (!evtCoverUrl.isNullOrBlank() && evtCoverUrl.startsWith("https://")) {
                        AsyncImage(
                            model = evtCoverUrl,
                            contentDescription = roomTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_arena_hero),
                            contentDescription = roomTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xE60B1120),
                                        Color(0xB80F172A),
                                        Color(0x4D1E293B),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .fillMaxWidth(0.76f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isEventEnded) Color(0xFFDC2626) else Color(0xFFD97706),
                            ) {
                                Text(
                                    text = if (isEventEnded) "ENDED" else "LIVE EVENT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = "$evtMemberCount members",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = activeEventRoom?.title?.ifBlank { roomTitle } ?: roomTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isEventEnded) {
                                "This community event has concluded."
                            } else {
                                "Community Lounge • Tap to view members"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (canDeleteEvent) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFDC2626),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 12.dp)
                                .clickable { showDeleteEventConfirm = true },
                        ) {
                            Text(
                                text = "Delete",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        // Active Live Friend Duel Invite / Resume Banner
        if (activeDuel != null && (activeDuel.status == "invited" || activeDuel.status == "playing")) {
            val isHost = activeDuel.hostUid == myUid
            val otherName = if (isHost) activeDuel.guestName else activeDuel.hostName
            Surface(
                color = smile.mutedPill,
                border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenFriendDuel(activeDuel.id) }
                    .testTag("arena_active_duel_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeDuel.status == "playing") {
                                "Live Memory Duel • ${if (activeDuel.turnUid == myUid) "Your Turn!" else "$otherName's Turn"}"
                            } else if (isHost) {
                                "Waiting for $otherName to join…"
                            } else {
                                "$otherName invited you to play!"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Tap to ${if (activeDuel.status == "invited" && !isHost) "confirm & play live" else "open board"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = primary,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primary,
                    ) {
                        Text(
                            text = if (activeDuel.status == "invited" && !isHost) "Play" else "Open",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    IconButton(
                        onClick = { onCancelFriendDuel(activeDuel) },
                        modifier = Modifier.testTag("arena_cancel_duel_banner_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel duel invite",
                            tint = Color(0xFFDC2626),
                        )
                    }
                }
            }
        }

        // Toggleable Message Search Bar
        if (showSearchBar) {
            Surface(
                color = smile.cardSurface,
                border = BorderStroke(0.5.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(18.dp),
                    )
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(primary),
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp)
                            .testTag("arena_chat_search_input"),
                        decorationBox = { inner ->
                            Box {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search messages in this chat…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (searchQuery.isNotEmpty()) {
                        Text(
                            text = "${visibleMessages.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = primary,
                        )
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Admin-Pinned Collapsible Lounge Announcement Banner
        if (isGlobal && loungeAnnouncement != null) {
            Surface(
                color = smile.mutedPill,
                border = BorderStroke(0.5.dp, primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { announcementExpanded = !announcementExpanded }
                    .testTag("arena_pinned_announcement_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = loungeAnnouncement.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = loungeAnnouncement.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (announcementExpanded) 12 else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = if (announcementExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Expand announcement",
                        tint = primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Chat Canvas (transparent so fixed viewport wallpaper stays rock-solid when keyboard opens)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    chatBoxTopInRoot = coords.positionInRoot().y
                    chatBoxSize = coords.size
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = selectedMessageIds.isNotEmpty(),
                ) {
                    selectedMessageIds = emptySet()
                    showSelectionMoreMenu = false
                },
        ) {
            if (isChatLoading && visibleMessages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("arena_chat_loading_overlay"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (smile.isNight) Color(0xE0162032) else Color(0xECFFFFFF),
                        border = BorderStroke(1.dp, smile.divider),
                        shadowElevation = 6.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 26.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AnimatedBundledOrRemoteGif(
                                drawableName = "anim_chat_loading",
                                fallbackUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq6tlKEJ0ctDLClpg57WVnIzUFZSmRX9Oajwfq",
                                contentDescription = "Loading chat",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(144.dp),
                            )
                            Text(
                                text = "Loading chat…",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Live WhatsApp-style animated 3-dot typing bubble at the bottom of the chat
                    if (!isGlobal && !isEventEnded && !isPeerBlocked && searchQuery.isBlank() &&
                        (isPeerTyping || (isEventChat && activeTypers.isNotEmpty()))
                    ) {
                        item(key = "arena_live_typing_bubble") {
                            ArenaWhatsAppTypingBubble(
                                senderHint = if (isEventChat) typingIndicatorLabel else null,
                            )
                        }
                    }
                    items(
                        items = reversedTimeline,
                        key = { entry ->
                            when (entry) {
                                is ArenaTimelineItem.DateHeader -> "date_${entry.label}"
                                is ArenaTimelineItem.MsgItem -> entry.message.id
                            }
                        },
                    ) { entry ->
                        when (entry) {
                            is ArenaTimelineItem.DateHeader -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (smile.isNight) Color(0xE01F2C34) else Color(0xF5FFFFFF),
                                        shadowElevation = 1.dp,
                                    ) {
                                        Text(
                                            text = entry.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.sp,
                                            ),
                                            color = if (smile.isNight) Color(0xFF94A3B8) else Color(0xFF54656F),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                            is ArenaTimelineItem.MsgItem -> {
                                val msg = entry.message
                                val isOwn = msg.senderUid == myUid
                                val cachedSender = peerProfilesCache[msg.senderUid]
                                val dirSender = arenaDirectory.firstOrNull { it.userId == msg.senderUid }
                                val contactSender = contacts.firstOrNull { it.contactUid == msg.senderUid }
                                val resolvedName = (if (isOwn) myProfile?.displayName?.takeIf { it.isNotBlank() } else null)
                                    ?: contactSender?.preferredName
                                    ?: cachedSender?.displayName?.takeIf { it.isNotBlank() }
                                    ?: dirSender?.displayName?.takeIf { it.isNotBlank() }
                                    ?: msg.senderName
                                val resolvedAvatar = (if (isOwn) myProfile?.avatarBase64?.takeIf { it.isNotBlank() } else null)
                                    ?: cachedSender?.avatarBase64
                                    ?: dirSender?.avatarBase64
                                    ?: contactSender?.avatarBase64
                                    ?: msg.senderAvatarBase64
                                val resolvedIsPro = cachedSender?.isPro ?: dirSender?.isPro ?: contactSender?.isPro ?: msg.senderIsPro
                                val resolvedRing = cachedSender?.proRingStyle ?: contactSender?.proRingStyle ?: msg.senderProRingStyle ?: "classic"
                                val resolvedAnim = cachedSender?.proAnimStyle ?: contactSender?.proAnimStyle ?: msg.senderProAnimStyle ?: "none"
                                val resolvedDecor = CosmeticMediaSupport.resolveCosmeticSource(
                                    id = cachedSender?.avatarDecorationId ?: dirSender?.avatarDecorationId,
                                    directUrl = cachedSender?.avatarDecorationUrl ?: dirSender?.avatarDecorationUrl ?: contactSender?.avatarDecorationUrl ?: msg.senderAvatarDecorationUrl,
                                    cosmetics = cosmetics,
                                )
                                val resolvedPlate = CosmeticMediaSupport.resolveCosmeticSource(
                                    id = cachedSender?.nameplateId ?: dirSender?.nameplateId,
                                    directUrl = cachedSender?.nameplateUrl ?: dirSender?.nameplateUrl ?: contactSender?.nameplateUrl ?: msg.senderNameplateUrl,
                                    cosmetics = cosmetics,
                                )
                                val resolvedOnline = arenaIsOnline(
                                    cachedSender?.lastSeenMs ?: dirSender?.lastSeenMs ?: 0L,
                                    presenceNowMs,
                                )
                                ArenaMessageBubble(
                                    message = msg,
                                    isOwn = isOwn,
                                    showTail = entry.showTail,
                                    isGlobalRoom = isGlobal || isEventChat,
                                    showSenderHeader = isGlobal || isEventChat,
                                    peerUid = peerProfile?.userId,
                                    myUid = myUid,
                                    senderDisplayName = resolvedName,
                                    senderAvatarBase64 = resolvedAvatar,
                                    senderIsPro = resolvedIsPro,
                                    senderRingStyle = resolvedRing,
                                    senderAnimStyle = resolvedAnim,
                                    senderDecorationUrl = resolvedDecor,
                                    senderNameplateUrl = resolvedPlate,
                                    senderIsOnline = resolvedOnline,
                                    isNewHighlight = highlightedMsgIds[msg.id] == true,
                                    isSelected = msg.id in selectedMessageIds,
                                    isSelectionActive = selectedMessageIds.isNotEmpty(),
                                    onReportBubbleBounds = { rect -> messageBoundsInRoot[msg.id] = rect },
                                    onSwipeReply = {
                                        if (!msg.deletedForEveryone) {
                                            editingMessage = null
                                            replyingTo = msg
                                        }
                                    },
                                    onTapBubble = {
                                        if (selectedMessageIds.isNotEmpty()) {
                                            showSelectionMoreMenu = false
                                            selectedMessageIds = if (msg.id in selectedMessageIds) {
                                                selectedMessageIds - msg.id
                                            } else {
                                                selectedMessageIds + msg.id
                                            }
                                        }
                                    },
                                    onLongPress = {
                                        showSelectionMoreMenu = false
                                        reactionTargetMsg = null
                                        selectedMessageIds = if (msg.id in selectedMessageIds) {
                                            selectedMessageIds - msg.id
                                        } else {
                                            selectedMessageIds + msg.id
                                        }
                                    },
                                    onSenderClick = {
                                        if (RoboModerator.isRoboUid(msg.senderUid)) {
                                            showRoboProfileDialog = true
                                        } else {
                                            onOpenPeerProfile(msg.senderUid)
                                        }
                                    },
                                    onOpenAiAssistant = onOpenAiAssistant,
                                    onOpenImageViewer = { fullscreenImageMsg = msg },
                                    onDownloadFile = {
                                        coroutineScope.launch {
                                            saveArenaMediaToDevice(context, msg, onCopyFeedback)
                                        }
                                    },
                                    onNavigateActionRoute = { route ->
                                        when (route) {
                                            "SETTINGS_UPDATE" -> onNavigateToUpdate()
                                            "ARENA_EVENTS" -> onNavigateToArenaEvents()
                                        }
                                    },
                                    onAcceptChallenge = { onAcceptChallenge(msg) },
                                    onCompleteChallenge = { onCompleteChallenge(msg) },
                                )
                            }
                        }
                    }

                    // Unknown Contact Trust Card (shown at top of DM when peer is not yet saved/trusted)
                    if (!isGlobal && !isEventChat && !isRoboChat && peerProfile != null) {
                        val isTrustedContact = contacts.any { it.contactUid == peerProfile.userId }
                        val isBlocked = peerProfile.userId in blockedUids
                        if (!isTrustedContact && !isBlocked) {
                            item(key = "unknown_contact_trust_card") {
                                UnknownContactTrustCard(
                                    peerProfile = peerProfile,
                                    onTrust = { onTrustContact(peerProfile) },
                                    onBlock = { onBlockUser(peerProfile.userId, peerProfile.displayName) },
                                    onViewProfile = { onOpenPeerProfile(peerProfile.userId) },
                                )
                            }
                        }
                    }

                    // Rendered at the very top of history in reverseLayout = true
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
                                        text = when {
                                            isGlobal -> "Smilesleep Safe Lounge — Kind sleep support, dhikr, & healthy nightly challenges."
                                            isEventChat -> "Event Group Chat — Safe Smilesleep event space for all joined members."
                                            isRoboChat -> "Official Robo Updates Channel — App updates, new events, and notices. Not for chatting."
                                            else -> "Private Smilesleep Chat — Only you and $roomTitle can view these messages."
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showJumpToBottom && !isChatLoading) {
                Surface(
                    shape = CircleShape,
                    color = smile.cardSurface,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 12.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            coroutineScope.launch {
                                runCatching { listState.animateScrollToItem(0) }
                            }
                        }
                        .testTag("arena_scroll_to_bottom_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Jump to latest message",
                            tint = primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // WhatsApp-style floating emoji reaction pill bar anchored right above the selected message
            val anchorMsg = singleSelectedMessage?.takeIf { !it.deletedForEveryone && !showDeleteSelectedDialog }
            val bubbleRect = anchorMsg?.let { messageBoundsInRoot[it.id] }
            val pillHeightPx = with(density) { 58.dp.toPx() }
            val pillMarginPx = with(density) { 8.dp.toPx() }
            val minTopPx = with(density) { 8.dp.toPx() }
            val maxTopPx = (chatBoxSize.height.toFloat() - pillHeightPx - minTopPx).coerceAtLeast(minTopPx)
            val pillOffsetY = if (bubbleRect != null && chatBoxSize.height > 0) {
                val relTop = bubbleRect.top - chatBoxTopInRoot
                val relBottom = bubbleRect.bottom - chatBoxTopInRoot
                val aboveY = relTop - pillHeightPx - pillMarginPx
                val targetY = if (aboveY >= minTopPx) aboveY else relBottom + pillMarginPx
                targetY.coerceIn(minTopPx, maxTopPx).roundToInt()
            } else {
                minTopPx.roundToInt()
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = anchorMsg != null && bubbleRect != null,
                enter = fadeIn(tween(150)) + expandVertically(tween(160)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(140)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, pillOffsetY) }
                    .padding(horizontal = 12.dp),
            ) {
                val quickReactions = remember { listOf("👍", "❤️", "😂", "😮", "😢", "🙏", "🎉") }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = smile.cardSurface,
                    shadowElevation = 8.dp,
                    border = BorderStroke(0.6.dp, smile.divider),
                    modifier = Modifier.testTag("arena_floating_reaction_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 460.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        quickReactions.forEach { emoji ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        anchorMsg?.let { onToggleReaction(it, emoji) }
                                        selectedMessageIds = emptySet()
                                    },
                            ) {
                                Text(text = emoji, fontSize = 22.sp)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    reactionTargetMsg = anchorMsg
                                    selectedMessageIds = emptySet()
                                    showSelectionMoreMenu = false
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    showEmojiTray = true
                                }
                                .testTag("arena_reaction_more_button"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(smile.mutedPill),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Choose emoji reaction",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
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

        // Tabbed Animated Noto Emoji, Classic Emoji & Calm Sticker Grid
        if (!isEventEnded && showEmojiTray && !isRecordingVoice) {
            ArenaEmojiStickerPicker(
                isReactionMode = reactionTargetMsg != null,
                onInsertEmoji = { emoji ->
                    val reactTarget = reactionTargetMsg
                    if (reactTarget != null) {
                        onToggleReaction(reactTarget, emoji)
                        reactionTargetMsg = null
                        showEmojiTray = false
                    } else {
                        inputText += emoji
                    }
                },
                onSendSticker = { sticker ->
                    val reactTarget = reactionTargetMsg
                    if (reactTarget != null) {
                        onToggleReaction(reactTarget, sticker.altEmoji)
                        reactionTargetMsg = null
                        showEmojiTray = false
                    } else {
                        onSendSticker(sticker, replyingTo)
                        replyingTo = null
                        showEmojiTray = false
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }
                },
                onDismiss = {
                    reactionTargetMsg = null
                    showEmojiTray = false
                },
            )
        }

        // Inline @mention autocomplete strip for Regional & Global Lounges
        val mentionToken = remember(inputText, isGlobal) {
            if (!isGlobal) null
            else Regex("(?:^|\\s)@([a-zA-Z0-9_]*)$").find(inputText)?.groupValues?.getOrNull(1)
        }
        val mentionSuggestions = remember(mentionToken, arenaDirectory, myUid) {
            if (mentionToken == null) emptyList()
            else {
                val q = mentionToken.lowercase()
                val members = arenaDirectory
                    .filter { it.userId != myUid }
                    .filter {
                        q.isEmpty() ||
                            it.handle.lowercase().contains(q) ||
                            it.displayName.lowercase().contains(q)
                    }
                    .take(5)
                buildList {
                    if (q.isEmpty() || "all".startsWith(q)) {
                        add("@all" to "Notify everyone (1x/day)")
                    }
                    members.forEach { m ->
                        add("@${m.handle}" to m.displayName)
                    }
                }
            }
        }
        if (isGlobal && mentionSuggestions.isNotEmpty() && !isEventEnded && !isPeerBlocked) {
            Surface(
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    mentionSuggestions.forEach { (tag, subtitle) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    inputText = inputText.replace(
                                        Regex("@([a-zA-Z0-9_]*)$"),
                                        "$tag ",
                                    )
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = primary,
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Composer Pill OR Live Voice Recorder Bar OR Locked Event Ended / Blocked Banner
        val isTempBlockedHere = (isGlobal || isEventChat) && !arenaModPermBlocked && arenaModBlockUntilMs > presenceNowMs
        val isPermBlockedHere = (isGlobal || isEventChat) && arenaModPermBlocked
        if (isEventEnded) {
            Surface(
                color = Color(0xFFDC2626).copy(alpha = 0.1f),
                border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.28f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "This event has ended. Messaging is closed.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFDC2626),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        } else if (isPermBlockedHere || isTempBlockedHere) {
            Surface(
                color = Color(0xFFDC2626).copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.30f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("arena_mod_block_banner"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (isPermBlockedHere) {
                            "You are permanently blocked from Global & Event chats until an Admin approves your unblock request."
                        } else {
                            "Temporarily blocked from Global & Event chats (${RoboModerator.formatDurationRemaining(arenaModBlockUntilMs - presenceNowMs)} left)."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFDC2626),
                        textAlign = TextAlign.Center,
                    )
                    if (isPermBlockedHere) {
                        Button(
                            onClick = onRequestUnblock,
                            enabled = !arenaModUnblockRequested,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = primary),
                            modifier = Modifier.height(48.dp).testTag("arena_request_unblock_btn"),
                        ) {
                            Text(
                                text = if (arenaModUnblockRequested) "Unblock Request Sent" else "Request Unblock from Admin",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        } else if (isPeerBlocked && dmPeerUid != null) {
            Surface(
                color = Color(0xFFDC2626).copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.28f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("arena_blocked_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "You blocked this user.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onUnblockUser(dmPeerUid) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = primary),
                        modifier = Modifier.height(40.dp).testTag("arena_unblock_banner_button"),
                    ) {
                        Text("Unblock", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        } else if (isRoboChat) {
            Surface(
                color = Color.White,
                border = BorderStroke(0.8.dp, Color(0xFFE2E8F0)),
                shadowElevation = 1.dp,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("arena_robo_closed_notice_bar"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Official updates only • Replies aren't supported here",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = Color(0xFF334155),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primary,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenAiAssistant() }
                            .testTag("arena_robo_bar_ai_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Smilesleep AI",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        } else if (isRecordingVoice) {
            VoiceNoteRecorderBar(
                onSendVoice = { b64, durSec ->
                    isRecordingVoice = false
                    onSendVoice(b64, durSec, replyingTo)
                    replyingTo = null
                },
                onCancel = { isRecordingVoice = false },
                onError = onCopyFeedback,
            )
        } else {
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
                            IconButton(
                                onClick = {
                                    reactionTargetMsg = null
                                    val opening = !showEmojiTray
                                    showEmojiTray = opening
                                    if (opening) {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                    }
                                },
                                modifier = Modifier.testTag("arena_emoji_toggle_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEmotions,
                                    contentDescription = "Toggle emojis and stickers",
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
                                    onValueChange = { next ->
                                        inputText = next
                                        onTypingChanged(next.isNotBlank())
                                    },
                                    maxLines = 5,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = 6.dp)
                                        .testTag("arena_message_input"),
                                )
                            }
                            // WhatsApp-style + attach menu in all chats (Photo, File, plus Duel in 1-on-1 DMs)
                            Box {
                                IconButton(
                                    onClick = { showAttachMenu = true },
                                    modifier = Modifier.testTag("arena_attach_options_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddCircleOutline,
                                        contentDescription = "Attach image, file, or activity",
                                        tint = primary,
                                    )
                                }
                                DropdownMenu(
                                    expanded = showAttachMenu,
                                    onDismissRequest = { showAttachMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Photo / Image", fontWeight = FontWeight.SemiBold) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Image, contentDescription = null, tint = primary)
                                        },
                                        onClick = {
                                            showAttachMenu = false
                                            pickImageLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                        modifier = Modifier.testTag("arena_option_send_image"),
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Document / File", fontWeight = FontWeight.SemiBold) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = primary)
                                        },
                                        onClick = {
                                            showAttachMenu = false
                                            pickFileLauncher.launch(arrayOf("*/*"))
                                        },
                                        modifier = Modifier.testTag("arena_option_send_file"),
                                    )
                                    if (isPrivateDm && peerProfile != null) {
                                        DropdownMenuItem(
                                            text = { Text("Play Memory Duel", fontWeight = FontWeight.SemiBold) },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = primary)
                                            },
                                            onClick = {
                                                showAttachMenu = false
                                                showDuelInviteConfirm = true
                                            },
                                            modifier = Modifier.testTag("arena_option_play_duel"),
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Send Gift", fontWeight = FontWeight.SemiBold) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = primary)
                                        },
                                        onClick = {
                                            showAttachMenu = false
                                            onOpenSendGift(if (isPrivateDm) peerProfile else null)
                                        },
                                        modifier = Modifier.testTag("arena_option_send_gift"),
                                    )
                                }
                            }
                        }
                    }

                    val hasText = inputText.trim().isNotEmpty()
                    Surface(
                        shape = CircleShape,
                        color = primary,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (!hasText) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        showEmojiTray = false
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        isRecordingVoice = true
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                    return@clickable
                                }
                                val clean = inputText.trim()
                                val editTarget = editingMessage
                                if (editTarget != null) {
                                    val isImgEdit = editTarget.messageType == "IMAGE"
                                    onEditMessage(editTarget.id, clean, isImgEdit)
                                    editingMessage = null
                                } else {
                                    onSendText(clean, replyingTo)
                                    replyingTo = null
                                }
                                inputText = ""
                                onTypingChanged(false)
                            }
                            .testTag(if (hasText) "arena_send_button" else "arena_mic_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (hasText) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                                contentDescription = if (hasText) "Send message" else "Record voice note",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showRoboProfileDialog) {
        AlertDialog(
            onDismissRequest = { showRoboProfileDialog = false },
            containerColor = smile.cardSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ArenaAvatar(
                        displayName = RoboModerator.ROBO_NAME,
                        avatarBase64 = null,
                        avatarUrl = RoboModerator.ROBO_LOGO_URL,
                        decorationUrl = RoboModerator.ROBO_DECORATION_URL,
                        isPro = true,
                        size = 54.dp,
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = RoboModerator.ROBO_NAME,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            )
                            Surface(shape = RoundedCornerShape(6.dp), color = primary.copy(alpha = 0.14f)) {
                                Text(
                                    text = RoboModerator.ROBO_BADGE,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "@${RoboModerator.ROBO_HANDLE} • Official App Bot",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "What Robo does:",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    RoboModerator.ROBO_DUTIES.forEach { duty ->
                        Text(
                            text = "• $duty",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            showRoboProfileDialog = false
                            onOpenAiAssistant()
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text("Open Smilesleep AI", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRoboProfileDialog = false }) { Text("Close") }
            },
        )
    }

    if (showDuelInviteConfirm && peerProfile != null) {
        FriendDuelInviteConfirmDialog(
            friendName = peerProfile.displayName,
            onConfirmSend = {
                showDuelInviteConfirm = false
                onInviteFriendDuel(peerProfile.userId, peerProfile.displayName)
            },
            onDismiss = { showDuelInviteConfirm = false },
        )
    }

    if (showDeleteSelectedDialog) {
        val targets = selectedMessages
        if (targets.isNotEmpty()) {
            val nowMs = System.currentTimeMillis()
            val canDeleteAllForEveryone = targets.all { m ->
                m.senderUid == myUid &&
                    !m.deletedForEveryone &&
                    (nowMs - m.createdAt) < 86_400_000L &&
                    m.id in newest10MsgIds
            }
            val hasOwnIneligible = targets.any { m ->
                m.senderUid == myUid &&
                    !m.deletedForEveryone &&
                    ((nowMs - m.createdAt) >= 86_400_000L || m.id !in newest10MsgIds)
            }
            AlertDialog(
                onDismissRequest = { showDeleteSelectedDialog = false },
                containerColor = smile.cardSurface,
                title = {
                    Text(
                        text = if (targets.size > 1) "Delete ${targets.size} messages?" else "Delete message?",
                        fontWeight = FontWeight.Bold,
                    )
                },
                text = {
                    Text(
                        when {
                            canDeleteAllForEveryone ->
                                if (targets.size > 1) "Choose whether to remove these ${targets.size} messages only for you or for everyone in this chat."
                                else "Choose whether to remove this message only for you or for everyone in this chat."
                            hasOwnIneligible ->
                                "Delete for everyone is only available for your own messages sent within 24 hours and among the latest 10 messages."
                            else ->
                                if (targets.size > 1) "These ${targets.size} messages will be removed from your view."
                                else "This message will be removed from your view."
                        },
                    )
                },
                confirmButton = {
                    Column(horizontalAlignment = Alignment.End) {
                        if (canDeleteAllForEveryone) {
                            TextButton(
                                onClick = {
                                    targets.forEach { onDeleteForEveryone(it.id) }
                                    showDeleteSelectedDialog = false
                                    selectedMessageIds = emptySet()
                                },
                            ) {
                                Text("Delete for everyone", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                            }
                        }
                        TextButton(
                            onClick = {
                                targets.forEach { onDeleteForMe(it.id) }
                                showDeleteSelectedDialog = false
                                selectedMessageIds = emptySet()
                            },
                        ) {
                            Text("Delete for me", color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteSelectedDialog = false }) { Text("Cancel") }
                },
            )
        } else {
            showDeleteSelectedDialog = false
        }
    }

    forwardTargetMsg?.let { msgToForward ->
        ForwardMessageModal(
            sourceMessage = msgToForward,
            myUid = myUid,
            dmRooms = dmRooms,
            contacts = contacts,
            directory = arenaDirectory,
            peerProfilesCache = peerProfilesCache,
            onConfirmForward = { rooms, users ->
                onForwardMessage(msgToForward, rooms, users)
                forwardTargetMsg = null
            },
            onDismiss = { forwardTargetMsg = null },
        )
    }

    if (showClearRoboConfirm) {
        AlertDialog(
            onDismissRequest = { showClearRoboConfirm = false },
            containerColor = smile.cardSurface,
            title = { Text("Start Fresh with Robo?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Erase previous official messages in this chat and start fresh? New updates and events will appear here automatically.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearRoboConfirm = false
                        onClearRoboChat()
                    },
                    shape = RoundedCornerShape(50),
                ) {
                    Text("Erase & Start New", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearRoboConfirm = false }) { Text("Cancel") }
            },
        )
    }

    pendingMediaDraft?.let { draft ->
        ArenaMediaPreviewDialog(
            draft = draft,
            onSend = { caption ->
                onSendMedia(
                    draft.messageType,
                    draft.base64,
                    draft.fileName,
                    draft.mimeType,
                    draft.sizeBytes,
                    caption.trim(),
                    replyingTo,
                )
                replyingTo = null
                pendingMediaDraft = null
            },
            onDismiss = { pendingMediaDraft = null },
        )
    }

    fullscreenImageMsg?.let { imgMsg ->
        ArenaFullscreenImageDialog(
            message = imgMsg,
            onDownload = {
                coroutineScope.launch {
                    saveArenaMediaToDevice(context, imgMsg, onCopyFeedback)
                }
            },
            onDismiss = { fullscreenImageMsg = null },
        )
    }

    reportTargetMsg?.let { target ->
        ArenaReportDialog(
            targetName = target.senderName,
            onSubmit = { reason, details ->
                onReportMessage(target, reason, details)
                reportTargetMsg = null
            },
            onDismiss = { reportTargetMsg = null },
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

    if (showEventMembersSheet && activeEventRoom != null) {
        EventMembersDialog(
            roomTitle = activeEventRoom.title.ifBlank { roomTitle },
            memberUids = activeEventRoom.memberUids,
            adminUid = activeEventRoom.eventAdminUid,
            peerProfilesCache = peerProfilesCache,
            arenaDirectory = arenaDirectory,
            cosmetics = cosmetics,
            onMemberClick = { uid ->
                showEventMembersSheet = false
                onOpenPeerProfile(uid)
            },
            onDismiss = { showEventMembersSheet = false },
        )
    }

    if (showEndEventConfirm && activeEventRoom != null) {
        AlertDialog(
            onDismissRequest = { showEndEventConfirm = false },
            title = { Text("End Event?") },
            text = {
                Text("Mark \"${activeEventRoom.title}\" as ended? Everyone will see \"This event has ended\" and new messages will be closed.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndEventConfirm = false
                        onEndEvent(activeEventRoom.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                ) {
                    Text("End Event", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndEventConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteEventConfirm && activeEventRoom != null) {
        AlertDialog(
            onDismissRequest = { showDeleteEventConfirm = false },
            title = { Text("Delete Ended Event?") },
            text = {
                Text("Permanently remove \"${activeEventRoom.title}\" and all its event chat messages? This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteEventConfirm = false
                        onDeleteEndedEvent(activeEventRoom.eventId.orEmpty(), activeEventRoom.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                ) {
                    Text("Delete Forever", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteEventConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteChatConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteChatConfirm = false },
            title = { Text("Delete Conversation?") },
            text = {
                Text("Delete this private conversation and its messages? This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteChatConfirm = false
                        onDeleteConversation(chatId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                ) {
                    Text("Delete Chat", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteChatConfirm = false }) { Text("Cancel") }
            },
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
                    CountryIllustrationBadge(
                        countryCode = loungeCode,
                        size = 54.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$loungeCountryName Lounge",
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
                        text = "Members in $loungeCountryName (${loungeMembers.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }

                if (loungeMembers.isEmpty()) {
                    Text(
                        text = "Be the first member to say salam in $loungeCountryName Lounge!",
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
                                            showProBadge = false,
                                            compact = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Text(
                                            text = "@${member.handle} • Lv. ${member.level}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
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
    showTail: Boolean = true,
    isGlobalRoom: Boolean,
    showSenderHeader: Boolean = isGlobalRoom,
    peerUid: String?,
    myUid: String,
    senderDisplayName: String = message.senderName,
    senderAvatarBase64: String? = message.senderAvatarBase64,
    senderIsPro: Boolean = message.senderIsPro,
    senderRingStyle: String = message.senderProRingStyle ?: "classic",
    senderAnimStyle: String = message.senderProAnimStyle ?: "none",
    senderDecorationUrl: String? = message.senderAvatarDecorationUrl,
    senderNameplateUrl: String? = message.senderNameplateUrl,
    senderIsOnline: Boolean = false,
    isNewHighlight: Boolean = false,
    isSelected: Boolean = false,
    isSelectionActive: Boolean = false,
    onReportBubbleBounds: (Rect) -> Unit = {},
    onSwipeReply: () -> Unit = {},
    onTapBubble: () -> Unit,
    onLongPress: () -> Unit,
    onSenderClick: () -> Unit,
    onOpenAiAssistant: () -> Unit = {},
    onOpenImageViewer: () -> Unit = {},
    onDownloadFile: () -> Unit = {},
    onNavigateActionRoute: (String) -> Unit = {},
    onAcceptChallenge: () -> Unit,
    onCompleteChallenge: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val ownBubbleBg = if (smile.isNight) Color(0xFF005C4B) else Color(0xFFD9FDD3)
    val peerBubbleBg = if (smile.isNight) Color(0xFF202C33) else Color.White
    val highlightColor by animateColorAsState(
        targetValue = when {
            isSelected -> if (smile.isNight) Color(0x6625D366) else Color(0x5922C55E)
            isNewHighlight -> Color(0x4422C55E)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = if (isNewHighlight || isSelected) 180 else 700),
        label = "new_msg_green_pulse",
    )
    var swipeOffsetX by remember { mutableFloatStateOf(0f) }
    val swipeTriggerPx = 110f
    val isSticker = !message.deletedForEveryone && message.messageType == "STICKER" && !message.stickerUrl.isNullOrBlank()
    val isAutoReplyMsg = !message.deletedForEveryone && message.isAutoReply
    val detectedUrl = remember(message.text, message.messageType, message.deletedForEveryone) {
        if (!message.deletedForEveryone && message.messageType == "TEXT") extractFirstArenaUrl(message.text) else null
    }
    val isPureImage = !message.deletedForEveryone &&
        !isAutoReplyMsg &&
        message.messageType == "IMAGE" &&
        message.text.isBlank() &&
        message.replyToText.isNullOrBlank() &&
        (isOwn || !showSenderHeader)
    val tailWidthDp = 8.dp
    val bubbleShape: Shape = if (isPureImage) {
        RoundedCornerShape(14.dp)
    } else {
        WhatsAppBubbleShape(
            isOwn = isOwn,
            showTail = showTail,
            cornerDp = 10.dp,
            tailWidthDp = tailWidthDp,
            tailHeightDp = 11.dp,
        )
    }
    val timeLabel = remember(message.createdAt) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.createdAt))
    }
    val isCompactInlineText = !message.deletedForEveryone &&
        message.messageType == "TEXT" &&
        detectedUrl == null &&
        !showSenderHeader &&
        !isAutoReplyMsg &&
        message.replyToText.isNullOrBlank() &&
        !RoboModerator.isRoboUid(message.senderUid)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(highlightColor, RoundedCornerShape(14.dp))
            .padding(vertical = 1.dp)
            .pointerInput(message.id, message.deletedForEveryone) {
                if (message.deletedForEveryone) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (swipeOffsetX >= swipeTriggerPx) {
                            onSwipeReply()
                        }
                        swipeOffsetX = 0f
                    },
                    onDragCancel = { swipeOffsetX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        val next = (swipeOffsetX + dragAmount).coerceIn(0f, 150f)
                        swipeOffsetX = next
                    },
                )
            },
    ) {
        if (swipeOffsetX > 18f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (swipeOffsetX >= swipeTriggerPx) primary else smile.mutedPill,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = "Swipe to reply",
                    tint = if (swipeOffsetX >= swipeTriggerPx) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(swipeOffsetX.roundToInt(), 0) }
                .padding(
                    start = if (!isOwn && !showTail && !isSticker && !isPureImage) tailWidthDp else 0.dp,
                    end = if (isOwn && !showTail && !isSticker && !isPureImage) tailWidthDp else 0.dp,
                ),
            horizontalAlignment = if (isOwn) Alignment.End else Alignment.Start,
        ) {
            Surface(
                shape = bubbleShape,
                color = when {
                    isSticker || isPureImage -> Color.Transparent
                    isAutoReplyMsg -> if (smile.isNight) Color(0xFF152742) else Color(0xFFF0F7FF)
                    isOwn -> ownBubbleBg
                    else -> peerBubbleBg
                },
                border = when {
                    isSticker || isPureImage -> null
                    isAutoReplyMsg -> BorderStroke(1.2.dp, primary.copy(alpha = 0.42f))
                    else -> null
                },
                shadowElevation = if (isSticker || isPureImage) 0.dp else if (isAutoReplyMsg) 2.dp else 1.dp,
                modifier = Modifier
                    .widthIn(min = 68.dp, max = 305.dp)
                    .onGloballyPositioned { coords ->
                        onReportBubbleBounds(coords.boundsInRoot())
                    }
                    .clip(bubbleShape)
                    .combinedClickable(
                        onClick = {
                            if (isSelectionActive) {
                                onTapBubble()
                            } else if (!message.deletedForEveryone && message.messageType == "IMAGE") {
                                onOpenImageViewer()
                            } else {
                                onTapBubble()
                            }
                        },
                        onLongClick = onLongPress,
                    ),
            ) {
            Column(
                modifier = Modifier.padding(
                    start = when {
                        isSticker || isPureImage -> 0.dp
                        !isOwn && showTail -> tailWidthDp + 11.dp
                        else -> 11.dp
                    },
                    end = when {
                        isSticker || isPureImage -> 0.dp
                        isOwn && showTail -> tailWidthDp + 11.dp
                        else -> 11.dp
                    },
                    top = if (isSticker || isPureImage) 0.dp else 7.dp,
                    bottom = if (isSticker || isPureImage) 0.dp else 7.dp,
                ),
            ) {
                if (isAutoReplyMsg) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSenderClick() }
                            .padding(bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ArenaAvatar(
                            displayName = senderDisplayName,
                            avatarBase64 = senderAvatarBase64,
                            isPro = senderIsPro,
                            ringStyleId = senderRingStyle,
                            animStyleId = senderAnimStyle,
                            decorationUrl = "https://elwey.fr/assets/collectibles/avatar_decorations/a_c9b84ee80a335a9d59b69352e34574f6.png",
                            avatarUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq0ysrTqCnd5jorZ9esaYGluc4JEPVk8Btf0q6",
                            size = 34.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = senderDisplayName.ifBlank { "Member" },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = primary.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, primary.copy(alpha = 0.30f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = "Auto Message",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.3.sp,
                                            ),
                                            color = primary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Offline auto-reply",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                } else if (!isOwn && showSenderHeader) {
                    val isRoboSender = RoboModerator.isRoboUid(message.senderUid)
                    val hasPlate = !isRoboSender && CosmeticMediaSupport.isValidCosmeticSource(senderNameplateUrl)
                    val senderAvatarBlock: @Composable () -> Unit = {
                        Box {
                            ArenaAvatar(
                                displayName = senderDisplayName,
                                avatarBase64 = senderAvatarBase64,
                                isPro = senderIsPro || isRoboSender,
                                ringStyleId = senderRingStyle,
                                animStyleId = senderAnimStyle,
                                decorationUrl = if (isRoboSender) RoboModerator.ROBO_DECORATION_URL else senderDecorationUrl,
                                avatarUrl = if (isRoboSender) RoboModerator.ROBO_LOGO_URL else null,
                                size = 28.dp,
                            )
                            if (senderIsOnline) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(if (isOwn) ownBubbleBg else peerBubbleBg)
                                        .padding(1.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E)),
                                )
                            }
                        }
                    }
                    if (hasPlate) {
                        ArenaNameplateBanner(
                            displayName = senderDisplayName,
                            nameplateUrl = senderNameplateUrl,
                            isPro = senderIsPro,
                            showProBadge = false,
                            compact = true,
                            leadingContent = senderAvatarBlock,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSenderClick() },
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSenderClick() }
                                .padding(bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            senderAvatarBlock()
                            Text(
                                text = senderDisplayName.ifBlank { "Member" },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (smile.isNight) Color(0xFF53BDEB) else Color(0xFF008069),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isRoboSender) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = primary.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = RoboModerator.ROBO_BADGE,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        ),
                                        color = primary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                    )
                                }
                            }
                        }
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
                } else if (message.messageType == "VOICE") {
                    ArenaVoiceNoteBubble(
                        messageId = message.id,
                        voiceBase64 = message.voiceBase64,
                        durationSec = message.voiceDurationSec,
                        accentColor = primary,
                        contentColor = if (smile.isNight) Color(0xFFE9EDEF) else Color(0xFF111B21),
                        senderDisplayName = senderDisplayName,
                        senderAvatarBase64 = senderAvatarBase64,
                        isOwn = isOwn,
                        isNight = smile.isNight,
                        timeLabel = timeLabel,
                        deliveryState = if (isOwn && !message.deletedForEveryone) {
                            message.deliveryStateForSender(if (isGlobalRoom) null else peerUid)
                        } else null,
                    )
                } else if (message.messageType == "STICKER" && !message.stickerUrl.isNullOrBlank()) {
                    AnimatedCosmeticImage(
                        source = message.stickerUrl,
                        contentDescription = message.text.ifBlank { "Animated sticker" },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(124.dp),
                    )
                } else if (message.messageType == "IMAGE") {
                    val decodedBitmap = remember(message.id, message.mediaBase64) {
                        decodeArenaBase64Bitmap(message.mediaBase64)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = if (isAutoReplyMsg) {
                            BorderStroke(1.5.dp, primary.copy(alpha = 0.48f))
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = {
                                    if (isSelectionActive) onTapBubble() else onOpenImageViewer()
                                },
                                onLongClick = onLongPress,
                            ),
                    ) {
                        if (decodedBitmap != null) {
                            Image(
                                bitmap = decodedBitmap.asImageBitmap(),
                                contentDescription = message.text.ifBlank { "Shared image" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 270.dp),
                            )
                        } else if (!message.mediaUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = message.mediaUrl,
                                contentDescription = message.text.ifBlank { "Shared image" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 270.dp),
                            )
                        }
                        if (isPureImage) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0x88000000),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = timeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color.White,
                                    )
                                    if (isOwn) {
                                        ArenaMessageStatusTicks(
                                            state = message.deliveryStateForSender(if (isGlobalRoom) null else peerUid),
                                            tintDefault = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                    if (message.text.isNotBlank()) {
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = formatArenaMarkdownText(message.text, primary),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (isAutoReplyMsg) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Sent automatically while away",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        )
                    }
                } else if (message.messageType == "FILE") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = primary.copy(alpha = 0.08f),
                        border = BorderStroke(0.8.dp, primary.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = primary.copy(alpha = 0.16f),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = message.mediaName?.ifBlank { "Document" } ?: "Document",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (message.mediaSizeBytes > 0L) {
                                    Text(
                                        text = formatMediaFileSize(message.mediaSizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IconButton(onClick = onDownloadFile) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Save file",
                                    tint = primary,
                                )
                            }
                        }
                    }
                    if (message.text.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = formatArenaMarkdownText(message.text, primary),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                } else {
                    if (RoboModerator.isRoboUid(message.senderUid) && !message.broadcastTag.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (smile.isNight) Color.White.copy(alpha = 0.14f) else Color(0xFF0F0F0F),
                            modifier = Modifier.padding(bottom = 6.dp),
                        ) {
                            Text(
                                text = message.broadcastTag.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.5.sp,
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (RoboModerator.isRoboUid(message.senderUid) && message.mediaUrl?.startsWith("https://") == true) {
                        AsyncImage(
                            model = message.mediaUrl,
                            contentDescription = "Announcement banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 110.dp, max = 165.dp)
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                    val annotatedText = remember(message.text, primary) {
                        formatArenaMarkdownText(message.text, primary)
                    }
                    if (detectedUrl != null) {
                        ArenaWhatsAppLinkPreviewCard(
                            url = detectedUrl,
                            isOwn = isOwn,
                        )
                        val remainderText = remember(message.text, detectedUrl) {
                            message.text.replace(detectedUrl, "").trim()
                        }
                        if (remainderText.isNotEmpty()) {
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = formatArenaMarkdownText(remainderText, primary),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                ),
                                color = if (smile.isNight) Color(0xFFE9EDEF) else Color(0xFF111B21),
                            )
                        }
                    } else if (isCompactInlineText) {
                        var lastLineRightPx by remember(message.id, message.text) { mutableIntStateOf(Int.MAX_VALUE) }
                        var textLinesCount by remember(message.id, message.text) { mutableIntStateOf(1) }
                        Layout(
                            content = {
                                Text(
                                    text = annotatedText,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.5.sp,
                                        lineHeight = 20.sp,
                                    ),
                                    color = if (smile.isNight) Color(0xFFE9EDEF) else Color(0xFF111B21),
                                    onTextLayout = { res ->
                                        textLinesCount = res.lineCount
                                        lastLineRightPx = if (res.lineCount > 0) {
                                            res.getLineRight(res.lineCount - 1).roundToInt()
                                        } else {
                                            0
                                        }
                                    },
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    if (message.isEdited) {
                                        Text(
                                            text = "edited",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontStyle = FontStyle.Italic,
                                            ),
                                            color = if (smile.isNight) Color(0xFF8696A0) else Color(0xFF667781),
                                        )
                                    }
                                    Text(
                                        text = timeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = if (smile.isNight) Color(0xFF8696A0) else Color(0xFF667781),
                                    )
                                    if (isOwn) {
                                        ArenaMessageStatusTicks(
                                            state = message.deliveryStateForSender(if (isGlobalRoom) null else peerUid),
                                            tintDefault = if (smile.isNight) Color(0xFF8696A0) else Color(0xFF667781),
                                        )
                                    }
                                }
                            },
                        ) { measurables, constraints ->
                            val gapPx = 10.dp.roundToPx()
                            val dropOffsetPx = 3.dp.roundToPx()
                            val textPlaceable = measurables[0].measure(constraints.copy(minWidth = 0))
                            val timePlaceable = measurables[1].measure(constraints.copy(minWidth = 0))
                            val maxW = constraints.maxWidth
                            val singleLineInline = textLinesCount <= 1 && (textPlaceable.width + gapPx + timePlaceable.width <= maxW)
                            val multiLineInline = textLinesCount > 1 && lastLineRightPx != Int.MAX_VALUE &&
                                (lastLineRightPx + gapPx + timePlaceable.width <= maxW)
                            if (singleLineInline) {
                                val w = textPlaceable.width + gapPx + timePlaceable.width
                                val h = maxOf(textPlaceable.height, timePlaceable.height + dropOffsetPx)
                                layout(w, h) {
                                    textPlaceable.placeRelative(0, 0)
                                    timePlaceable.placeRelative(
                                        w - timePlaceable.width,
                                        (h - timePlaceable.height).coerceAtLeast(0),
                                    )
                                }
                            } else if (multiLineInline) {
                                val w = maxOf(textPlaceable.width, lastLineRightPx + gapPx + timePlaceable.width)
                                val h = maxOf(textPlaceable.height + dropOffsetPx, timePlaceable.height)
                                layout(w, h) {
                                    textPlaceable.placeRelative(0, 0)
                                    timePlaceable.placeRelative(
                                        w - timePlaceable.width,
                                        (h - timePlaceable.height).coerceAtLeast(0),
                                    )
                                }
                            } else {
                                val w = maxOf(textPlaceable.width, timePlaceable.width)
                                val h = textPlaceable.height + 2.dp.roundToPx() + timePlaceable.height
                                layout(w, h) {
                                    textPlaceable.placeRelative(0, 0)
                                    timePlaceable.placeRelative(
                                        w - timePlaceable.width,
                                        textPlaceable.height + 2.dp.roundToPx(),
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = annotatedText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp,
                                lineHeight = 20.sp,
                            ),
                            color = if (smile.isNight) Color(0xFFE9EDEF) else Color(0xFF111B21),
                        )
                    }
                    val route = message.actionRoute
                    if (RoboModerator.isRoboUid(message.senderUid) && !route.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onNavigateActionRoute(route) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, (if (smile.isNight) Color.White else Color(0xFF0F0F0F)).copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = if (smile.isNight) Color.White else Color(0xFF0F0F0F),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (route == "SETTINGS_UPDATE") "View Update" else "Explore Event",
                                fontWeight = FontWeight.Bold,
                                color = if (smile.isNight) Color.White else Color(0xFF0F0F0F),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    val dynamicButtons = remember(message.actionButtonsJson) {
                        com.example.data.RoboBroadcast.decodeButtonsJson(message.actionButtonsJson)
                    }
                    if (RoboModerator.isRoboUid(message.senderUid) && dynamicButtons.isNotEmpty()) {
                        val btnInk = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
                        val btnBg = if (smile.isNight) Color.White.copy(alpha = 0.08f) else Color(0xFFF4F4F5)
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            dynamicButtons.forEachIndexed { idx, btn ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = btnBg,
                                    border = BorderStroke(0.8.dp, btnInk.copy(alpha = 0.16f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onNavigateActionRoute(btn.target) }
                                        .testTag("robo_broadcast_btn_${message.id}_$idx"),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.OpenInNew,
                                            contentDescription = null,
                                            tint = btnInk,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = btn.label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = btnInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    val isAiRedirect = RoboModerator.isRoboUid(message.senderUid) &&
                        (message.messageType == RoboModerator.ROBO_AI_REDIRECT_TYPE ||
                            message.text.contains("Smilesleep AI", ignoreCase = true))
                    if (isAiRedirect) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onOpenAiAssistant,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("robo_open_ai_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Open Smilesleep AI",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                // Footer row: Edited + Time + Ticks (hidden for compact inline text, voice note, and borderless image-only bubbles)
                if (!isPureImage && !isCompactInlineText && message.messageType != "VOICE") {
                    val footerColor = if (smile.isNight) Color(0xFF8696A0) else Color(0xFF667781)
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
                                color = footerColor,
                            )
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = footerColor,
                        )
                        if (isOwn && !message.deletedForEveryone) {
                            ArenaMessageStatusTicks(
                                state = message.deliveryStateForSender(if (isGlobalRoom) null else peerUid),
                                tintDefault = footerColor,
                            )
                        }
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
                        color = if (mine) smile.mutedPill else smile.cardSurface,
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
}

@Composable
private fun UnknownContactTrustCard(
    peerProfile: ArenaUserProfile,
    onTrust: () -> Unit,
    onBlock: () -> Unit,
    onViewProfile: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val countryName = remember(peerProfile.countryCode, peerProfile.homeServerCode) {
        val code = peerProfile.homeServerCode.ifBlank { peerProfile.countryCode }
        if (code.isNotBlank()) serverCountryName(code) else "Global"
    }
    val joinedLabel = remember(peerProfile.createdAt) {
        if (peerProfile.createdAt > 0L) {
            SimpleDateFormat("MMMM, yyyy", Locale.getDefault()).format(Date(peerProfile.createdAt))
        } else {
            ""
        }
    }
    val detailsLine = remember(peerProfile.handle, countryName, joinedLabel) {
        buildList {
            if (peerProfile.handle.isNotBlank()) add("@${peerProfile.handle}")
            add("From $countryName")
            if (joinedLabel.isNotBlank()) add("Joined $joinedLabel")
        }.joinToString(" • ")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (smile.isNight) Color(0xCC134E4A) else Color(0xFFD1FAE5),
            border = BorderStroke(0.6.dp, Color(0xFF10B981).copy(alpha = 0.25f)),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Text(
                text = "Not in your contacts yet. Trust to save them or block if unwanted.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = if (smile.isNight) Color(0xFFD1FAE5) else Color(0xFF065F46),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = smile.cardSurface,
            border = BorderStroke(0.8.dp, smile.divider),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp)
                .testTag("unknown_contact_trust_card"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ArenaAvatar(
                    displayName = peerProfile.displayName,
                    avatarBase64 = peerProfile.avatarBase64,
                    isPro = peerProfile.isPro,
                    ringStyleId = peerProfile.proRingStyle,
                    animStyleId = peerProfile.proAnimStyle,
                    size = 76.dp,
                )
                Text(
                    text = peerProfile.displayName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = detailsLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (peerProfile.bio.isNotBlank()) {
                    Text(
                        text = peerProfile.bio,
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = onTrust,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("trust_contact_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Trust / Add Friend",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onBlock,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, smile.divider),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("trust_card_block_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Block",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = smile.mutedPill,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onViewProfile)
                            .testTag("trust_card_profile_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Profile",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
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

private class WhatsAppBubbleShape(
    private val isOwn: Boolean,
    private val showTail: Boolean,
    private val cornerDp: Dp = 12.dp,
    private val tailWidthDp: Dp = 8.dp,
    private val tailHeightDp: Dp = 11.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val w = size.width
        val h = size.height
        val r = with(density) { cornerDp.toPx() }.coerceAtMost(minOf(w, h) / 2f)
        if (!showTail) {
            return Outline.Rounded(
                RoundRect(0f, 0f, w, h, CornerRadius(r, r)),
            )
        }
        val tw = with(density) { tailWidthDp.toPx() }.coerceAtMost(w * 0.25f)
        val th = with(density) { tailHeightDp.toPx() }.coerceAtMost(h * 0.55f)
        val tipR = with(density) { 1.5.dp.toPx() }
        val path = Path().apply {
            if (!isOwn) {
                moveTo(tipR, 0f)
                lineTo(w - r, 0f)
                quadraticTo(w, 0f, w, r)
                lineTo(w, h - r)
                quadraticTo(w, h, w - r, h)
                lineTo(tw + r, h)
                quadraticTo(tw, h, tw, h - r)
                lineTo(tw, th)
                quadraticTo(tw * 0.42f, th * 0.32f, 0f, tipR)
                quadraticTo(0f, 0f, tipR, 0f)
                close()
            } else {
                moveTo(r, 0f)
                lineTo(w - tipR, 0f)
                quadraticTo(w, 0f, w, tipR)
                quadraticTo(w - tw * 0.42f, th * 0.32f, w - tw, th)
                lineTo(w - tw, h - r)
                quadraticTo(w - tw, h, w - tw - r, h)
                lineTo(r, h)
                quadraticTo(0f, h, 0f, h - r)
                lineTo(0f, r)
                quadraticTo(0f, 0f, r, 0f)
                close()
            }
        }
        return Outline.Generic(path)
    }
}

@Composable
private fun ArenaWhatsAppTypingBubble(
    senderHint: String? = null,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val tailWidthDp = 8.dp
    val bubbleShape = remember {
        WhatsAppBubbleShape(
            isOwn = false,
            showTail = true,
            cornerDp = 10.dp,
            tailWidthDp = tailWidthDp,
            tailHeightDp = 11.dp,
        )
    }
    val infiniteTransition = rememberInfiniteTransition(label = "whatsapp_typing_dots")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "typing_phase",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .testTag("arena_live_typing_bubble"),
        horizontalAlignment = Alignment.Start,
    ) {
        if (!senderHint.isNullOrBlank()) {
            Text(
                text = senderHint,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                ),
                color = primary,
                modifier = Modifier.padding(start = tailWidthDp + 4.dp, bottom = 3.dp),
            )
        }
        Surface(
            shape = bubbleShape,
            color = if (smile.isNight) Color(0xFF202C33) else Color.White,
            shadowElevation = 1.dp,
        ) {
            Row(
                modifier = Modifier.padding(
                    start = tailWidthDp + 12.dp,
                    end = 13.dp,
                    top = 12.dp,
                    bottom = 12.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val dotBaseColor = if (smile.isNight) Color(0xFF94A3B8) else Color(0xFF8696A0)
                for (i in 0..2) {
                    val localPhase = ((phase - i * 0.16f) + 1f) % 1f
                    val wave = if (localPhase < 0.5f) {
                        sin((localPhase / 0.5f) * Math.PI).toFloat()
                    } else {
                        0f
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(0, (-3.5f * density * wave).roundToInt()) }
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotBaseColor.copy(alpha = 0.45f + 0.55f * wave)),
                    )
                }
            }
        }
    }
}

private sealed interface ArenaTimelineItem {
    data class DateHeader(val label: String) : ArenaTimelineItem
    data class MsgItem(val message: ArenaMessage, val showTail: Boolean) : ArenaTimelineItem
}

private fun buildTimelineEntries(messages: List<ArenaMessage>): List<ArenaTimelineItem> {
    if (messages.isEmpty()) return emptyList()
    val out = mutableListOf<ArenaTimelineItem>()
    val todayCal = Calendar.getInstance()
    val yestCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val fmt = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
    var lastDayKey = ""
    var prevSenderUid: String? = null
    for (msg in messages) {
        val c = Calendar.getInstance().apply { timeInMillis = msg.createdAt }
        val dayKey = "${c.get(Calendar.YEAR)}_${c.get(Calendar.DAY_OF_YEAR)}"
        if (dayKey != lastDayKey) {
            lastDayKey = dayKey
            prevSenderUid = null
            val label = when {
                c.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                    c.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR) -> "Today"
                c.get(Calendar.YEAR) == yestCal.get(Calendar.YEAR) &&
                    c.get(Calendar.DAY_OF_YEAR) == yestCal.get(Calendar.DAY_OF_YEAR) -> "Yesterday"
                else -> fmt.format(Date(msg.createdAt))
            }
            out += ArenaTimelineItem.DateHeader(label)
        }
        val showTail = prevSenderUid != msg.senderUid
        prevSenderUid = msg.senderUid
        out += ArenaTimelineItem.MsgItem(msg, showTail = showTail)
    }
    return out
}

@Composable
internal fun ArenaReportDialog(
    targetName: String,
    onSubmit: (reason: String, details: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedReason by remember { mutableStateOf(ARENA_REPORT_REASONS.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Report $targetName",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Help keep Smilesleep calm and safe. Choose a reason:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ARENA_REPORT_REASONS.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedReason = reason }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                        )
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(400) },
                    label = { Text("Optional details") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details.trim()) },
                shape = RoundedCornerShape(50),
            ) {
                Text("Send Report", maxLines = 1, softWrap = false)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun EventMembersDialog(
    roomTitle: String,
    memberUids: List<String>,
    adminUid: String,
    peerProfilesCache: Map<String, ArenaUserProfile>,
    arenaDirectory: List<ArenaDirectoryMember>,
    cosmetics: List<ArenaCosmeticItem>,
    onMemberClick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "$roomTitle • ${memberUids.size} Members",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(memberUids.distinct(), key = { it }) { uid ->
                    val cached = peerProfilesCache[uid]
                    val dir = arenaDirectory.firstOrNull { it.userId == uid }
                    val name = cached?.displayName ?: dir?.displayName ?: "Member"
                    val handle = cached?.handle ?: dir?.handle.orEmpty()
                    val isHost = uid == adminUid
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.mutedPill.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onMemberClick(uid) },
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ArenaAvatar(
                                displayName = name,
                                avatarBase64 = cached?.avatarBase64 ?: dir?.avatarBase64,
                                isPro = cached?.isPro ?: dir?.isPro ?: false,
                                decorationUrl = CosmeticMediaSupport.resolveCosmeticSource(
                                    id = cached?.avatarDecorationId ?: dir?.avatarDecorationId,
                                    directUrl = cached?.avatarDecorationUrl ?: dir?.avatarDecorationUrl,
                                    cosmetics = cosmetics,
                                ),
                                size = 38.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (handle.isNotBlank()) {
                                    Text(
                                        text = "@$handle",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isHost) primary else smile.cardSurface,
                            ) {
                                Text(
                                    text = if (isHost) "ADMIN" else "MEMBER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isHost) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

private data class ArenaMediaDraft(
    val messageType: String,
    val base64: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val previewBitmap: Bitmap?,
)

private data class ArenaMediaDraftResult(
    val draft: ArenaMediaDraft?,
    val errorMessage: String? = null,
)

@Composable
private fun ArenaMediaPreviewDialog(
    draft: ArenaMediaDraft,
    onSend: (caption: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var caption by remember(draft) { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = smile.cardSurface,
            border = BorderStroke(1.dp, smile.divider),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (draft.messageType == "IMAGE") "Send Photo" else "Send Document",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                    }
                }

                if (draft.messageType == "IMAGE" && draft.previewBitmap != null) {
                    Image(
                        bitmap = draft.previewBitmap.asImageBitmap(),
                        contentDescription = "Photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 280.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = smile.mutedPill,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(34.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = draft.fileName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = formatMediaFileSize(draft.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(400) },
                    label = { Text("Add a caption (optional)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onSend(caption) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("arena_media_send_confirm"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaFullscreenImageDialog(
    message: ArenaMessage,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val decodedBitmap = remember(message.id, message.mediaBase64) {
        decodeArenaBase64Bitmap(message.mediaBase64)
    }
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = nextScale
                            if (nextScale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.5f
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                val imgModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY,
                    )
                if (decodedBitmap != null) {
                    Image(
                        bitmap = decodedBitmap.asImageBitmap(),
                        contentDescription = message.text.ifBlank { "Image viewer" },
                        contentScale = ContentScale.Fit,
                        modifier = imgModifier,
                    )
                } else if (!message.mediaUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = message.mediaUrl,
                        contentDescription = message.text.ifBlank { "Image viewer" },
                        contentScale = ContentScale.Fit,
                        modifier = imgModifier,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent)))
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close viewer", tint = Color.White)
                }
                IconButton(
                    onClick = onDownload,
                    modifier = Modifier.testTag("arena_image_viewer_download"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = "Save image", tint = Color.White)
                }
            }

            if (message.text.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color(0x99000000))
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

private fun formatArenaMarkdownText(raw: String, accentColor: Color) = buildAnnotatedString {
    val lines = raw.split('\n')
    val tokenRegex = Regex("(\\*\\*[^*]+\\*\\*|@[a-zA-Z0-9_]+)")
    lines.forEachIndexed { lineIdx, rawLine ->
        val line = if (rawLine.startsWith("- ") || rawLine.startsWith("* ")) {
            "• " + rawLine.substring(2)
        } else {
            rawLine
        }
        var cursor = 0
        tokenRegex.findAll(line).forEach { match ->
            if (match.range.first > cursor) {
                append(line.substring(cursor, match.range.first))
            }
            val token = match.value
            if (token.startsWith("**") && token.endsWith("**") && token.length > 4) {
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
                    append(token.substring(2, token.length - 2))
                }
            } else {
                withStyle(
                    SpanStyle(
                        color = if (token.equals("@all", ignoreCase = true)) Color(0xFFD97706) else accentColor,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                ) {
                    append(token)
                }
            }
            cursor = match.range.last + 1
        }
        if (cursor < line.length) {
            append(line.substring(cursor))
        }
        if (lineIdx < lines.lastIndex) {
            append('\n')
        }
    }
}

private fun decodeArenaBase64Bitmap(b64: String?): Bitmap? {
    if (b64.isNullOrBlank()) return null
    return runCatching {
        val raw = Base64.decode(b64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(raw, 0, raw.size)
    }.getOrNull()
}

private fun formatMediaFileSize(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> "${(bytes / 1024L).coerceAtLeast(1)} KB"
    else -> "$bytes B"
}

private suspend fun prepareImageMediaDraft(context: Context, uri: Uri): ArenaMediaDraft? = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val displayName = resolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
        } ?: "photo_${System.currentTimeMillis()}.jpg"

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxOrig = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxOrig / sample > 1400) sample *= 2

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val rawBmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            ?: return@runCatching null

        val maxEdge = maxOf(rawBmp.width, rawBmp.height)
        val scaledBmp = if (maxEdge > 1080) {
            val ratio = 1080f / maxEdge.toFloat()
            Bitmap.createScaledBitmap(
                rawBmp,
                (rawBmp.width * ratio).toInt().coerceAtLeast(1),
                (rawBmp.height * ratio).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            rawBmp
        }

        var jpegBytes = ByteArray(0)
        for (q in listOf(84, 72, 60, 50)) {
            val baos = ByteArrayOutputStream()
            scaledBmp.compress(Bitmap.CompressFormat.JPEG, q, baos)
            jpegBytes = baos.toByteArray()
            if (jpegBytes.size <= 450_000) break
        }
        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        ArenaMediaDraft(
            messageType = "IMAGE",
            base64 = b64,
            fileName = displayName,
            mimeType = "image/jpeg",
            sizeBytes = jpegBytes.size.toLong(),
            previewBitmap = scaledBmp,
        )
    }.getOrNull()
}

private suspend fun prepareFileMediaDraft(context: Context, uri: Uri): ArenaMediaDraftResult = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        var fileName = "document"
        var declaredSize = -1L
        resolver.query(uri, null, null, null, null)?.use { c ->
            val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
            if (c.moveToFirst()) {
                if (nameIdx >= 0) fileName = c.getString(nameIdx) ?: fileName
                if (sizeIdx >= 0) declaredSize = c.getLong(sizeIdx)
            }
        }
        if (declaredSize > 440_000L) {
            return@runCatching ArenaMediaDraftResult(null, "File is too large (max ~440 KB).")
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@runCatching ArenaMediaDraftResult(null, "Unable to read file.")
        if (bytes.size > 440_000) {
            return@runCatching ArenaMediaDraftResult(null, "File is too large (max ~440 KB).")
        }
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        ArenaMediaDraftResult(
            draft = ArenaMediaDraft(
                messageType = "FILE",
                base64 = Base64.encodeToString(bytes, Base64.NO_WRAP),
                fileName = fileName,
                mimeType = mime,
                sizeBytes = bytes.size.toLong(),
                previewBitmap = null,
            ),
        )
    }.getOrElse {
        ArenaMediaDraftResult(null, "Could not attach selected file.")
    }
}

private suspend fun saveArenaMediaToDevice(
    context: Context,
    message: ArenaMessage,
    onFeedback: (String) -> Unit,
) {
    val resultMsg = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = when {
                !message.mediaBase64.isNullOrBlank() -> Base64.decode(message.mediaBase64, Base64.DEFAULT)
                !message.mediaUrl.isNullOrBlank() -> URL(message.mediaUrl).openStream().use { it.readBytes() }
                else -> return@runCatching "Nothing to save."
            }
            val isImage = message.messageType == "IMAGE"
            val defaultName = if (isImage) "smilesleep_${System.currentTimeMillis()}.jpg" else "smilesleep_file_${System.currentTimeMillis()}"
            val fileName = message.mediaName?.takeIf { it.isNotBlank() } ?: defaultName
            val mimeType = message.mediaMime?.takeIf { it.isNotBlank() } ?: if (isImage) "image/jpeg" else "application/octet-stream"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        if (isImage) Environment.DIRECTORY_PICTURES + "/Smilesleep" else Environment.DIRECTORY_DOWNLOADS + "/Smilesleep",
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = if (isImage) {
                    context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                } else {
                    context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                } ?: return@runCatching "Could not create destination file."

                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                if (isImage) "Saved to Pictures/Smilesleep" else "Saved to Downloads/Smilesleep"
            } else {
                val dir = File(context.cacheDir, "shared_media").apply { mkdirs() }
                val outFile = File(dir, fileName).apply { writeBytes(bytes) }
                val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Save or share $fileName").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                "Opened save/share options"
            }
        }.getOrElse { "Could not save file." }
    }
    onFeedback(resultMsg)
}

