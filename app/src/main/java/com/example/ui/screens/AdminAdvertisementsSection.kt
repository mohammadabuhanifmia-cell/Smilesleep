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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ads.AD_APP_ROUTES
import com.example.ads.AD_COLOR_PRESETS
import com.example.ads.AppAdvertisement
import com.example.ads.adContentColorFor
import com.example.ads.adRouteDisplayLabel
import com.example.ads.parseAdColor
import com.example.ads.sanitizeAdColorHex
import com.example.ui.theme.SmileTheme

@OptIn(ExperimentalLayoutApi::class)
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
        actionRoute: String,
        actionLabel: String,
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
        actionRoute: String,
        actionLabel: String,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onToggleAdActive: (AppAdvertisement, Boolean) -> Unit,
    onDeleteAd: (AppAdvertisement) -> Unit,
) {
    val smile = SmileTheme.colors
    val inkPrimary = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val inkSecondary = if (smile.isNight) Color(0xFFA3A3A3) else Color(0xFF606060)
    val surfaceSubtle = if (smile.isNight) Color(0xFF222222) else Color(0xFFF3F3F3)
    val accentBg = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val accentFg = if (smile.isNight) Color(0xFF0F0F0F) else Color.White

    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var sourceLabel by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf("#111111") }
    var actionRoute by remember { mutableStateOf("") }
    var actionLabel by remember { mutableStateOf("") }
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
        colorHex = "#111111"
        actionRoute = ""
        actionLabel = ""
        isActive = true
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_ads_scroll_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "ad_editor_card") {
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
                            color = surfaceSubtle,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = inkPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (editingId != null) "Edit Advertisement" else "New Advertisement",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = inkPrimary,
                            )
                            Text(
                                text = "Shown in the Home feed (scrolls away naturally).",
                                style = MaterialTheme.typography.bodySmall,
                                color = inkSecondary,
                            )
                        }
                    }

                    // Live Top-Ticker Preview
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "LIVE PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                fontSize = 10.sp,
                            ),
                            color = inkSecondary,
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = previewBg,
                            border = BorderStroke(0.8.dp, smile.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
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
                                    text = title.ifBlank { "Announcement title appears here..." },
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
                        placeholder = { Text("e.g., New sleep pack available") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_ad_title_input"),
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(800) },
                        label = { Text("Description *") },
                        placeholder = { Text("Full message shown when tapped...") },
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
                                .background(surfaceSubtle),
                        )
                    }

                    OutlinedTextField(
                        value = sourceLabel,
                        onValueChange = { sourceLabel = it.take(60) },
                        label = { Text("From / Label (Optional)") },
                        placeholder = { Text("Admin, System, or leave blank") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_ad_source_input"),
                    )

                    // Clean wrapping quick label chips (zero overlap!)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("" to "None", "Admin" to "Admin", "System" to "System", "Smilesleep Team" to "Team").forEach { (value, label) ->
                            val selected = sourceLabel == value
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) accentBg else surfaceSubtle,
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { sourceLabel = value },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) accentFg else inkSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = smile.divider.copy(alpha = 0.7f))

                    // Link to an In-App Page or External URL
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Link Destination (Optional)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = inkPrimary,
                        )
                        Text(
                            text = "Opens an in-app screen or external https:// link when users tap the button inside the ad sheet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = inkSecondary,
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AD_APP_ROUTES.forEach { (routeValue, routeTitle) ->
                                val selected = actionRoute == routeValue
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) accentBg else surfaceSubtle,
                                    border = if (selected) null else BorderStroke(0.6.dp, smile.divider),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { actionRoute = routeValue }
                                        .testTag("admin_ad_route_${routeValue.ifBlank { "none" }}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = routeTitle,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) accentFg else inkSecondary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = actionRoute,
                            onValueChange = { actionRoute = it.take(300) },
                            label = { Text("Custom Route or https:// URL") },
                            placeholder = { Text("e.g., https://example.com or explore") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_ad_action_route_input"),
                        )
                        if (actionRoute.isNotBlank()) {
                            OutlinedTextField(
                                value = actionLabel,
                                onValueChange = { actionLabel = it.take(40) },
                                label = { Text("Button Label (Optional)") },
                                placeholder = { Text("e.g., Open ${adRouteDisplayLabel(actionRoute)}") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_ad_action_label_input"),
                            )
                        }
                    }

                    HorizontalDivider(color = smile.divider.copy(alpha = 0.7f))

                    // Banner Color Picker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Banner Color",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = inkPrimary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AD_COLOR_PRESETS.forEach { preset ->
                                val swatch = parseAdColor(preset.hex)
                                val selected = sanitizeAdColorHex(colorHex) == preset.hex.uppercase()
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) inkPrimary else smile.divider,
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
                            placeholder = { Text("#111111") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_ad_hex_input"),
                        )
                    }

                    HorizontalDivider(color = smile.divider.copy(alpha = 0.7f))

                    // Dedicated spacious Active Switch row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(surfaceSubtle)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Active immediately",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = inkPrimary,
                            )
                            Text(
                                text = if (isActive) "Live at the top for all users" else "Saved as hidden draft",
                                style = MaterialTheme.typography.bodySmall,
                                color = inkSecondary,
                            )
                        }
                        Switch(
                            checked = isActive,
                            onCheckedChange = { isActive = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = accentFg,
                                checkedTrackColor = accentBg,
                            ),
                            modifier = Modifier.testTag("admin_ad_active_switch"),
                        )
                    }

                    statusMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isError) Color(0xFFFEF2F2) else surfaceSubtle,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isError) Color(0xFFDC2626) else inkPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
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
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, smile.divider),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Cancel", color = inkPrimary, maxLines = 1, softWrap = false)
                            }
                        }
                        Button(
                            enabled = !isBusy && title.isNotBlank() && description.isNotBlank(),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentBg,
                                contentColor = accentFg,
                            ),
                            onClick = {
                                isBusy = true
                                statusMessage = null
                                val cleanHex = sanitizeAdColorHex(colorHex)
                                val targetId = editingId
                                if (targetId == null) {
                                    onPublishAd(
                                        title.trim(),
                                        description.trim(),
                                        imageUrl.trim(),
                                        sourceLabel.trim(),
                                        cleanHex,
                                        isActive,
                                        actionRoute.trim(),
                                        actionLabel.trim(),
                                    ) { ok, msg ->
                                        isBusy = false
                                        isError = !ok
                                        statusMessage = msg
                                        if (ok) resetForm()
                                    }
                                } else {
                                    onUpdateAd(
                                        targetId,
                                        title.trim(),
                                        description.trim(),
                                        imageUrl.trim(),
                                        sourceLabel.trim(),
                                        cleanHex,
                                        isActive,
                                        actionRoute.trim(),
                                        actionLabel.trim(),
                                    ) { ok, msg ->
                                        isBusy = false
                                        isError = !ok
                                        statusMessage = msg
                                        if (ok) resetForm()
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("admin_ad_publish_button"),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = accentFg,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Publishing...", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            } else {
                                Icon(
                                    imageVector = if (editingId != null) Icons.Rounded.Check else Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (editingId != null) "Save Changes" else "Publish Ad",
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

        item(key = "published_header") {
            Text(
                text = "Published (${advertisements.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = inkPrimary,
                modifier = Modifier.padding(top = 6.dp, start = 2.dp),
            )
        }

        if (advertisements.isEmpty()) {
            item(key = "empty_ads") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No advertisements yet. Publish one above to show it at the top of the app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = inkSecondary,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(advertisements, key = { it.id }) { ad ->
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
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .border(0.6.dp, smile.divider, RoundedCornerShape(10.dp)),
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
                                    color = inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append(if (ad.active) "Live" else "Paused")
                                        if (ad.sourceLabel.isNotBlank()) {
                                            append(" • ${ad.sourceLabel}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ad.active) inkPrimary else inkSecondary,
                                )
                            }
                            Switch(
                                checked = ad.active,
                                onCheckedChange = { onToggleAdActive(ad, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = accentFg,
                                    checkedTrackColor = accentBg,
                                ),
                            )
                        }

                        Text(
                            text = ad.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = inkSecondary,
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
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        }

                        if (ad.actionRoute.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = surfaceSubtle,
                                border = BorderStroke(0.6.dp, smile.divider),
                            ) {
                                Text(
                                    text = "Links to: ${adRouteDisplayLabel(ad.actionRoute)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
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
                                    actionRoute = ad.actionRoute
                                    actionLabel = ad.actionLabel
                                    isActive = ad.active
                                    statusMessage = null
                                },
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit", color = inkPrimary, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { deleteConfirm = ad },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete advertisement",
                                    tint = Color(0xFFDC2626),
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
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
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
