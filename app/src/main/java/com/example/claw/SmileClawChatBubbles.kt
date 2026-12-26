package com.example.claw

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SmileClawMessageEntity
import com.example.ui.theme.SmileTheme

@Composable
fun SmileClawUserMessageBubble(
    message: SmileClawMessageEntity,
    onCopy: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val smile = SmileTheme.colors
    val bubbleBg = if (smile.isNight) smile.mutedPill else Color(0xFFF2F2F2)
    val dir = remember(message.content) { detectTextDirection(message.content) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides dir) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = bubbleBg,
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .testTag("smile_claw_user_msg_${message.id}"),
            ) {
                SelectionContainer {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 22.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmileClawAssistantMessageBlock(
    messageId: Long,
    reasoning: String?,
    content: String,
    toolBadges: List<ToolConfirmationBadge>,
    metricsText: String?,
    isStreaming: Boolean,
    isThinkingLiveOpen: Boolean,
    isSpeakingThisMessage: Boolean,
    waitStatusLabel: String? = null,
    startedAtMs: Long = 0L,
    providerLabel: String? = null,
    onToggleSpeak: () -> Unit,
    onCopy: (String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val smile = SmileTheme.colors
    val dir = remember(content, reasoning) {
        detectTextDirection(content.ifBlank { reasoning.orEmpty() })
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("smile_claw_assistant_msg_$messageId"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!reasoning.isNullOrBlank() || isThinkingLiveOpen) {
            CollapsibleReasoningCard(
                reasoning = reasoning.orEmpty(),
                isStreaming = isStreaming && isThinkingLiveOpen,
                initiallyExpanded = isStreaming,
            )
        }

        if (content.isNotBlank()) {
            CompositionLocalProvider(LocalLayoutDirection provides dir) {
                SelectionContainer {
                    SmileClawMarkdownContent(
                        text = content,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else if (isStreaming && !isThinkingLiveOpen) {
            AnimatedWaitingIndicator(
                statusLabel = waitStatusLabel,
                startedAtMs = startedAtMs,
                providerLabel = providerLabel,
            )
        }

        if (toolBadges.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                toolBadges.forEach { badge ->
                    val icon = when (badge.type) {
                        "schedule_task" -> Icons.Outlined.EventAvailable
                        "add_note" -> Icons.Outlined.NoteAlt
                        else -> Icons.Outlined.BookmarkAdded
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = smile.successSoft,
                        border = BorderStroke(1.dp, smile.successIcon.copy(alpha = 0.28f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = smile.successIcon,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = badge.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        if (!isStreaming && content.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(
                    onClick = onToggleSpeak,
                    modifier = Modifier.testTag("smile_claw_tts_btn_$messageId"),
                ) {
                    Icon(
                        imageVector = if (isSpeakingThisMessage) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isSpeakingThisMessage) "Stop reading aloud" else "Read reply aloud",
                        tint = if (isSpeakingThisMessage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = { onCopy(content) },
                    modifier = Modifier.testTag("smile_claw_copy_btn_$messageId"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy response",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                if (!metricsText.isNullOrBlank()) {
                    Text(
                        text = metricsText,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("smile_claw_more_btn_$messageId"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Message options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Copy answer") },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onCopy(content)
                            },
                        )
                        if (!reasoning.isNullOrBlank()) {
                            DropdownMenuItem(
                                text = { Text("Copy reasoning") },
                                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onCopy(reasoning)
                                },
                            )
                        }
                        if (onDelete != null) {
                            DropdownMenuItem(
                                text = { Text("Delete message") },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CollapsibleReasoningCard(
    reasoning: String,
    isStreaming: Boolean,
    initiallyExpanded: Boolean,
) {
    val smile = SmileTheme.colors
    val accentBlue = if (smile.isNight) Color(0xFF6BB4FF) else Color(0xFF1D62AD)
    val cardBg = if (smile.isNight) Color(0xFF142133) else Color(0xFFF6FAFF)
    val borderColor = if (smile.isNight) Color(0xFF39699E) else Color(0xFF8BB3DB)
    var expanded by rememberSaveable(initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    val dir = remember(reasoning) { detectTextDirection(reasoning) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smile_claw_reasoning_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded }
                    .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isStreaming) "Reasoning..." else "Reasoning",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                    ),
                    color = accentBlue,
                )

                Surface(
                    shape = CircleShape,
                    color = if (smile.isNight) Color(0xFF1E334D) else Color(0xFFE6F0FA),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.ChevronLeft,
                            contentDescription = if (expanded) "Collapse reasoning" else "Expand reasoning",
                            tint = accentBlue,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    SelectionContainer {
                        Text(
                            text = reasoning.ifBlank { "Thinking..." },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                            ),
                            color = accentBlue,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedWaitingIndicator(
    statusLabel: String?,
    startedAtMs: Long,
    providerLabel: String?,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var elapsedSec by remember(startedAtMs) { mutableLongStateOf(0L) }

    LaunchedEffect(startedAtMs) {
        if (startedAtMs <= 0L) return@LaunchedEffect
        while (true) {
            elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceAtLeast(0L)
            delay(500L)
        }
    }

    val transition = rememberInfiniteTransition(label = "claw_wait_dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "claw_dot_phase",
    )

    val stageMessage = when {
        statusLabel == "Answering directly..." -> "Answering directly…"
        statusLabel?.contains("Loading", ignoreCase = true) == true -> statusLabel
        elapsedSec >= 12L && providerLabel == "Offline CPU" ->
            "Still processing on CPU — first word takes a moment…"
        elapsedSec >= 5L && providerLabel == "Offline CPU" ->
            "Reading your prompt on device…"
        !statusLabel.isNullOrBlank() -> statusLabel
        else -> "Preparing reply…"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = smile.blueSoft.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.18f)),
        modifier = Modifier
            .padding(vertical = 4.dp)
            .testTag("smile_claw_waiting_indicator"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(3) { idx ->
                    val dist = kotlin.math.abs(phase - (idx + 0.5f))
                    val alpha = (1f - (dist / 1.4f)).coerceIn(0.28f, 1f)
                    val dotSize = 6.dp + (2.5.dp * (alpha - 0.28f))
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(primary.copy(alpha = alpha)),
                    )
                }
            }
            Text(
                text = stageMessage,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (startedAtMs > 0L) {
                Text(
                    text = "${elapsedSec}s",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = primary,
                )
            }
        }
    }
}

/**
 * Renders clean Markdown (headings, bold, italic, bullets, and LTR-isolated code fences)
 * safe for mixed Arabic + English RTL/LTR paragraphs.
 */
@Composable
fun SmileClawMarkdownContent(
    text: String,
    modifier: Modifier = Modifier,
) {
    val segments = remember(text) { splitCodeFences(text) }
    val smile = SmileTheme.colors

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        segments.forEach { seg ->
            if (seg.isCode) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (smile.isNight) Color(0xFF101722) else Color(0xFFF3F5F8),
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = seg.text,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp),
                        )
                    }
                }
            } else {
                val lines = seg.text.lines()
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    lines.forEach { line ->
                        val trimmed = line.trimEnd()
                        when {
                            trimmed.isBlank() -> Spacer(modifier = Modifier.height(2.dp))
                            trimmed.startsWith("### ") || trimmed.startsWith("## ") || trimmed.startsWith("# ") -> {
                                val heading = trimmed.trimStart('#').trim()
                                Text(
                                    text = parseInlineMarkdown(heading),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            trimmed.trimStart().startsWith("- ") || trimmed.trimStart().startsWith("* ") || trimmed.trimStart().startsWith("• ") -> {
                                val bulletBody = trimmed.trimStart().drop(2).trimStart()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = parseInlineMarkdown(bulletBody),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 15.5.sp,
                                            lineHeight = 23.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            else -> {
                                val isNumberedHeading = Regex("""^\d+\.\s+.+""").matches(trimmed)
                                Text(
                                    text = parseInlineMarkdown(trimmed),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = if (isNumberedHeading) 17.5.sp else 15.5.sp,
                                        fontWeight = if (isNumberedHeading) FontWeight.Bold else FontWeight.Normal,
                                        lineHeight = 23.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class MarkdownSegment(val text: String, val isCode: Boolean)

private fun splitCodeFences(raw: String): List<MarkdownSegment> {
    val result = mutableListOf<MarkdownSegment>()
    val regex = Regex("""```[a-zA-Z0-9_-]*\n?([\s\S]*?)```""")
    var lastIndex = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > lastIndex) {
            result += MarkdownSegment(raw.substring(lastIndex, match.range.first), isCode = false)
        }
        result += MarkdownSegment(match.groupValues[1].trimEnd(), isCode = true)
        lastIndex = match.range.last + 1
    }
    if (lastIndex < raw.length) {
        result += MarkdownSegment(raw.substring(lastIndex), isCode = false)
    }
    return result
}

private fun parseInlineMarkdown(line: String): AnnotatedString = buildAnnotatedString {
    val tokenRegex = Regex("""(\*\*[^*]+\*\*|\*[^*]+\*|`[^`]+`)""")
    var index = 0
    for (match in tokenRegex.findAll(line)) {
        if (match.range.first > index) {
            append(line.substring(index, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(token.substring(2, token.length - 2))
                }
            }

            token.startsWith("*") && token.endsWith("*") && token.length > 2 -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(token.substring(1, token.length - 1))
                }
            }

            token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                    ),
                ) {
                    append(token.substring(1, token.length - 1))
                }
            }

            else -> append(token)
        }
        index = match.range.last + 1
    }
    if (index < line.length) {
        append(line.substring(index))
    }
}
