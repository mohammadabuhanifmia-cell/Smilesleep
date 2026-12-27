package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ads.AD_COLOR_PRESETS
import com.example.ads.AppAdvertisement
import com.example.ads.adContentColorFor
import com.example.ads.parseAdColor
import com.example.ads.sanitizeAdColorHex
import com.example.ui.theme.SmileTheme

@Composable
fun AdminAdvertisementsSection(
    advertisements: List<AppAdvertisement>,
    onPublishAd: (
        title: String,
        description: String,
        imageUrl: String,
        sourceLabel: String,
        colorHex: String,
        active: Boolean,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onUpdateAd: (
        adId: String,
        title: String,
        description: String,
        imageUrl: String,
        sourceLabel: String,
        colorHex: String,
        active: Boolean,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onToggleAdActive: (AppAdvertisement, Boolean) -> Unit,
    onDeleteAd: (AppAdvertisement) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var sourceLabel by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf("#1D4ED8") }
    var isActive by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf<AppAdvertisement?>(null) }

    val previewBg = remember(colorHex) { parseAdColor(colorHex) }
    val previewFg = remember(previewBg) { adContentColorFor(previewBg) }

    fun resetForm() {
        editingId = null
        title = ""
        description = ""
        imageUrl = ""
        sourceLabel = ""
        colorHex = "#1D4ED8"
        isActive = true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = smile.cardSurface,
            border = BorderStroke(1.dp, smile.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = smile.blueSoft,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editingId != null) "Edit Advertisement" else "New Advertisement",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Shown as a slim news-ticker bar at the top of the app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Live Top-Ticker Preview
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Live Ticker Preview",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = previewBg,
                        border = BorderStroke(0.5.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = previewFg.copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = "AD",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.sp,
                                    ),
                                    color = previewFg,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = title.ifBlank { "Your scrolling announcement title appears here..." },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = previewFg,
                                maxLines = 1,
                                modifier = Modifier
                                    .weight(1f)
                                    .basicMarquee(iterations = Int.MAX_VALUE),
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = previewFg.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(160) },
                    label = { Text("Title *") },
                    placeholder = { Text("e.g., New sleep sounds pack available now!") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ad_title_input"),
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(800) },
                    label = { Text("Description *") },
                    placeholder = { Text("Full message shown when a user taps the ad bar...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ad_description_input"),
                )

                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it.trim() },
                    label = { Text("Image URL (Optional)") },
                    placeholder = { Text("https://example.com/banner.jpg") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ad_image_url_input"),
                )

                if (imageUrl.startsWith("https://")) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "Ad image preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(smile.mutedPill),
                    )
                }

                OutlinedTextField(
                    value = sourceLabel,
                    onValueChange = { sourceLabel = it.take(60) },
                    label = { Text("From / Label (Optional)") },
                    placeholder = { Text("Admin, System, or leave blank") },
                    supportingText = { Text("Leave blank to hide the sender label on the ad sheet.") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ad_source_input"),
                )

                // Quick label chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("" to "None", "Admin" to "Admin", "System" to "System", "Smilesleep Team" to "Team").forEach { (value, label) ->
                        val selected = sourceLabel == value
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) primary else smile.mutedPill,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { sourceLabel = value },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                // Color Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Banner Color",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AD_COLOR_PRESETS.forEach { preset ->
                            val swatch = parseAdColor(preset.hex)
                            val selected = sanitizeAdColorHex(colorHex) == preset.hex.uppercase()
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) primary else smile.divider,
                                        shape = CircleShape,
                                    )
                                    .clickable { colorHex = preset.hex }
                                    .testTag("admin_ad_color_${preset.name.lowercase().replace(' ', '_')}"),
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = preset.name,
                                        tint = adContentColorFor(swatch),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = colorHex,
                        onValueChange = { colorHex = it.take(7).uppercase() },
                        label = { Text("Custom Hex Color") },
                        placeholder = { Text("#1D4ED8") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_ad_hex_input"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Active",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isActive) "Visible at top of the app" else "Hidden draft",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        modifier = Modifier.testTag("admin_ad_active_switch"),
                    )
                }

                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isError) MaterialTheme.colorScheme.error else smile.successIcon,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (editingId != null) {
                        OutlinedButton(
                            onClick = {
                                resetForm()
                                statusMessage = null
                            },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Cancel")
                        }
                    }
                    Button(
                        enabled = !isBusy && title.isNotBlank() && description.isNotBlank(),
                        onClick = {
                            isBusy = true
                            statusMessage = null
                            val cleanHex = sanitizeAdColorHex(colorHex)
                            val targetId = editingId
                            if (targetId == null) {
                                onPublishAd(title, description, imageUrl, sourceLabel, cleanHex, isActive) { ok, msg ->
                                    isBusy = false
                                    isError = !ok
                                    statusMessage = msg
                                    if (ok) resetForm()
                                }
                            } else {
                                onUpdateAd(targetId, title, description, imageUrl, sourceLabel, cleanHex, isActive) { ok, msg ->
                                    isBusy = false
                                    isError = !ok
                                    statusMessage = msg
                                    if (ok) resetForm()
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_ad_publish_button"),
                    ) {
                        Icon(
                            imageVector = if (editingId != null) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                isBusy -> "Saving..."
                                editingId != null -> "Save Changes"
                                else -> "Publish Ad"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Existing Ads List
        Text(
            text = "Published Advertisements (${advertisements.size})",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 4.dp),
        )

        if (advertisements.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "No advertisements yet. Create one above to display it at the top of the app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            advertisements.forEach { ad ->
                val bg = remember(ad.colorHex) { parseAdColor(ad.colorHex) }
                val fg = remember(bg) { adContentColorFor(bg) }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ad_card_${ad.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .border(0.5.dp, smile.divider, RoundedCornerShape(10.dp)),
                            ) {
                                Text(
                                    text = "AD",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                    ),
                                    color = fg,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ad.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append(if (ad.active) "Active" else "Paused")
                                        if (ad.sourceLabel.isNotBlank()) {
                                            append(" • From: ${ad.sourceLabel}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ad.active) smile.successIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = ad.active,
                                onCheckedChange = { onToggleAdActive(ad, it) },
                            )
                        }

                        Text(
                            text = ad.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (ad.imageUrl.startsWith("https://")) {
                            AsyncImage(
                                model = ad.imageUrl,
                                contentDescription = ad.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = {
                                    editingId = ad.id
                                    title = ad.title
                                    description = ad.description
                                    imageUrl = ad.imageUrl
                                    sourceLabel = ad.sourceLabel
                                    colorHex = ad.colorHex
                                    isActive = ad.active
                                    statusMessage = null
                                },
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                            IconButton(
                                onClick = { deleteConfirm = ad },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete advertisement",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    deleteConfirm?.let { ad ->
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text("Delete Advertisement?") },
            text = { Text("Remove \"${ad.title}\" permanently for all users?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteAd(ad)
                        if (editingId == ad.id) resetForm()
                        deleteConfirm = null
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirm = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}
