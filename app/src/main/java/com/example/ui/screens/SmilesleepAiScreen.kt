package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import com.example.ui.components.CachedLogoImage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import com.example.R
import com.example.data.AiChatMessageEntity
import com.example.data.ScheduledAiTaskEntity
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.theme.SmileTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val AI_PROFILE_DECORATION_URL =
    "https://elwey.fr/assets/collectibles/avatar_decorations/a_fbef5484c1f491c3ac897e53a5478158.png"

private val STARTER_PROMPTS = listOf(
    "Play soft rain & 30m timer",
    "Set a 6:00 AM wake-up alarm",
    "What's the latest Nightly story?",
    "Remind me to unwind at 10 PM daily",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmilesleepAiScreen(
    messages: List<AiChatMessageEntity>,
    tasks: List<ScheduledAiTaskEntity>,
    isBusy: Boolean,
    isConfigured: Boolean,
    aiCredits: Int = 50,
    isProActive: Boolean = false,
    onOpenSubscription: () -> Unit = {},
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onCancelTask: (ScheduledAiTaskEntity) -> Unit,
    onRunTaskNow: (ScheduledAiTaskEntity) -> Unit,
    onDeleteTask: (ScheduledAiTaskEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Chat, 1 = Scheduled
    var inputText by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    var aiDecorReplay by remember { mutableIntStateOf(0) }

    val activeTaskCount = remember(tasks) { tasks.count { it.status == "ACTIVE" } }
    val listState = rememberLazyListState()

    BackHandler { onDismiss() }

    LaunchedEffect(messages.size, isBusy, activeTab) {
        if (activeTab == 0 && (messages.isNotEmpty() || isBusy)) {
            val targetIndex = (messages.size + (if (isBusy) 1 else 0) - 1).coerceAtLeast(0)
            listState.animateScrollToItem(targetIndex)
        }
    }

    val imeVisible = WindowInsets.isImeVisible

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
        ) {
            // Illustrated Dreamy Hero Header (smoothly compacts when keyboard is open)
            AnimatedVisibility(visible = !imeVisible) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_smilesleep_ai_hero),
                    contentDescription = "Smilesleep AI celestial illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x550A1B36),
                                    Color(0xB80A1B36),
                                ),
                            ),
                        ),
                )

                // Top bar buttons over hero art
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.35f),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() }
                            .testTag("ai_back_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Close Smilesleep AI",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (aiCredits <= 5) Color(0xFFE85D75) else Color.Black.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onOpenSubscription() }
                                .testTag("ai_credits_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "AI credits",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (isProActive) "$aiCredits Pro" else "$aiCredits credits",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        if (activeTab == 0 && messages.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { showClearDialog = true }
                                    .testTag("ai_clear_chat_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = "Clear chat",
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom title block inside hero
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clickable { aiDecorReplay++ }
                                .testTag("ai_hero_avatar"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f)),
                                modifier = Modifier.size(42.dp),
                            ) {
                                CachedLogoImage(
                                    url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq3LoTRYlVzxfFWgkiHjIBqZXU6clO85yCtuAa",
                                    contentDescription = "Smilesleep AI logo — tap to replay animation",
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                )
                            }
                            AnimatedCosmeticImage(
                                source = AI_PROFILE_DECORATION_URL,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                playDurationMs = 3600L,
                                autoPauseIntervalMs = 4500L,
                                replayTrigger = aiDecorReplay,
                                modifier = Modifier
                                    .size(54.dp)
                                    .graphicsLayer {
                                        scaleX = 1.15f
                                        scaleY = 1.15f
                                    },
                            )
                        }
                        Column {
                            Text(
                                text = "Smilesleep AI",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Calm sleep agent • Audio, alarms & cron tasks",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color.White.copy(alpha = 0.90f),
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            }

            // Compact top bar when keyboard is open so input & chat stay spacious
            AnimatedVisibility(visible = imeVisible) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Close Smilesleep AI",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clickable { aiDecorReplay++ },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                            modifier = Modifier.size(32.dp),
                        ) {
                            CachedLogoImage(
                                url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq3LoTRYlVzxfFWgkiHjIBqZXU6clO85yCtuAa",
                                contentDescription = "Smilesleep AI — tap to replay animation",
                                shape = CircleShape,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                            )
                        }
                        AnimatedCosmeticImage(
                            source = AI_PROFILE_DECORATION_URL,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            playDurationMs = 3600L,
                            autoPauseIntervalMs = 4500L,
                            replayTrigger = aiDecorReplay,
                            modifier = Modifier
                                .size(42.dp)
                                .graphicsLayer {
                                    scaleX = 1.14f
                                    scaleY = 1.14f
                                },
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Smilesleep AI",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (aiCredits <= 5) smile.coralSoft else smile.blueSoft,
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenSubscription() },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(
                                text = "$aiCredits cr",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (aiCredits <= 5) smile.coralIcon else primary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    if (activeTab == 0 && messages.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear chat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Segmented Tabs: Chat | Scheduled (N)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val tabLabels = listOf(
                    "Chat",
                    if (activeTaskCount > 0) "Scheduled ($activeTaskCount)" else "Scheduled Tasks",
                )
                tabLabels.forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) primary else smile.mutedPill,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { activeTab = idx }
                            .testTag("ai_tab_$idx"),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = if (idx == 0) Icons.Rounded.AutoAwesome else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (activeTab == 0) {
                // Chat Body
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!isConfigured) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = smile.amberSoft,
                                border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = smile.amberIcon,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "AI Key Required",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "Add your Groq API key under the secret name GROQ_API_KEY in AI Studio Secrets or GitHub Actions Secrets, then rebuild the app.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (messages.isEmpty() && !isBusy) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = smile.blueSoft,
                                    border = BorderStroke(2.dp, primary.copy(alpha = 0.35f)),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier.size(84.dp),
                                ) {
                                    CachedLogoImage(
                                        url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq3LoTRYlVzxfFWgkiHjIBqZXU6clO85yCtuAa",
                                        contentDescription = "Smilesleep AI emblem",
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp)
                                            .clip(CircleShape),
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "How can I help you sleep tonight?",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "I can play sounds or tracks, start sleep timers, set wake-up alarms, tell you about the latest Nightly Reads, and schedule automated tasks.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                )
                                Spacer(Modifier.height(16.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    STARTER_PROMPTS.forEach { prompt ->
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = smile.cardSurface,
                                            border = BorderStroke(1.dp, smile.divider),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable(enabled = !isBusy) { onSendMessage(prompt) },
                                        ) {
                                            Text(
                                                text = prompt,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = primary,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(messages, key = { it.id }) { msg ->
                        if (msg.role == "user") {
                            UserChatBubble(content = msg.content)
                        } else {
                            AssistantChatBubble(message = msg)
                        }
                    }

                    if (isBusy) {
                        item {
                            ThinkingBubble()
                        }
                    }
                }

                // Composer Input Bar
                Surface(
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = "Ask to play rain, set alarm, schedule…",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (inputText.isNotBlank() && !isBusy) {
                                        onSendMessage(inputText)
                                        inputText = ""
                                    }
                                },
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primary,
                                unfocusedBorderColor = smile.divider,
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_chat_input"),
                        )
                        Spacer(Modifier.width(8.dp))
                        val canSend = inputText.isNotBlank() && !isBusy
                        Surface(
                            shape = CircleShape,
                            color = if (canSend) primary else smile.mutedPill,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .clickable(enabled = canSend) {
                                    onSendMessage(inputText)
                                    inputText = ""
                                }
                                .testTag("ai_send_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send message",
                                    tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                // Scheduled Tasks (Cron) Tab
                ScheduledTasksContent(
                    tasks = tasks,
                    onRunTaskNow = onRunTaskNow,
                    onCancelTask = onCancelTask,
                    onDeleteTask = onDeleteTask,
                    onAskAiToSchedule = { activeTab = 0 },
                )
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear AI Chat?") },
            text = { Text("This clears your conversation history. Your scheduled tasks and alarms stay active.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearChat()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun UserChatBubble(content: String) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp),
            color = primary,
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun AssistantChatBubble(message: AiChatMessageEntity) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var showReasoning by remember(message.id) { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            shape = CircleShape,
            color = smile.blueSoft,
            border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
            modifier = Modifier.size(34.dp),
        ) {
            CachedLogoImage(
                url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq3LoTRYlVzxfFWgkiHjIBqZXU6clO85yCtuAa",
                contentDescription = "Smilesleep AI",
                shape = CircleShape,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Collapsible Thinking & Reasoning Drawer
            if (!message.reasoning.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = smile.mutedPill.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showReasoning = !showReasoning },
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Thinking & Reasoning",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = primary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                softWrap = false,
                            )
                            Icon(
                                imageVector = if (showReasoning) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showReasoning) "Hide reasoning" else "Show reasoning",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        AnimatedVisibility(
                            visible = showReasoning,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Text(
                                text = message.reasoning,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    lineHeight = 18.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }

            // Pure assistant reply card
            Surface(
                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                )
            }

            // Executed Action Badge(s)
            if (!message.actionSummary.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = smile.successSoft,
                    border = BorderStroke(1.dp, smile.successIcon.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Action executed",
                            tint = smile.successIcon,
                            modifier = Modifier.size(16.dp).padding(top = 1.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Action Executed",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = smile.successIcon,
                            )
                            Text(
                                text = message.actionSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingBubble() {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = smile.blueSoft,
            border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
            modifier = Modifier.size(34.dp),
        ) {
            CachedLogoImage(
                url = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq3LoTRYlVzxfFWgkiHjIBqZXU6clO85yCtuAa",
                contentDescription = "Smilesleep AI thinking",
                shape = CircleShape,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = smile.cardSurface,
            border = BorderStroke(1.dp, smile.divider),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Thinking & reasoning…",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScheduledTasksContent(
    tasks: List<ScheduledAiTaskEntity>,
    onRunTaskNow: (ScheduledAiTaskEntity) -> Unit,
    onCancelTask: (ScheduledAiTaskEntity) -> Unit,
    onDeleteTask: (ScheduledAiTaskEntity) -> Unit,
    onAskAiToSchedule: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val activeTasks = remember(tasks) { tasks.filter { it.status == "ACTIVE" }.sortedBy { it.scheduledAtMs } }
    val pastTasks = remember(tasks) { tasks.filter { it.status != "ACTIVE" }.sortedByDescending { it.lastRunAtMs.coerceAtLeast(it.createdAt) } }

    if (tasks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(smile.blueSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "No Scheduled Tasks Yet",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Tell Smilesleep AI something like \"Play rain every night at 10 PM\" or \"Stop music in 45 minutes\" and it will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAskAiToSchedule,
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask Smilesleep AI", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (activeTasks.isNotEmpty()) {
            item {
                Text(
                    text = "Active (${activeTasks.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            items(activeTasks, key = { it.id }) { task ->
                ScheduledTaskCard(
                    task = task,
                    onRunNow = { onRunTaskNow(task) },
                    onCancel = { onCancelTask(task) },
                    onDelete = { onDeleteTask(task) },
                )
            }
        }

        if (pastTasks.isNotEmpty()) {
            item {
                Text(
                    text = "Completed & Cancelled (${pastTasks.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = if (activeTasks.isNotEmpty()) 8.dp else 0.dp),
                )
            }
            items(pastTasks, key = { it.id }) { task ->
                ScheduledTaskCard(
                    task = task,
                    onRunNow = { onRunTaskNow(task) },
                    onCancel = { onCancelTask(task) },
                    onDelete = { onDeleteTask(task) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduledTaskCard(
    task: ScheduledAiTaskEntity,
    onRunNow: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val isActive = task.status == "ACTIVE"
    val formatter = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()) }
    val whenLabel = remember(task.scheduledAtMs) { formatter.format(Date(task.scheduledAtMs)) }

    val (icon: ImageVector, iconTint: Color, iconBg: Color) = when (task.actionType.uppercase()) {
        "PLAY_AMBIENT", "PLAY_TRACK" -> Triple(Icons.Rounded.Water, primary, smile.blueSoft)
        "STOP_AUDIO" -> Triple(Icons.Rounded.StopCircle, smile.coralIcon, smile.coralSoft)
        "START_TIMER" -> Triple(Icons.Rounded.Timer, smile.amberIcon, smile.amberSoft)
        "SET_ALARM" -> Triple(Icons.Rounded.Alarm, smile.successIcon, smile.successSoft)
        else -> Triple(Icons.Rounded.NotificationsActive, smile.infoBadge, smile.infoBg)
    }

    val (statusLabel, statusBg, statusFg) = when (task.status.uppercase()) {
        "ACTIVE" -> Triple("Active", smile.blueSoft, primary)
        "COMPLETED" -> Triple("Done", smile.successSoft, smile.successIcon)
        else -> Triple("Cancelled", smile.mutedPill, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, if (isActive) primary.copy(alpha = 0.3f) else smile.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(shape = RoundedCornerShape(50), color = statusBg) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusFg,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        if (task.repeatDaily) {
                            Surface(shape = RoundedCornerShape(50), color = smile.infoBg) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Icon(Icons.Rounded.Repeat, contentDescription = null, tint = smile.infoBadge, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Daily",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = smile.infoBadge,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                    if (task.description.isNotBlank() && task.description != task.title) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = whenLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isActive) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onRunNow,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Run Now", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                }
                if (isActive) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(40.dp),
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp), tint = smile.coralIcon)
                        Spacer(Modifier.width(4.dp))
                        Text("Cancel", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = smile.coralIcon, maxLines = 1, softWrap = false)
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete scheduled task", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
