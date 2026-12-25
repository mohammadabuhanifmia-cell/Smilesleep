package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ArenaChatRoom
import com.example.data.ArenaContact
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaMessage
import com.example.data.ArenaUserProfile
import com.example.ui.theme.SmileTheme

private data class ForwardTargetItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val avatarBase64: String? = null,
    val isRoom: Boolean,
    val room: ArenaChatRoom? = null,
    val userProfile: ArenaUserProfile? = null,
)

@Composable
fun ForwardMessageModal(
    sourceMessage: ArenaMessage,
    myUid: String,
    dmRooms: List<ArenaChatRoom>,
    contacts: List<ArenaContact>,
    directory: List<ArenaDirectoryMember>,
    peerProfilesCache: Map<String, ArenaUserProfile>,
    onConfirmForward: (List<ArenaChatRoom>, List<ArenaUserProfile>) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val selectedKeys = remember { mutableStateListOf<String>() }

    val frequentTargets = remember(dmRooms, contacts, peerProfilesCache, myUid) {
        val seenUids = mutableSetOf<String>()
        val items = mutableListOf<ForwardTargetItem>()
        // Contacts first (frequently contacted)
        contacts.take(8).forEach { contact ->
            if (contact.contactUid != myUid && seenUids.add(contact.contactUid)) {
                val cached = peerProfilesCache[contact.contactUid]
                items += ForwardTargetItem(
                    key = "user_${contact.contactUid}",
                    title = contact.preferredName,
                    subtitle = "@${contact.handle}",
                    avatarBase64 = contact.avatarBase64 ?: cached?.avatarBase64,
                    isRoom = false,
                    userProfile = cached ?: ArenaUserProfile(
                        userId = contact.contactUid,
                        handle = contact.handle,
                        displayName = contact.displayName,
                        phoneNumber = contact.phoneNumber,
                        phoneNormalized = "",
                        birthDate = "",
                        avatarBase64 = contact.avatarBase64,
                        isPro = contact.isPro,
                        proRingStyle = contact.proRingStyle,
                        proAnimStyle = contact.proAnimStyle,
                    ),
                )
            }
        }
        items
    }

    val recentTargets = remember(dmRooms, directory, peerProfilesCache, myUid, contacts) {
        val seenRoomIds = mutableSetOf<String>()
        val seenPeerUids = mutableSetOf<String>()
        val list = mutableListOf<ForwardTargetItem>()
        dmRooms.sortedByDescending { it.lastMessageAtMs }.forEach { room ->
            if (room.id != sourceMessage.chatId && seenRoomIds.add(room.id)) {
                val peerUid = room.memberUids.firstOrNull { it != myUid }
                val cached = peerUid?.let { peerProfilesCache[it] }
                val contact = peerUid?.let { uid -> contacts.firstOrNull { it.contactUid == uid } }
                val label = when {
                    room.isGlobal || room.isEvent -> room.title
                    contact != null -> contact.preferredName
                    cached != null -> cached.displayName
                    else -> room.title.ifBlank { "Direct Chat" }
                }
                val sub = when {
                    room.isGlobal -> "Lounge Room"
                    room.isEvent -> "Event Group"
                    cached != null -> "@${cached.handle}"
                    contact != null -> "@${contact.handle}"
                    else -> room.lastMessageText.take(40).ifBlank { "Direct message" }
                }
                if (peerUid != null) seenPeerUids.add(peerUid)
                list += ForwardTargetItem(
                    key = "room_${room.id}",
                    title = label,
                    subtitle = sub,
                    avatarBase64 = contact?.avatarBase64 ?: cached?.avatarBase64,
                    isRoom = true,
                    room = room,
                )
            }
        }
        directory.forEach { member ->
            if (member.userId != myUid && member.userId !in seenPeerUids && contacts.none { it.contactUid == member.userId }) {
                list += ForwardTargetItem(
                    key = "user_${member.userId}",
                    title = member.displayName,
                    subtitle = "@${member.handle}",
                    avatarBase64 = member.avatarBase64,
                    isRoom = false,
                    userProfile = member.toArenaProfile(),
                )
            }
        }
        list
    }

    val allTargetsByKey = remember(frequentTargets, recentTargets) {
        (frequentTargets + recentTargets).associateBy { it.key }
    }

    val query = searchQuery.trim().lowercase()
    val filteredFrequent = remember(frequentTargets, query) {
        if (query.isEmpty()) frequentTargets else frequentTargets.filter {
            it.title.lowercase().contains(query) || it.subtitle.lowercase().contains(query)
        }
    }
    val filteredRecent = remember(recentTargets, query) {
        if (query.isEmpty()) recentTargets else recentTargets.filter {
            it.title.lowercase().contains(query) || it.subtitle.lowercase().contains(query)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BackHandler { onDismiss() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // WhatsApp-style header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("forward_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    if (searchExpanded) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search name or @username...") },
                            singleLine = true,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("forward_search_input"),
                        )
                        IconButton(onClick = {
                            searchQuery = ""
                            searchExpanded = false
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close search")
                        }
                    } else {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Forward to...",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 20.sp,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (selectedKeys.isNotEmpty()) {
                                Text(
                                    text = "${selectedKeys.size} selected",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF16A34A),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        IconButton(
                            onClick = { searchExpanded = true },
                            modifier = Modifier.testTag("forward_search_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search contacts",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }

                HorizontalDivider(color = smile.divider)

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = if (selectedKeys.isNotEmpty()) 96.dp else 24.dp),
                ) {
                    if (filteredFrequent.isNotEmpty()) {
                        item {
                            Text(
                                text = "Frequently contacted",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            )
                        }
                        items(filteredFrequent, key = { "freq_${it.key}" }) { item ->
                            ForwardPickerRow(
                                item = item,
                                selected = item.key in selectedKeys,
                                onToggle = {
                                    if (item.key in selectedKeys) selectedKeys.remove(item.key)
                                    else selectedKeys.add(item.key)
                                },
                            )
                        }
                    }

                    if (filteredRecent.isNotEmpty()) {
                        item {
                            Text(
                                text = "Recent chats",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            )
                        }
                        items(filteredRecent, key = { "rec_${it.key}" }) { item ->
                            ForwardPickerRow(
                                item = item,
                                selected = item.key in selectedKeys,
                                onToggle = {
                                    if (item.key in selectedKeys) selectedKeys.remove(item.key)
                                    else selectedKeys.add(item.key)
                                },
                            )
                        }
                    }

                    if (filteredFrequent.isEmpty() && filteredRecent.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "No matching contacts or chats found.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Bottom WhatsApp-style selected recipient bar + Send FAB
                if (selectedKeys.isNotEmpty()) {
                    val names = selectedKeys.mapNotNull { allTargetsByKey[it]?.title }.joinToString(", ")
                    Surface(
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = names,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(12.dp))
                            FloatingActionButton(
                                onClick = {
                                    val rooms = mutableListOf<ArenaChatRoom>()
                                    val users = mutableListOf<ArenaUserProfile>()
                                    selectedKeys.forEach { key ->
                                        val t = allTargetsByKey[key] ?: return@forEach
                                        if (t.isRoom && t.room != null) rooms += t.room
                                        else if (t.userProfile != null) users += t.userProfile
                                    }
                                    onConfirmForward(rooms, users)
                                },
                                containerColor = Color(0xFF16A34A),
                                contentColor = Color.White,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("forward_send_fab"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send forwarded message",
                                    modifier = Modifier.size(22.dp),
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
private fun ForwardPickerRow(
    item: ForwardTargetItem,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    val smile = SmileTheme.colors
    val green = Color(0xFF16A34A)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("forward_row_${item.key}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (item.room != null && (item.room.isGlobal || item.room.isEvent)) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(smile.blueSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = item.title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        } else {
            ArenaAvatar(
                displayName = item.title,
                avatarBase64 = item.avatarBase64,
                isPro = item.userProfile?.isPro == true,
                ringStyleId = item.userProfile?.proRingStyle ?: "classic",
                animStyleId = item.userProfile?.proAnimStyle ?: "none",
                size = 48.dp,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) green else Color.Transparent)
                .border(
                    width = 2.dp,
                    color = if (selected) green else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
