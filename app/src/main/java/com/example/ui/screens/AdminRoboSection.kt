package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SmartToy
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.arena.RoboModerator
import com.example.data.ROBO_INTERNAL_ROUTE_OPTIONS
import com.example.data.RoboActionButton
import com.example.data.RoboBroadcast
import com.example.data.roboRouteDisplayLabel
import com.example.ui.components.monoTextFieldColors
import com.example.ui.components.rememberMonoPalette
import com.example.util.CountryCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ROBO_TAG_PRESETS = listOf("", "NOTICE", "EVENT", "TIP", "ALERT")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminRoboSection(
    broadcasts: List<RoboBroadcast>,
    onPublish: (
        message: String,
        imageUrl: String,
        tag: String,
        buttons: List<RoboActionButton>,
        audienceType: String,
        targetCountryCode: String,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onDelete: (RoboBroadcast) -> Unit,
) {
    val mono = rememberMonoPalette()
    val fieldColors = monoTextFieldColors(mono)

    var message by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var audienceType by remember { mutableStateOf(RoboBroadcast.AUDIENCE_ALL) }
    var selectedCountryCode by remember { mutableStateOf("BD") }
    var countrySearch by remember { mutableStateOf("") }

    var draftBtnLabel by remember { mutableStateOf("") }
    var draftBtnIsExternal by remember { mutableStateOf(false) }
    var draftBtnTarget by remember { mutableStateOf(ROBO_INTERNAL_ROUTE_OPTIONS.first().first) }
    val draftButtons = remember { mutableStateListOf<RoboActionButton>() }

    var isSending by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<RoboBroadcast?>(null) }

    val context = LocalContext.current
    val allCountries = remember(context) { CountryCatalog.all(context) }
    val countryMatches = remember(countrySearch, allCountries) {
        val q = countrySearch.trim().lowercase()
        if (q.isEmpty()) allCountries.take(16)
        else allCountries.filter { it.name.lowercase().contains(q) || it.code.lowercase().contains(q) }.take(16)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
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
                                imageVector = Icons.Rounded.SmartToy,
                                contentDescription = null,
                                tint = mono.ink,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Robo Broadcast Composer",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            Text(
                                text = "Publishes to users' official Robo chat channel via Firestore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        }
                    }

                    // Tag chips
                    Text(
                        text = "Tag (optional)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = mono.ink,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ROBO_TAG_PRESETS.forEach { preset ->
                            val selected = tag == preset
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) mono.accentBg else mono.pill,
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { tag = preset },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                ) {
                                    Text(
                                        text = if (preset.isEmpty()) "None" else preset,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) mono.accentFg else mono.ink,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it.take(1500); statusText = null },
                        label = { Text("Message *") },
                        placeholder = { Text("Write an official announcement for Robo…") },
                        minLines = 3,
                        maxLines = 6,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_robo_message_input"),
                    )

                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it.trim().take(400); statusText = null },
                        label = { Text("Banner Image URL (optional https://)") },
                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_robo_image_input"),
                    )

                    HorizontalDivider(color = mono.divider)

                    // Audience selector
                    Text(
                        text = "Audience",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = mono.ink,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            RoboBroadcast.AUDIENCE_ALL to "Everyone",
                            RoboBroadcast.AUDIENCE_COUNTRY to "Country Lounge",
                        ).forEach { (value, label) ->
                            val selected = audienceType == value
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) mono.accentBg else mono.pill,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { audienceType = value },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (value == RoboBroadcast.AUDIENCE_ALL) Icons.Rounded.Public else Icons.Rounded.Campaign,
                                        contentDescription = null,
                                        tint = if (selected) mono.accentFg else mono.ink,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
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

                    if (audienceType == RoboBroadcast.AUDIENCE_COUNTRY) {
                        OutlinedTextField(
                            value = countrySearch,
                            onValueChange = { countrySearch = it.take(40) },
                            label = { Text("Search country") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(countryMatches, key = { it.code }) { c ->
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

                    HorizontalDivider(color = mono.divider)

                    // Action buttons builder (max 4)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Action Buttons (${draftButtons.size}/${RoboBroadcast.MAX_BUTTONS})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = mono.ink,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    draftButtons.forEachIndexed { idx, btn ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = mono.pill,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (btn.isExternal) Icons.Rounded.Link else Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = mono.ink,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = btn.label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = mono.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (btn.isExternal) btn.target else "In-app: ${roboRouteDisplayLabel(btn.target)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mono.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { draftButtons.removeAt(idx) },
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove button", tint = mono.muted)
                                }
                            }
                        }
                    }

                    if (draftButtons.size < RoboBroadcast.MAX_BUTTONS) {
                        OutlinedTextField(
                            value = draftBtnLabel,
                            onValueChange = { draftBtnLabel = it.take(36) },
                            label = { Text("Button label") },
                            placeholder = { Text("e.g. Open Explore") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(false to "In-App Page", true to "External Link").forEach { (ext, label) ->
                                val selected = draftBtnIsExternal == ext
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) mono.accentBg else mono.pill,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            draftBtnIsExternal = ext
                                            draftBtnTarget = if (ext) "" else ROBO_INTERNAL_ROUTE_OPTIONS.first().first
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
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
                        if (draftBtnIsExternal) {
                            OutlinedTextField(
                                value = draftBtnTarget,
                                onValueChange = { draftBtnTarget = it.trim().take(300) },
                                label = { Text("https:// URL") },
                                placeholder = { Text("https://example.com") },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ROBO_INTERNAL_ROUTE_OPTIONS) { (routeKey, label) ->
                                    val picked = draftBtnTarget == routeKey
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (picked) mono.accentBg else mono.pill,
                                        modifier = Modifier
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { draftBtnTarget = routeKey },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (picked) mono.accentFg else mono.ink,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val cleanLabel = draftBtnLabel.trim()
                                val cleanTarget = draftBtnTarget.trim()
                                if (cleanLabel.isEmpty()) {
                                    statusText = "Enter a button label first."
                                    isError = true
                                } else if (draftBtnIsExternal && !cleanTarget.startsWith("https://")) {
                                    statusText = "External button URL must start with https://"
                                    isError = true
                                } else if (cleanTarget.isEmpty()) {
                                    statusText = "Pick an app page or enter a URL."
                                    isError = true
                                } else {
                                    draftButtons.add(
                                        RoboActionButton(
                                            label = cleanLabel,
                                            target = cleanTarget,
                                            isExternal = draftBtnIsExternal,
                                        ),
                                    )
                                    draftBtnLabel = ""
                                    if (draftBtnIsExternal) draftBtnTarget = ""
                                    statusText = null
                                }
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, mono.ink.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = mono.ink, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Action Button", fontWeight = FontWeight.Bold, color = mono.ink)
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
                                message.trim().isEmpty() -> {
                                    statusText = "Enter a broadcast message."
                                    isError = true
                                }
                                imageUrl.isNotBlank() && !imageUrl.startsWith("https://") -> {
                                    statusText = "Image URL must start with https://"
                                    isError = true
                                }
                                else -> {
                                    isSending = true
                                    statusText = null
                                    onPublish(
                                        message.trim(),
                                        imageUrl.trim(),
                                        tag.trim(),
                                        draftButtons.toList(),
                                        audienceType,
                                        if (audienceType == RoboBroadcast.AUDIENCE_COUNTRY) selectedCountryCode else "",
                                    ) { ok, msg ->
                                        isSending = false
                                        isError = !ok
                                        statusText = msg
                                        if (ok) {
                                            message = ""
                                            imageUrl = ""
                                            tag = ""
                                            draftButtons.clear()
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
                            .testTag("admin_robo_send_button"),
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(color = mono.accentFg, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Sending…", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Send Robo Broadcast", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Live Preview Bubble
        if (message.isNotBlank() || imageUrl.startsWith("https://") || draftButtons.isNotEmpty()) {
            item {
                Text(
                    text = "Live Robo Preview",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = mono.muted,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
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
                            Text(
                                text = RoboModerator.ROBO_NAME,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = mono.accentBg,
                            ) {
                                Text(
                                    text = RoboModerator.ROBO_BADGE,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
                                    color = mono.accentFg,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            if (tag.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = mono.pill,
                                ) {
                                    Text(
                                        text = tag.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                        color = mono.ink,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        if (imageUrl.startsWith("https://")) {
                            AsyncImage(
                                model = imageUrl,
                                contentDescription = "Broadcast preview banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 180.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        }
                        Text(
                            text = message.ifBlank { "Your message preview appears here." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.ink,
                        )
                        if (draftButtons.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                draftButtons.forEach { btn ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = mono.pill,
                                        border = BorderStroke(0.8.dp, mono.divider),
                                        modifier = Modifier.fillMaxWidth().height(42.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = if (btn.isExternal) Icons.Rounded.Link else Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = null,
                                                tint = mono.ink,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = btn.label,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = mono.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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

        // Broadcast History
        item {
            Text(
                text = "Sent Broadcasts (${broadcasts.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = mono.muted,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
        if (broadcasts.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No Robo broadcasts sent yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mono.muted,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(broadcasts, key = { it.id }) { bc ->
                val dateLabel = remember(bc.createdAtMs) {
                    if (bc.createdAtMs > 0L) {
                        SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(bc.createdAtMs))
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
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildString {
                                        if (bc.tag.isNotBlank()) append("[${bc.tag.uppercase()}] ")
                                        append(if (bc.audienceType == RoboBroadcast.AUDIENCE_COUNTRY) "Country: ${bc.targetCountryCode}" else "Everyone")
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = "$dateLabel • ${bc.buttons.size} button${if (bc.buttons.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.muted,
                                )
                            }
                            IconButton(onClick = { pendingDelete = bc }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete broadcast",
                                    tint = Color(0xFFDC2626),
                                )
                            }
                        }
                        Text(
                            text = bc.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.ink,
                            maxLines = 4,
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
            title = { Text("Delete Robo Broadcast?") },
            text = { Text("This removes the broadcast from Firestore so future syncs won't deliver it.") },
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
