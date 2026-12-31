package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaProAnimStyle
import com.example.data.ArenaProRingStyle
import com.example.data.ArenaUserProfile
import com.example.data.XpHistoryEntry
import com.example.data.normalizeArenaHandle
import com.example.data.normalizeArenaPhone
import com.example.ui.theme.SmileTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArenaProfileSetupDialog(
    existingProfile: ArenaUserProfile?,
    defaultDisplayName: String,
    isProActive: Boolean,
    isBusy: Boolean,
    isMandatoryFirstSetup: Boolean,
    cosmetics: List<ArenaCosmeticItem> = emptyList(),
    cosmeticsLoaded: Boolean = true,
    ownedCosmeticIds: Set<String> = emptySet(),
    sperxBalance: Long = 0L,
    onPurchaseCosmetic: (ArenaCosmeticItem, (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "Unavailable") },
    userXp: Long = 0L,
    userLevel: Int = 1,
    userStreakDays: Int = 0,
    xpHistory: List<XpHistoryEntry> = emptyList(),
    todaySleepMinutes: Int = 0,
    avgSleepMinutes: Int = 0,
    followersCount: Int = 0,
    followingCount: Int = 0,
    autoReplyEnabled: Boolean = false,
    autoReplyText: String = "",
    autoReplyImageUrl: String = "",
    onSaveAutoResponder: (
        enabled: Boolean,
        message: String,
        imageUrl: String,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit = { _, _, _, done -> done(true, "Saved") },
    onOpenSubscription: () -> Unit,
    onSaveStatus: (emoji: String, text: String, expiresAtMs: Long, visibility: String) -> Unit = { _, _, _, _ -> },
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
    onSaveCosmetics: (ArenaEquippedCosmetics, (Boolean, String) -> Unit) -> Unit = { _, done -> done(true, "Saved") },
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val mono = rememberMonoPalette()
    val inkPrimary = mono.ink
    val inkSecondary = mono.muted
    val surfaceSubtle = mono.pill
    val accentBg = mono.accentBg
    val accentFg = mono.accentFg

    var handle by remember(existingProfile) {
        mutableStateOf(
            existingProfile?.handle ?: normalizeArenaHandle(defaultDisplayName.ifBlank { "sleeper" }),
        )
    }
    var displayName by remember(existingProfile, defaultDisplayName) {
        mutableStateOf(existingProfile?.displayName ?: defaultDisplayName.ifBlank { "Smilesleep Member" })
    }
    var phoneNumber by remember(existingProfile) {
        mutableStateOf(existingProfile?.phoneNumber.orEmpty())
    }
    var birthDate by remember(existingProfile) {
        mutableStateOf(existingProfile?.birthDate.orEmpty())
    }
    var bio by remember(existingProfile) {
        mutableStateOf(existingProfile?.bio.orEmpty())
    }
    var avatarBase64 by remember(existingProfile) {
        mutableStateOf(existingProfile?.avatarBase64)
    }
    var proRingStyle by remember(existingProfile) {
        mutableStateOf(existingProfile?.proRingStyle ?: ArenaProRingStyle.CLASSIC.id)
    }
    var proAnimStyle by remember(existingProfile) {
        mutableStateOf(existingProfile?.proAnimStyle ?: ArenaProAnimStyle.NONE.id)
    }
    var nameplateId by remember(existingProfile) { mutableStateOf(existingProfile?.nameplateId) }
    var nameplateUrl by remember(existingProfile) { mutableStateOf(existingProfile?.nameplateUrl) }
    var profileDesignId by remember(existingProfile) { mutableStateOf(existingProfile?.profileDesignId) }
    var profileDesignUrl by remember(existingProfile) { mutableStateOf(existingProfile?.profileDesignUrl) }
    var avatarDecorationId by remember(existingProfile) { mutableStateOf(existingProfile?.avatarDecorationId) }
    var avatarDecorationUrl by remember(existingProfile) { mutableStateOf(existingProfile?.avatarDecorationUrl) }
    var profileEffectId by remember(existingProfile) { mutableStateOf(existingProfile?.profileEffectId) }
    var profileEffectUrl by remember(existingProfile) { mutableStateOf(existingProfile?.profileEffectUrl) }
    var showStudioFullscreen by remember { mutableStateOf(false) }
    var showStatusEditor by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    var activeSectionSheet by remember {
        mutableStateOf<String?>(null)
    }
    var arEnabled by remember(existingProfile?.userId) {
        mutableStateOf(existingProfile?.autoReplyEnabled ?: autoReplyEnabled)
    }
    var arMessage by remember(existingProfile?.userId) {
        mutableStateOf(existingProfile?.autoReplyText?.ifBlank { autoReplyText } ?: autoReplyText)
    }
    var arImageUrl by remember(existingProfile?.userId) {
        mutableStateOf(existingProfile?.autoReplyImageUrl?.ifBlank { autoReplyImageUrl } ?: autoReplyImageUrl)
    }
    var arFeedback by remember { mutableStateOf<String?>(null) }
    var arFeedbackOk by remember { mutableStateOf(true) }

    var showDatePicker by remember { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            pendingCropUri = uri
        }
    }

    var sheetVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { sheetVisible = true }

    Dialog(
        onDismissRequest = { if (!isMandatoryFirstSetup) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        ProvideMonoTextSelection(mono = mono) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(mono.bg),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedVisibility(
                visible = sheetVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(durationMillis = 280),
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(durationMillis = 220),
                ) + fadeOut(tween(140)),
                modifier = Modifier.fillMaxSize(),
            ) {
                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = mono.bg,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("arena_profile_setup_dialog"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .widthIn(max = 600.dp)
                            .imePadding(),
                    ) {
                        // Sticky edge-to-edge top bar
                        Surface(
                            color = mono.card,
                            border = BorderStroke(0.8.dp, mono.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (existingProfile == null) "Join Chat Arena" else "Edit Arena Profile",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = mono.ink,
                                    )
                                    Text(
                                        text = "Set your @username, phone number, birth date, and photo.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mono.muted,
                                    )
                                }
                                if (!isMandatoryFirstSetup) {
                                    IconButton(onClick = onDismiss) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = mono.ink)
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {

                // Live Discord-Style Layered Preview + Photo Cropper Trigger
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ArenaLayeredProfileHeader(
                        displayName = displayName.ifBlank { "Your Name" },
                        handle = normalizeArenaHandle(handle).ifBlank { "sleeper" },
                        avatarBase64 = avatarBase64,
                        isPro = isProActive,
                        ringStyleId = proRingStyle,
                        animStyleId = proAnimStyle,
                        nameplateUrl = CosmeticMediaSupport.resolveCosmeticSource(nameplateId, nameplateUrl, cosmetics),
                        profileDesignUrl = CosmeticMediaSupport.resolveCosmeticSource(profileDesignId, profileDesignUrl, cosmetics),
                        avatarDecorationUrl = CosmeticMediaSupport.resolveCosmeticSource(avatarDecorationId, avatarDecorationUrl, cosmetics),
                        profileEffectUrl = CosmeticMediaSupport.resolveCosmeticSource(profileEffectId, profileEffectUrl, cosmetics),
                        avatarSize = 78.dp,
                        badgeNote = "Live Profile Preview",
                    )

                    val serverCode = existingProfile?.homeServerCode?.ifBlank { existingProfile.countryCode }.orEmpty().uppercase()
                    if (serverCode.isNotBlank()) {
                        val serverName = remember(serverCode) { serverCountryName(serverCode) }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = surfaceSubtle,
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier.testTag("own_profile_server_badge"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                CountryIllustrationBadge(countryCode = serverCode, size = 20.dp)
                                Text(
                                    text = "Home Server: $serverName",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = inkPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, smile.divider),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = inkPrimary),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("arena_pick_crop_photo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Upload and crop photo",
                            tint = inkPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (avatarBase64 == null) "Upload & Crop Photo" else "Change & Crop Photo",
                            color = inkPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    if (existingProfile != null) {
                        val activeSt = existingProfile.activeStatus()
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = mono.card,
                            border = BorderStroke(1.dp, mono.divider),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { showStatusEditor = true }
                                .testTag("arena_profile_status_button"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "About Status",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = mono.muted,
                                    )
                                    ArenaStatusThoughtBubble(
                                        emoji = activeSt?.first.orEmpty(),
                                        text = activeSt?.second.orEmpty(),
                                        placeholderText = "Add an About status bubble…",
                                        compact = true,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = mono.pill,
                                    border = BorderStroke(1.dp, mono.divider),
                                ) {
                                    Text(
                                        text = if (activeSt != null) "Edit" else "Add",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = inkPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                "Followers" to "$followersCount",
                                "Following" to "$followingCount",
                            ).forEach { (label, value) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = surfaceSubtle,
                                    border = BorderStroke(1.dp, smile.divider),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = inkPrimary,
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = inkSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val equippedCount = listOfNotNull(
                    nameplateId?.takeIf { it.isNotBlank() },
                    profileDesignId?.takeIf { it.isNotBlank() },
                    avatarDecorationId?.takeIf { it.isNotBlank() },
                    profileEffectId?.takeIf { it.isNotBlank() },
                ).size
                val identitySub = "@${normalizeArenaHandle(handle).ifBlank { "username" }} • ${phoneNumber.ifBlank { "Add phone & birthday" }}"
                val studioSub = if (equippedCount > 0) "$equippedCount cosmetic${if (equippedCount == 1) "" else "s"} equipped" else "Decorations, nameplates & effects"
                val autoReplySub = if (arEnabled) "Active • Replies once every 4 hours per sender" else "Off • Auto-reply when away or sleeping"
                val xpSub = "Lv. $userLevel • $userXp XP • ${userStreakDays}d streak"

                // 1. Identity & Contact Launcher
                ProfileSectionLauncherCard(
                    icon = Icons.Rounded.Person,
                    title = "Identity & Contact",
                    subtitle = identitySub,
                    selected = activeSectionSheet == "identity",
                    onClick = { activeSectionSheet = "identity" },
                    testTag = "arena_accordion_identity",
                )

                // 2. Profile Studio & Cosmetics Launcher
                ProfileSectionLauncherCard(
                    icon = Icons.Rounded.Storefront,
                    title = "Profile Studio & Cosmetics",
                    subtitle = studioSub,
                    selected = activeSectionSheet == "studio",
                    onClick = { activeSectionSheet = "studio" },
                    testTag = "arena_accordion_studio",
                )

                // 3. Auto-Responder Launcher (4-hour per-sender cooldown)
                if (existingProfile != null) {
                    ProfileSectionLauncherCard(
                        icon = Icons.Rounded.AutoMode,
                        title = "Auto-Responder",
                        subtitle = autoReplySub,
                        selected = activeSectionSheet == "auto_reply",
                        onClick = { activeSectionSheet = "auto_reply" },
                        testTag = "arena_accordion_auto_reply",
                    )
                }

                // 4. Sleep XP & Activity Launcher
                ProfileSectionLauncherCard(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "Sleep XP & Activity",
                    subtitle = xpSub,
                    selected = activeSectionSheet == "xp",
                    onClick = { activeSectionSheet = "xp" },
                    testTag = "arena_accordion_xp",
                )

                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = smile.coralIcon,
                    )
                }

                if (existingProfile == null) {
                    Button(
                        onClick = {
                            localError = null
                            val cleanHandle = normalizeArenaHandle(handle)
                            val digits = normalizeArenaPhone(phoneNumber)
                            when {
                                displayName.trim().isEmpty() -> {
                                    localError = "Please enter your display name."
                                    activeSectionSheet = "identity"
                                }
                                cleanHandle.length < 3 -> {
                                    localError = "@username must be at least 3 characters."
                                    activeSectionSheet = "identity"
                                }
                                digits.length !in 6..18 -> {
                                    localError = "Enter a valid phone number (6–18 digits)."
                                    activeSectionSheet = "identity"
                                }
                                birthDate.isBlank() -> {
                                    localError = "Please pick your date."
                                    activeSectionSheet = "identity"
                                }
                                else -> onSaveProfile(
                                    cleanHandle,
                                    displayName.trim(),
                                    phoneNumber.trim(),
                                    birthDate,
                                    bio.trim(),
                                    avatarBase64,
                                    proRingStyle,
                                    proAnimStyle,
                                    nameplateId,
                                    nameplateUrl,
                                    profileDesignId,
                                    profileDesignUrl,
                                    avatarDecorationId,
                                    avatarDecorationUrl,
                                    profileEffectId,
                                    profileEffectUrl,
                                ) { ok, msg ->
                                    if (ok) onDismiss() else localError = msg
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentBg,
                            contentColor = accentFg,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("arena_save_profile_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(color = accentFg, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = "Save & Enter Chat Arena",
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

    val fieldColors = monoTextFieldColors(mono)
    val switchColors = monoSwitchColors(mono)
    val profileSheetMeta = when (activeSectionSheet) {
        "identity" -> Triple(Icons.Rounded.Person, "Identity & Contact", "@${normalizeArenaHandle(handle).ifBlank { "username" }}")
        "studio" -> Triple(Icons.Rounded.Storefront, "Profile Studio & Cosmetics", "Decorations, nameplates & effects")
        "auto_reply" -> Triple(Icons.Rounded.AutoMode, "Auto-Responder", if (arEnabled) "Active • 4h cooldown" else "Off")
        "xp" -> Triple(Icons.Rounded.EmojiEvents, "Sleep XP & Activity", "Lv. $userLevel • $userXp XP")
        else -> null
    }

    if (profileSheetMeta != null && activeSectionSheet != null) {
        SteadyBottomSheetOverlay(
            visible = true,
            title = profileSheetMeta.second,
            subtitle = profileSheetMeta.third,
            headerIcon = profileSheetMeta.first,
            testTag = "arena_profile_sheet_${activeSectionSheet}",
            closeButtonTestTag = "arena_profile_sheet_close_button",
            onClose = { activeSectionSheet = null },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (activeSectionSheet) {
                    "identity" -> {
                        if (!localError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = smile.coralSoft,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = localError!!,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = smile.coralIcon,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(60); localError = null },
                            label = { Text("Display Name *") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("arena_setup_name"),
                        )

                        OutlinedTextField(
                            value = handle,
                            onValueChange = { handle = normalizeArenaHandle(it); localError = null },
                            label = { Text("@Username *") },
                            placeholder = { Text("e.g. hanif_sleep") },
                            leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                            trailingIcon = {
                                if (handle.isNotBlank()) {
                                    val ctx = LocalContext.current
                                    IconButton(
                                        onClick = {
                                            val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                            cm?.setPrimaryClip(android.content.ClipData.newPlainText("Username", "@$handle"))
                                            android.widget.Toast.makeText(ctx, "Copied @$handle", android.widget.Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("arena_copy_my_handle_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy username",
                                            tint = inkPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            },
                            supportingText = { Text("Unique 3–24 lowercase letters, numbers, or _") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("arena_setup_handle"),
                        )

                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { phoneNumber = it.take(22); localError = null },
                            label = { Text("Phone Number *") },
                            placeholder = { Text("+880 1338-602917") },
                            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                            supportingText = { Text("Friends can add you privately by this number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("arena_setup_phone"),
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = surfaceSubtle,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showDatePicker = true }
                                .testTag("arena_setup_date_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = "Select date",
                                    tint = inkPrimary,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Date / Birthday *",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = inkSecondary,
                                    )
                                    Text(
                                        text = birthDate.ifBlank { "Tap to pick date" },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (birthDate.isBlank()) FontWeight.Normal else FontWeight.SemiBold,
                                        ),
                                        color = if (birthDate.isBlank()) inkSecondary else inkPrimary,
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it.take(180) },
                            label = { Text("Calm Status / Bio (optional)") },
                            placeholder = { Text("Peaceful sleeper • Ready for challenges") },
                            maxLines = 2,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (existingProfile != null) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    localError = null
                                    val cleanHandle = normalizeArenaHandle(handle)
                                    val digits = normalizeArenaPhone(phoneNumber)
                                    when {
                                        displayName.trim().isEmpty() -> localError = "Please enter your display name."
                                        cleanHandle.length < 3 -> localError = "@username must be at least 3 characters."
                                        digits.length !in 6..18 -> localError = "Enter a valid phone number (6–18 digits)."
                                        birthDate.isBlank() -> localError = "Please pick your date."
                                        else -> onSaveProfile(
                                            cleanHandle,
                                            displayName.trim(),
                                            phoneNumber.trim(),
                                            birthDate,
                                            bio.trim(),
                                            avatarBase64,
                                            proRingStyle,
                                            proAnimStyle,
                                            nameplateId,
                                            nameplateUrl,
                                            profileDesignId,
                                            profileDesignUrl,
                                            avatarDecorationId,
                                            avatarDecorationUrl,
                                            profileEffectId,
                                            profileEffectUrl,
                                        ) { ok, msg ->
                                            if (ok) activeSectionSheet = null else localError = msg
                                        }
                                    }
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentBg,
                                    contentColor = accentFg,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("arena_save_identity_button"),
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(color = accentFg, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(
                                        text = "Save Identity",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    "studio" -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = mono.card,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    activeSectionSheet = null
                                    showStudioFullscreen = true
                                }
                                .testTag("arena_open_studio_card"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(accentBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        tint = accentFg,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Open Profile Studio",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = inkPrimary,
                                        )
                                        if (isProActive) ArenaProBadgePill(compact = true)
                                    }
                                    Text(
                                        text = "Browse animated decorations, nameplates & effects",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open Profile Studio",
                                    tint = inkPrimary,
                                )
                            }
                        }
                    }

                    "auto_reply" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enable Auto-Reply",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = inkPrimary,
                                )
                                Text(
                                    text = "Sends once per person every 4 hours when they message you while you are offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = inkSecondary,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = arEnabled,
                                onCheckedChange = { next ->
                                    arEnabled = next
                                    arFeedback = null
                                    if (!next || arMessage.isNotBlank() || arImageUrl.startsWith("https://")) {
                                        onSaveAutoResponder(next, arMessage, arImageUrl) { ok, msg ->
                                            arFeedbackOk = ok
                                            arFeedback = msg
                                        }
                                    } else {
                                        arFeedbackOk = true
                                        arFeedback = "Enter an auto-reply message or image URL below, then tap Save."
                                    }
                                },
                                colors = switchColors,
                                modifier = Modifier.testTag("arena_auto_reply_switch"),
                            )
                        }

                        OutlinedTextField(
                            value = arMessage,
                            onValueChange = { arMessage = it.take(500) },
                            label = { Text("Auto-Reply Message") },
                            placeholder = { Text("I'm resting right now — I'll reply when I wake up!") },
                            minLines = 2,
                            maxLines = 4,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("arena_auto_reply_message"),
                        )

                        OutlinedTextField(
                            value = arImageUrl,
                            onValueChange = { arImageUrl = it.take(500) },
                            label = { Text("Optional Image URL (https://)") },
                            placeholder = { Text("https://example.com/away-banner.jpg") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("arena_auto_reply_image_url"),
                        )

                        if (!arFeedback.isNullOrBlank()) {
                            Text(
                                text = arFeedback!!,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = if (arFeedbackOk) smile.successIcon else smile.coralIcon,
                            )
                        }

                        Button(
                            onClick = {
                                arFeedback = null
                                onSaveAutoResponder(arEnabled, arMessage, arImageUrl) { ok, msg ->
                                    arFeedbackOk = ok
                                    arFeedback = msg
                                }
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentBg,
                                contentColor = accentFg,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("arena_save_auto_reply_button"),
                        ) {
                            Text("Save Auto-Responder", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }

                    "xp" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ProfileStatPill(
                                label = "Level",
                                value = "Lv. $userLevel",
                                bg = surfaceSubtle,
                                fg = inkPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            ProfileStatPill(
                                label = "Total XP",
                                value = "$userXp",
                                bg = surfaceSubtle,
                                fg = inkPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            ProfileStatPill(
                                label = "Streak",
                                value = "${userStreakDays}d",
                                bg = surfaceSubtle,
                                fg = inkPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (xpHistory.isNotEmpty()) {
                            var showAllXp by remember(xpHistory.size) { mutableStateOf(false) }
                            val displayedXp = if (showAllXp) xpHistory else xpHistory.take(5)
                            HorizontalDivider(color = mono.divider)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Recent XP Earned (${xpHistory.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = inkSecondary,
                                )
                                if (xpHistory.size > 5) {
                                    TextButton(
                                        onClick = { showAllXp = !showAllXp },
                                        colors = ButtonDefaults.textButtonColors(contentColor = inkPrimary),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = if (showAllXp) "Show less" else "Show all (${xpHistory.size})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                            val fmt = remember { SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()) }
                            displayedXp.forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.sourceTitle,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${entry.category} • ${fmt.format(Date(entry.timestampMs))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = inkSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = surfaceSubtle,
                                        border = BorderStroke(0.6.dp, mono.divider),
                                    ) {
                                        Text(
                                            text = "+${entry.xpDelta} XP",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = inkPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Complete sleep sessions, nightly reads, or Arena events to build your XP history.",
                                style = MaterialTheme.typography.bodySmall,
                                color = inkSecondary,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = mono.card),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { ms ->
                            val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                            birthDate = fmt.format(Date(ms))
                        }
                        showDatePicker = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = mono.ink),
                ) {
                    Text("Confirm", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = mono.muted),
                ) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = mono.card,
                    titleContentColor = mono.ink,
                    headlineContentColor = mono.ink,
                    weekdayContentColor = mono.muted,
                    subheadContentColor = mono.muted,
                    yearContentColor = mono.ink,
                    currentYearContentColor = mono.ink,
                    selectedYearContentColor = mono.accentFg,
                    selectedYearContainerColor = mono.accentBg,
                    dayContentColor = mono.ink,
                    selectedDayContentColor = mono.accentFg,
                    selectedDayContainerColor = mono.accentBg,
                    todayContentColor = mono.ink,
                    todayDateBorderColor = mono.ink,
                ),
            )
        }
    }

    pendingCropUri?.let { uri ->
        ImageCropperDialog(
            imageUri = uri,
            onCroppedBase64 = { base64 ->
                avatarBase64 = base64
                pendingCropUri = null
                if (existingProfile != null) {
                    val cleanHandle = normalizeArenaHandle(handle)
                    val digits = normalizeArenaPhone(phoneNumber)
                    if (displayName.trim().isNotEmpty() && cleanHandle.length >= 3 && digits.length in 6..18 && birthDate.isNotBlank()) {
                        onSaveProfile(
                            cleanHandle,
                            displayName.trim(),
                            phoneNumber.trim(),
                            birthDate,
                            bio.trim(),
                            base64,
                            proRingStyle,
                            proAnimStyle,
                            nameplateId,
                            nameplateUrl,
                            profileDesignId,
                            profileDesignUrl,
                            avatarDecorationId,
                            avatarDecorationUrl,
                            profileEffectId,
                            profileEffectUrl,
                        ) { ok, msg ->
                            if (!ok) localError = msg
                        }
                    }
                }
            },
            onDismiss = { pendingCropUri = null },
        )
    }

    if (showStatusEditor && existingProfile != null) {
        ArenaStatusEditorDialog(
            displayName = displayName.ifBlank { existingProfile.displayName },
            avatarBase64 = avatarBase64,
            isPro = isProActive,
            decorationUrl = CosmeticMediaSupport.resolveCosmeticSource(avatarDecorationId, avatarDecorationUrl, cosmetics),
            initialEmoji = existingProfile.statusEmoji,
            initialText = existingProfile.statusText,
            initialVisibility = existingProfile.statusVisibility,
            onSave = onSaveStatus,
            onDismiss = { showStatusEditor = false },
        )
    }

    if (showStudioFullscreen) {
        ArenaProfileStudioDialog(
            displayName = displayName.ifBlank { "Your Name" },
            handle = normalizeArenaHandle(handle).ifBlank { "sleeper" },
            avatarBase64 = avatarBase64,
            isProActive = isProActive,
            cosmetics = cosmetics,
            cosmeticsLoaded = cosmeticsLoaded,
            ownedCosmeticIds = ownedCosmeticIds,
            sperxBalance = sperxBalance,
            initialEquipped = ArenaEquippedCosmetics(
                nameplateId = nameplateId,
                nameplateUrl = nameplateUrl,
                profileDesignId = profileDesignId,
                profileDesignUrl = profileDesignUrl,
                avatarDecorationId = avatarDecorationId,
                avatarDecorationUrl = avatarDecorationUrl,
                profileEffectId = profileEffectId,
                profileEffectUrl = profileEffectUrl,
            ),
            onPurchaseCosmetic = onPurchaseCosmetic,
            onOpenSubscription = onOpenSubscription,
            onApply = { eq, done ->
                if (existingProfile != null) {
                    onSaveCosmetics(eq) { ok, msg ->
                        if (ok) {
                            nameplateId = eq.nameplateId
                            nameplateUrl = eq.nameplateUrl
                            profileDesignId = eq.profileDesignId
                            profileDesignUrl = eq.profileDesignUrl
                            avatarDecorationId = eq.avatarDecorationId
                            avatarDecorationUrl = eq.avatarDecorationUrl
                            profileEffectId = eq.profileEffectId
                            profileEffectUrl = eq.profileEffectUrl
                        }
                        done(ok, msg)
                    }
                } else {
                    nameplateId = eq.nameplateId
                    nameplateUrl = eq.nameplateUrl
                    profileDesignId = eq.profileDesignId
                    profileDesignUrl = eq.profileDesignUrl
                    avatarDecorationId = eq.avatarDecorationId
                    avatarDecorationUrl = eq.avatarDecorationUrl
                    profileEffectId = eq.profileEffectId
                    profileEffectUrl = eq.profileEffectUrl
                    done(true, "Applied")
                }
            },
            onDismiss = { showStudioFullscreen = false },
        )
    }
}

@Composable
private fun ProfileSectionLauncherCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val mono = rememberMonoPalette()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) mono.pill else mono.card,
        border = BorderStroke(1.dp, if (selected) mono.ink else mono.divider),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (selected) mono.accentBg else mono.pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) mono.accentFg else mono.ink,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = mono.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open $title",
                tint = mono.muted,
            )
        }
    }
}

@Composable
private fun ProfileStatPill(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = fg,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.85f),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
