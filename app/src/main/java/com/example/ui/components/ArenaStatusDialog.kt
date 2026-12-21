package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.ARENA_STATUS_SUGGESTIONS
import com.example.ui.theme.SmileTheme

private val STATUS_EMOJIS = listOf(
    "🌙", "😴", "🧘", "📖", "🤲", "☕", "💼", "✈️", "💪", "🎧", "😊", "🌿", "✨", "🏠", "📚", "🙏",
)

private val STATUS_DURATIONS = listOf(
    "4 hours" to (4L * 3_600_000L),
    "1 day" to (24L * 3_600_000L),
    "3 days" to (3L * 24L * 3_600_000L),
    "1 week" to (7L * 24L * 3_600_000L),
    "Never" to 0L,
)

/**
 * Reusable WhatsApp-style thought/speech bubble shown under or near a user's avatar
 * in Chat Arena cards, profile previews, and conversations.
 */
@Composable
fun ArenaStatusThoughtBubble(
    emoji: String,
    text: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    placeholderText: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val cleanText = text.trim()
    val hasContent = cleanText.isNotEmpty()
    if (!hasContent && placeholderText == null) return

    val clickMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    Column(
        modifier = modifier.then(clickMod),
        horizontalAlignment = Alignment.Start,
    ) {
        // Tiny thought dots connecting bubble to avatar
        if (!compact) {
            Row(
                modifier = Modifier.padding(start = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (hasContent) primary.copy(alpha = 0.45f) else smile.divider),
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (hasContent) primary.copy(alpha = 0.35f) else smile.divider),
                )
            }
            Spacer(Modifier.height(2.dp))
        }
        Surface(
            shape = RoundedCornerShape(if (compact) 12.dp else 16.dp),
            color = if (hasContent) smile.blueSoft.copy(alpha = 0.85f) else smile.mutedPill.copy(alpha = 0.72f),
            border = BorderStroke(
                width = 0.9.dp,
                color = if (hasContent) primary.copy(alpha = 0.25f) else smile.divider,
            ),
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 8.dp else 11.dp,
                    vertical = if (compact) 3.dp else 6.dp,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (hasContent) {
                    if (emoji.isNotBlank()) {
                        Text(text = emoji, fontSize = if (compact) 11.sp else 14.sp)
                    } else {
                        Text(text = "💭", fontSize = if (compact) 10.sp else 13.sp)
                    }
                    Text(
                        text = cleanText,
                        style = if (compact) {
                            MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
                        } else {
                            MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                        },
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(text = "💭", fontSize = if (compact) 10.sp else 13.sp)
                    Text(
                        text = placeholderText.orEmpty(),
                        style = if (compact) {
                            MaterialTheme.typography.labelSmall
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Full-screen WhatsApp-style About / Status Editor allowing users to pick an emoji,
 * write a short thought, choose expiry duration & visibility, pick from calm suggestions,
 * preview the live thought bubble, and save directly to Firestore.
 */
@Composable
fun ArenaStatusEditorDialog(
    displayName: String,
    avatarBase64: String?,
    isPro: Boolean,
    decorationUrl: String?,
    initialEmoji: String,
    initialText: String,
    initialVisibility: String,
    onSave: (emoji: String, text: String, expiresAtMs: Long, visibility: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var emoji by remember(initialEmoji) { mutableStateOf(initialEmoji.ifBlank { "🌙" }) }
    var statusText by remember(initialText) { mutableStateOf(initialText) }
    var durationIndex by remember { mutableStateOf(1) } // default: 1 day
    var visibility by remember(initialVisibility) {
        mutableStateOf(if (initialVisibility == "contacts") "contacts" else "everyone")
    }
    var showDurationMenu by remember { mutableStateOf(false) }
    var showVisibilityMenu by remember { mutableStateOf(false) }
    var showEmojiStrip by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    val nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                ) {
                    // Clean Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("arena_status_back"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = "About",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                        )
                        if (statusText.isNotBlank()) {
                            IconButton(
                                onClick = { statusText = "" },
                                modifier = Modifier.testTag("arena_status_clear"),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear status")
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Input Card with Emoji toggle
                        item(key = "input_card") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = statusText,
                                    onValueChange = { statusText = it.take(120) },
                                    placeholder = { Text("What's happening?") },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .clickable { showEmojiStrip = !showEmojiStrip },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(text = emoji, fontSize = 22.sp)
                                        }
                                    },
                                    supportingText = {
                                        Text("${statusText.length}/120 • Tap the emoji to change")
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = primary,
                                        unfocusedBorderColor = smile.divider,
                                    ),
                                    maxLines = 2,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("arena_status_input"),
                                )

                                AnimatedVisibility(visible = showEmojiStrip) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        STATUS_EMOJIS.forEach { e ->
                                            Surface(
                                                shape = CircleShape,
                                                color = if (emoji == e) smile.blueSoft else smile.mutedPill,
                                                border = if (emoji == e) BorderStroke(1.2.dp, primary) else null,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        emoji = e
                                                        showEmojiStrip = false
                                                    },
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(text = e, fontSize = 20.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Duration + Visibility Pill Selectors (matching WhatsApp About UI)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = smile.cardSurface,
                                            border = BorderStroke(1.dp, smile.divider),
                                            modifier = Modifier
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(50))
                                                .clickable { showDurationMenu = true },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = STATUS_DURATIONS[durationIndex].first,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                                Icon(
                                                    Icons.Rounded.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showDurationMenu,
                                            onDismissRequest = { showDurationMenu = false },
                                        ) {
                                            STATUS_DURATIONS.forEachIndexed { idx, (label, _) ->
                                                DropdownMenuItem(
                                                    text = { Text(label) },
                                                    onClick = {
                                                        durationIndex = idx
                                                        showDurationMenu = false
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    Box {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = smile.cardSurface,
                                            border = BorderStroke(1.dp, smile.divider),
                                            modifier = Modifier
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(50))
                                                .clickable { showVisibilityMenu = true },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (visibility == "contacts") Icons.Rounded.Contacts else Icons.Rounded.Public,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = if (visibility == "contacts") "My contacts" else "Everyone",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                                Icon(
                                                    Icons.Rounded.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showVisibilityMenu,
                                            onDismissRequest = { showVisibilityMenu = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Everyone in Arena") },
                                                onClick = {
                                                    visibility = "everyone"
                                                    showVisibilityMenu = false
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("My contacts") },
                                                onClick = {
                                                    visibility = "contacts"
                                                    showVisibilityMenu = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Suggestions header
                        item(key = "suggestions_header") {
                            Text(
                                text = "Suggestions",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }

                        items(ARENA_STATUS_SUGGESTIONS, key = { it.second }) { (sugEmoji, sugText) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        emoji = sugEmoji
                                        statusText = sugText
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(text = sugEmoji, fontSize = 22.sp)
                                Text(
                                    text = sugText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            HorizontalDivider(color = smile.divider.copy(alpha = 0.5f))
                        }

                        item(key = "bottom_spacer") {
                            Spacer(Modifier.height(100.dp))
                        }
                    }

                    // Bottom Preview Bar + Save Green Checkmark FAB
                    Surface(
                        color = smile.cardSurface,
                        shadowElevation = 6.dp,
                        border = BorderStroke(0.5.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AnimatedVisibility(visible = showPreview) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(smile.mutedPill.copy(alpha = 0.65f))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    ArenaAvatar(
                                        displayName = displayName,
                                        avatarBase64 = avatarBase64,
                                        isPro = isPro,
                                        decorationUrl = decorationUrl,
                                        size = 48.dp,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        )
                                        ArenaStatusThoughtBubble(
                                            emoji = emoji,
                                            text = statusText.ifBlank { "Your thought bubble shows here" },
                                            compact = false,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { showPreview = !showPreview }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Preview",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Icon(
                                        imageVector = if (showPreview) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Toggle preview",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                FloatingActionButton(
                                    onClick = {
                                        val durationMs = STATUS_DURATIONS[durationIndex].second
                                        val expMs = if (statusText.isBlank() || durationMs <= 0L) 0L else nowMs + durationMs
                                        onSave(emoji, statusText.trim(), expMs, visibility)
                                        onDismiss()
                                    },
                                    shape = CircleShape,
                                    containerColor = smile.successIcon,
                                    contentColor = Color.White,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .testTag("arena_status_save_fab"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Save status",
                                        modifier = Modifier.size(26.dp),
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
