package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AdminTargetedNotification
import com.example.data.ArenaDirectoryMember
import com.example.ui.components.monoTextFieldColors
import com.example.ui.components.rememberMonoPalette
import com.example.util.CountryCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminPushNotificationsSection(
    notifications: List<AdminTargetedNotification>,
    directoryMembers: List<ArenaDirectoryMember>,
    onPublish: (
        title: String,
        message: String,
        imageUrl: String,
        audienceType: String,
        targetUid: String,
        targetDisplayName: String,
        targetCountryCode: String,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onDelete: (AdminTargetedNotification) -> Unit,
) {
    val mono = rememberMonoPalette()
    val fieldColors = monoTextFieldColors(mono)

    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var audienceType by remember { mutableStateOf(AdminTargetedNotification.AUDIENCE_ALL) }
    var selectedMember by remember { mutableStateOf<ArenaDirectoryMember?>(null) }
    var memberQuery by remember { mutableStateOf("") }
    var selectedCountryCode by remember { mutableStateOf("BD") }
    var countryQuery by remember { mutableStateOf("") }

    var isSending by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<AdminTargetedNotification?>(null) }

    val matchingMembers = remember(directoryMembers, memberQuery) {
        val q = memberQuery.trim().lowercase()
        val list = if (q.isEmpty()) directoryMembers
        else directoryMembers.filter {
            it.displayName.lowercase().contains(q) ||
                it.handle.lowercase().contains(q) ||
                it.userId.lowercase().contains(q)
        }
        list.take(12)
    }

    val context = LocalContext.current
    val allCountries = remember(context) { CountryCatalog.all(context) }
    val matchingCountries = remember(countryQuery, allCountries) {
        val q = countryQuery.trim().lowercase()
        if (q.isEmpty()) allCountries.take(16)
        else allCountries.filter {
            it.name.lowercase().contains(q) || it.code.lowercase().contains(q)
        }.take(16)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Honest Delivery Disclosure Banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.pill,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = mono.ink,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Delivery note: Notifications arrive immediately while the app is open via Firestore real-time sync, and periodically in the background via Android WorkManager (~15 min interval). Instant wake-up push when the app is force-killed requires Firebase Cloud Messaging (FCM) + Cloud Functions, which are not configured in this project.",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                    )
                }
            }
        }

        // Composer Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(mono.pill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = mono.ink,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Send Targeted Notification",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            Text(
                                text = "Target everyone, a single member, or a country lounge.",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(100); statusText = null },
                        label = { Text("Title *") },
                        placeholder = { Text("e.g. Evening Calm Challenge") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_notif_title_input"),
                    )

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it.take(600); statusText = null },
                        label = { Text("Message *") },
                        placeholder = { Text("Short message shown inside notification…") },
                        minLines = 2,
                        maxLines = 4,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_notif_message_input"),
                    )

                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it.trim().take(400); statusText = null },
                        label = { Text("Optional Image URL (https:// BigPictureStyle)") },
                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_notif_image_input"),
                    )

                    HorizontalDivider(color = mono.divider)

                    Text(
                        text = "Audience",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = mono.ink,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AdminTargetedNotification.AUDIENCE_ALL to "Everyone",
                            AdminTargetedNotification.AUDIENCE_USER to "Person",
                            AdminTargetedNotification.AUDIENCE_COUNTRY to "Country",
                        ).forEach { (value, label) ->
                            val selected = audienceType == value
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) mono.accentBg else mono.pill,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { audienceType = value },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = when (value) {
                                            AdminTargetedNotification.AUDIENCE_USER -> Icons.Rounded.Person
                                            AdminTargetedNotification.AUDIENCE_COUNTRY -> Icons.Rounded.Public
                                            else -> Icons.Rounded.NotificationsActive
                                        },
                                        contentDescription = null,
                                        tint = if (selected) mono.accentFg else mono.ink,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) mono.accentFg else mono.ink,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    if (audienceType == AdminTargetedNotification.AUDIENCE_USER) {
                        OutlinedTextField(
                            value = memberQuery,
                            onValueChange = { memberQuery = it.take(50) },
                            label = { Text("Search member by name or @handle") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (selectedMember != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = mono.accentBg,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Selected: ${selectedMember!!.displayName} (@${selectedMember!!.handle})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = mono.accentFg,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    TextButton(onClick = { selectedMember = null }) {
                                        Text("Change", color = mono.accentFg)
                                    }
                                }
                            }
                        }
                        if (matchingMembers.isEmpty()) {
                            Text(
                                text = "No matching members found in Arena directory.",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                matchingMembers.take(6).forEach { member ->
                                    val picked = selectedMember?.userId == member.userId
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (picked) mono.pill else mono.card,
                                        border = BorderStroke(1.dp, if (picked) mono.ink else mono.divider),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedMember = member },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.Person, contentDescription = null, tint = mono.ink, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = member.displayName.ifBlank { "Member" },
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = mono.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "@${member.handle}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = mono.muted,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (audienceType == AdminTargetedNotification.AUDIENCE_COUNTRY) {
                        OutlinedTextField(
                            value = countryQuery,
                            onValueChange = { countryQuery = it.take(40) },
                            label = { Text("Search country") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(matchingCountries, key = { it.code }) { c ->
                                val picked = selectedCountryCode.equals(c.code, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (picked) mono.accentBg else mono.pill,
                                    modifier = Modifier
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { selectedCountryCode = c.code },
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                    ) {
                                        Text(
                                            text = "${c.name} (${c.code})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (picked) mono.accentFg else mono.ink,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!statusText.isNullOrBlank()) {
                        Text(
                            text = statusText!!,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isError) Color(0xFFDC2626) else Color(0xFF16A34A),
                        )
                    }

                    Button(
                        onClick = {
                            if (isSending) return@Button
                            when {
                                title.trim().isEmpty() -> {
                                    statusText = "Enter a notification title."
                                    isError = true
                                }
                                message.trim().isEmpty() -> {
                                    statusText = "Enter a notification message."
                                    isError = true
                                }
                                imageUrl.isNotBlank() && !imageUrl.startsWith("https://") -> {
                                    statusText = "Image URL must start with https://"
                                    isError = true
                                }
                                audienceType == AdminTargetedNotification.AUDIENCE_USER && selectedMember == null -> {
                                    statusText = "Select a member to notify."
                                    isError = true
                                }
                                else -> {
                                    isSending = true
                                    statusText = null
                                    onPublish(
                                        title.trim(),
                                        message.trim(),
                                        imageUrl.trim(),
                                        audienceType,
                                        if (audienceType == AdminTargetedNotification.AUDIENCE_USER) selectedMember?.userId.orEmpty() else "",
                                        if (audienceType == AdminTargetedNotification.AUDIENCE_USER) selectedMember?.displayName.orEmpty() else "",
                                        if (audienceType == AdminTargetedNotification.AUDIENCE_COUNTRY) selectedCountryCode else "",
                                    ) { ok, msg ->
                                        isSending = false
                                        isError = !ok
                                        statusText = msg
                                        if (ok) {
                                            title = ""
                                            message = ""
                                            imageUrl = ""
                                            selectedMember = null
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !isSending,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = mono.accentBg,
                            contentColor = mono.accentFg,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_notif_send_button"),
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(color = mono.accentFg, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Sending…", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Send Notification", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Live Notification Preview
        if (title.isNotBlank() || message.isNotBlank() || imageUrl.startsWith("https://")) {
            item {
                Text(
                    text = "OS Notification Preview",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = mono.muted,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(mono.accentBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = mono.accentFg,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Text(
                                text = "Smilesleep • now",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = mono.muted,
                            )
                        }
                        Text(
                            text = title.ifBlank { "Notification Title" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                        Text(
                            text = message.ifBlank { "Your notification body appears here." },
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                        if (imageUrl.startsWith("https://")) {
                            AsyncImage(
                                model = imageUrl,
                                contentDescription = "Notification image preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 110.dp, max = 165.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        }
                    }
                }
            }
        }

        // Sent History
        item {
            Text(
                text = "Sent Notifications (${notifications.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = mono.muted,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
        if (notifications.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No targeted notifications sent yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mono.muted,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(notifications, key = { it.id }) { n ->
                val dateLabel = remember(n.createdAtMs) {
                    if (n.createdAtMs > 0L) {
                        SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(n.createdAtMs))
                    } else "Just now"
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = n.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${n.audienceSummary()} • $dateLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.muted,
                                )
                            }
                            IconButton(onClick = { pendingDelete = n }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete notification",
                                    tint = Color(0xFFDC2626),
                                )
                            }
                        }
                        Text(
                            text = n.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.ink,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Notification Record?") },
            text = { Text("Remove \"${item.title}\" from Firestore? Already-posted OS notifications won't be recalled.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(item)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}
