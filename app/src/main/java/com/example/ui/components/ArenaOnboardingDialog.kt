package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ArenaCosmeticCategory
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaProAnimStyle
import com.example.data.ArenaProRingStyle
import com.example.data.ArenaUserProfile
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
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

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
    var selectedCosmeticCategory by remember { mutableStateOf(ArenaCosmeticCategory.AVATAR_DECORATION) }
    var localError by remember { mutableStateOf<String?>(null) }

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

    Dialog(
        onDismissRequest = { if (!isMandatoryFirstSetup) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = smile.cardSurface,
            border = BorderStroke(1.dp, smile.divider),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .imePadding()
                .testTag("arena_profile_setup_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (existingProfile == null) "Join Chat Arena" else "Edit Arena Profile",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Set your @username, phone number, birth date, and photo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!isMandatoryFirstSetup) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                }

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
                        nameplateUrl = nameplateUrl,
                        profileDesignUrl = profileDesignUrl,
                        avatarDecorationUrl = avatarDecorationUrl,
                        profileEffectUrl = profileEffectUrl,
                        avatarSize = 78.dp,
                        badgeNote = "Live Profile Preview",
                    )

                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("arena_pick_crop_photo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Upload and crop photo",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (avatarBase64 == null) "Upload & Crop Photo" else "Change & Crop Photo",
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(60) },
                    label = { Text("Display Name *") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("arena_setup_name"),
                )

                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = normalizeArenaHandle(it) },
                    label = { Text("@Username *") },
                    placeholder = { Text("e.g. hanif_sleep") },
                    leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                    supportingText = { Text("Unique 3–24 lowercase letters, numbers, or _") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("arena_setup_handle"),
                )

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it.take(22) },
                    label = { Text("Phone Number *") },
                    placeholder = { Text("+880 1338-602917") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    supportingText = { Text("Friends can add you privately by this number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("arena_setup_phone"),
                )

                // Date Picker Row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = smile.mutedPill,
                    border = BorderStroke(1.dp, smile.divider),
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
                            tint = primary,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Date / Birthday 📅 *",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = birthDate.ifBlank { "Tap to pick date" },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (birthDate.isBlank()) FontWeight.Normal else FontWeight.SemiBold,
                                ),
                                color = if (birthDate.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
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
                    modifier = Modifier.fillMaxWidth(),
                )

                // Pro Cosmetics Customizer (Ring Colors & Animations)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.blueSoft.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Avatar Ring & Animation",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f),
                            )
                            if (!isProActive) {
                                TextButton(onClick = onOpenSubscription) {
                                    Text("Unlock Pro", maxLines = 1, softWrap = false)
                                }
                            } else {
                                ArenaProBadgePill(compact = true)
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ArenaProRingStyle.entries.forEach { ring ->
                                val selected = proRingStyle == ring.id
                                val locked = ring != ArenaProRingStyle.CLASSIC && !isProActive
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) primary else smile.cardSurface,
                                    border = BorderStroke(1.dp, if (selected) primary else smile.divider),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            if (locked) onOpenSubscription() else proRingStyle = ring.id
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(ring.colors.map { Color(it) })),
                                        )
                                        Text(
                                            text = ring.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        if (locked) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ArenaProAnimStyle.entries.forEach { anim ->
                                val selected = proAnimStyle == anim.id
                                val locked = anim != ArenaProAnimStyle.NONE && !isProActive
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (locked) onOpenSubscription() else proAnimStyle = anim.id
                                    },
                                    label = { Text(anim.label, maxLines = 1, softWrap = false) },
                                    trailingIcon = if (locked) {
                                        { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                )
                            }
                        }
                    }
                }

                // Discord-Style 4-Category Profile Customization Studio
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.mutedPill.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Profile Studio (Collectibles)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ArenaCosmeticCategory.entries.forEach { cat ->
                                val selected = selectedCosmeticCategory == cat
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) primary else smile.cardSurface,
                                    border = BorderStroke(1.dp, if (selected) primary else smile.divider),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { selectedCosmeticCategory = cat }
                                        .testTag("cosmetic_cat_${cat.id}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                    ) {
                                        Text(
                                            text = cat.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }

                        val categoryItems = remember(cosmetics, selectedCosmeticCategory) {
                            cosmetics.filter { it.parsedCategory == selectedCosmeticCategory }
                        }
                        val equippedId = when (selectedCosmeticCategory) {
                            ArenaCosmeticCategory.NAMEPLATE -> nameplateId
                            ArenaCosmeticCategory.PROFILE_DESIGN -> profileDesignId
                            ArenaCosmeticCategory.AVATAR_DECORATION -> avatarDecorationId
                            ArenaCosmeticCategory.PROFILE_EFFECT -> profileEffectId
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // "None" option to unequip cleanly
                            val noneSelected = equippedId.isNullOrBlank()
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (noneSelected) smile.blueSoft else smile.cardSurface,
                                border = BorderStroke(if (noneSelected) 1.6.dp else 1.dp, if (noneSelected) primary else smile.divider),
                                modifier = Modifier
                                    .width(86.dp)
                                    .height(104.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        when (selectedCosmeticCategory) {
                                            ArenaCosmeticCategory.NAMEPLATE -> {
                                                nameplateId = null
                                                nameplateUrl = null
                                            }
                                            ArenaCosmeticCategory.PROFILE_DESIGN -> {
                                                profileDesignId = null
                                                profileDesignUrl = null
                                            }
                                            ArenaCosmeticCategory.AVATAR_DECORATION -> {
                                                avatarDecorationId = null
                                                avatarDecorationUrl = null
                                            }
                                            ArenaCosmeticCategory.PROFILE_EFFECT -> {
                                                profileEffectId = null
                                                profileEffectUrl = null
                                            }
                                        }
                                    },
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(8.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "None", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "None",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                    )
                                }
                            }

                            categoryItems.forEach { item ->
                                val isSelected = equippedId == item.id
                                val isLocked = item.isProOnly && !isProActive
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) smile.blueSoft else smile.cardSurface,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.8.dp else 1.dp,
                                        color = if (isSelected) primary else smile.divider,
                                    ),
                                    modifier = Modifier
                                        .width(104.dp)
                                        .height(104.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (isLocked) {
                                                onOpenSubscription()
                                            } else {
                                                when (selectedCosmeticCategory) {
                                                    ArenaCosmeticCategory.NAMEPLATE -> {
                                                        nameplateId = item.id
                                                        nameplateUrl = item.imageUrl
                                                    }
                                                    ArenaCosmeticCategory.PROFILE_DESIGN -> {
                                                        profileDesignId = item.id
                                                        profileDesignUrl = item.imageUrl
                                                    }
                                                    ArenaCosmeticCategory.AVATAR_DECORATION -> {
                                                        avatarDecorationId = item.id
                                                        avatarDecorationUrl = item.imageUrl
                                                    }
                                                    ArenaCosmeticCategory.PROFILE_EFFECT -> {
                                                        profileEffectId = item.id
                                                        profileEffectUrl = item.imageUrl
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("cosmetic_item_${item.id}"),
                                ) {
                                    Box(modifier = Modifier.padding(6.dp)) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(item.imageUrl)
                                                    .crossfade(true)
                                                    .build(),
                                                contentDescription = item.title,
                                                contentScale = if (selectedCosmeticCategory == ArenaCosmeticCategory.AVATAR_DECORATION) {
                                                    ContentScale.Fit
                                                } else {
                                                    ContentScale.Crop
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(64.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF101B2E)),
                                            )
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (item.isProOnly) primary else smile.successIcon,
                                            modifier = Modifier.align(Alignment.TopEnd),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                if (isLocked) {
                                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(9.dp))
                                                }
                                                Text(
                                                    text = if (item.isProOnly) "PRO" else "FREE",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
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

                        if (categoryItems.isEmpty()) {
                            Text(
                                text = "No ${selectedCosmeticCategory.label.lowercase()} added yet. Admins can add animated PNG/WebP links in Admin Studio → Cosmetics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = smile.coralIcon,
                    )
                }

                Button(
                    onClick = {
                        localError = null
                        val cleanHandle = normalizeArenaHandle(handle)
                        val digits = normalizeArenaPhone(phoneNumber)
                        when {
                            displayName.trim().isEmpty() -> localError = "Please enter your display name."
                            cleanHandle.length < 3 -> localError = "@username must be at least 3 characters."
                            digits.length !in 6..18 -> localError = "Enter a valid phone number (6–18 digits)."
                            birthDate.isBlank() -> localError = "Please pick your date 📅."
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
                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("arena_save_profile_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = if (existingProfile == null) "Save & Enter Chat Arena" else "Save Profile Changes",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { ms ->
                            val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                            birthDate = fmt.format(Date(ms))
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    pendingCropUri?.let { uri ->
        ImageCropperDialog(
            imageUri = uri,
            onCroppedBase64 = { base64 ->
                avatarBase64 = base64
                pendingCropUri = null
            },
            onDismiss = { pendingCropUri = null },
        )
    }
}
