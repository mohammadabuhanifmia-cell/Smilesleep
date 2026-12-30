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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
 * in Chat Arena cards, profile previews, and conversations. Strict monochrome luxury style.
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
    val mono = rememberMonoPalette()
    val cleanText = text.trim()
    val hasContent = cleanText.isNotEmpty()
    if (!hasContent && placeholderText == null) return

    val clickMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    Column(
        modifier = modifier.then(clickMod),
        horizontalAlignment = Alignment.Start,
    ) {
        if (!compact) {
            Column(
                modifier = Modifier.padding(start = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Surface(
                    shape = CircleShape,
                    color = mono.card,
                    border = BorderStroke(0.9.dp, mono.divider),
                    modifier = Modifier.size(5.dp),
                ) {}
                Surface(
                    shape = CircleShape,
                    color = mono.card,
                    border = BorderStroke(0.9.dp, mono.divider),
                    modifier = Modifier
                        .padding(start = 3.dp)
                        .size(8.dp),
                ) {}
            }
            Spacer(Modifier.height(2.dp))
        }
        Surface(
            shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
            color = if (hasContent) mono.card else mono.pill,
            shadowElevation = if (hasContent && !compact) 3.dp else 0.dp,
            border = BorderStroke(
                width = 1.dp,
                color = mono.divider,
            ),
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 10.dp else 13.dp,
                    vertical = if (compact) 5.dp else 7.dp,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (hasContent) {
                    Text(
                        text = emoji.ifBlank { "💭" },
                        fontSize = if (compact) 12.sp else 14.sp,
                    )
                    Text(
                        text = cleanText,
                        style = if (compact) {
                            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        } else {
                            MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                        },
                        color = mono.ink,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(text = "💭", fontSize = if (compact) 11.sp else 13.sp)
                    Text(
                        text = placeholderText.orEmpty(),
                        style = if (compact) {
                            MaterialTheme.typography.labelMedium
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = mono.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Full-screen WhatsApp-style About / Status Editor with pinned live preview at the top
 * (stays visible when the keyboard opens) and monochrome controls with zero blue.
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
    val mono = rememberMonoPalette()
    val smile = SmileTheme.colors
    val fieldColors = monoTextFieldColors(mono)

    var emoji by remember(initialEmoji) { mutableStateOf(initialEmoji.ifBlank { "🌙" }) }
    var statusText by remember(initialText) { mutableStateOf(initialText) }
    var durationIndex by remember { mutableIntStateOf(1) } // default: 1 day
    var visibility by remember(initialVisibility) {
        mutableStateOf(if (initialVisibility == "contacts") "contacts" else "everyone")
    }
    var showDurationMenu by remember { mutableStateOf(false) }
    var showVisibilityMenu by remember { mutableStateOf(false) }
    var showEmojiStrip by remember { mutableStateOf(false) }
    val nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        ProvideMonoTextSelection(mono = mono) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = mono.bg,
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
                        // Top Header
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
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = mono.ink)
                            }
                            Text(
                                text = "About",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                                modifier = Modifier.weight(1f),
                            )
                            if (statusText.isNotBlank()) {
                                IconButton(
                                    onClick = { statusText = "" },
                                    modifier = Modifier.testTag("arena_status_clear"),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear status", tint = mono.ink)
                                }
                            }
                        }

                        // Pinned Live Preview Card (always visible even with keyboard open)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = mono.card,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .testTag("arena_status_live_preview"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                ArenaAvatar(
                                    displayName = displayName,
                                    avatarBase64 = avatarBase64,
                                    isPro = isPro,
                                    decorationUrl = decorationUrl,
                                    size = 50.dp,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = mono.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    ArenaStatusThoughtBubble(
                                        emoji = emoji,
                                        text = statusText,
                                        placeholderText = "Your live thought bubble appears here",
                                        compact = false,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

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
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .clickable { showEmojiStrip = !showEmojiStrip },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(text = emoji, fontSize = 22.sp)
                                            }
                                        },
                                        supportingText = {
                                            Text(
                                                text = "${statusText.length}/120 • Tap the emoji to change",
                                                color = mono.muted,
                                            )
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = fieldColors,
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
                                                val selected = emoji == e
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (selected) mono.accentBg else mono.pill,
                                                    border = BorderStroke(
                                                        width = if (selected) 1.5.dp else 1.dp,
                                                        color = if (selected) mono.ink else mono.divider,
                                                    ),
                                                    modifier = Modifier
                                                        .size(48.dp)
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

                                    // Duration + Visibility Pill Selectors
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = mono.card,
                                                border = BorderStroke(1.dp, mono.divider),
                                                modifier = Modifier
                                                    .height(48.dp)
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
                                                        tint = mono.muted,
                                                    )
                                                    Text(
                                                        text = STATUS_DURATIONS[durationIndex].first,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = mono.ink,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                    Icon(
                                                        Icons.Rounded.KeyboardArrowDown,
                                                        contentDescription = null,
                                                        tint = mono.ink,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = showDurationMenu,
                                                onDismissRequest = { showDurationMenu = false },
                                                containerColor = mono.card,
                                            ) {
                                                STATUS_DURATIONS.forEachIndexed { idx, (label, _) ->
                                                    DropdownMenuItem(
                                                        text = { Text(label, color = mono.ink) },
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
                                                color = mono.card,
                                                border = BorderStroke(1.dp, mono.divider),
                                                modifier = Modifier
                                                    .height(48.dp)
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
                                                        tint = mono.muted,
                                                    )
                                                    Text(
                                                        text = if (visibility == "contacts") "My contacts" else "Everyone",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = mono.ink,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                    Icon(
                                                        Icons.Rounded.KeyboardArrowDown,
                                                        contentDescription = null,
                                                        tint = mono.ink,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = showVisibilityMenu,
                                                onDismissRequest = { showVisibilityMenu = false },
                                                containerColor = mono.card,
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Everyone in Arena", color = mono.ink) },
                                                    onClick = {
                                                        visibility = "everyone"
                                                        showVisibilityMenu = false
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("My contacts", color = mono.ink) },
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
                                    color = mono.muted,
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
                                        color = mono.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                HorizontalDivider(color = mono.divider.copy(alpha = 0.5f))
                            }

                            item(key = "bottom_spacer") {
                                Spacer(Modifier.height(88.dp))
                            }
                        }
                    }

                    // Bottom-right Save Checkmark FAB (stays reachable above IME keyboard)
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
                            .align(Alignment.BottomEnd)
                            .padding(end = 20.dp, bottom = 16.dp)
                            .size(56.dp)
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
