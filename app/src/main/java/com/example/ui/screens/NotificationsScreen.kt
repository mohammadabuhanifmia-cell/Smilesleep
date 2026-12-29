package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.AppNotificationEntity
import com.example.data.NotificationTarget
import com.example.data.ProGift
import com.example.data.WalletTransaction
import com.example.ui.components.CachedLogoImage
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.components.rememberMonoPalette
import com.example.ui.theme.SmileTheme
import com.example.util.SperxPricingHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val URL_NOTIFICATIONS_HEADER_ICON =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq8yBy0KX3JHnGuyUwQ91lBfoW5vit0a2eYRm7"

private val SILENT_NOTIFICATION_TYPES = setOf("FAJR", "PRAYER", "PRAYER_ADHAN", "SILENT")

@Composable
fun NotificationsScreen(
    notifications: List<AppNotificationEntity>,
    walletTransactions: List<WalletTransaction> = emptyList(),
    sentGifts: List<ProGift> = emptyList(),
    receivedGifts: List<ProGift> = emptyList(),
    onNotificationClick: (AppNotificationEntity) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNotification: (AppNotificationEntity) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val mono = rememberMonoPalette()
    val primary = mono.ink
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = General, 1 = Silent, 2 = Transactions
    val generalNotifications = remember(notifications) {
        notifications.filter { it.type.uppercase(Locale.US) !in SILENT_NOTIFICATION_TYPES }
    }
    val silentNotifications = remember(notifications) {
        notifications.filter { it.type.uppercase(Locale.US) in SILENT_NOTIFICATION_TYPES }
    }
    val visibleNotifications = if (selectedTab == 0) generalNotifications else silentNotifications
    val unreadGeneralCount = generalNotifications.count { !it.isRead }
    val anyUnreadCount = notifications.count { !it.isRead }

    val txEntries = remember(walletTransactions, sentGifts, receivedGifts) {
        buildList {
            walletTransactions.forEach { tx ->
                add(
                    SilentTransactionRowData(
                        key = "tx_${tx.id}",
                        title = tx.title.ifBlank { if (tx.isTopUp) "Sperx Top Up" else "Purchase" },
                        subtitle = buildString {
                            if (tx.paymentMethodLabel.isNotBlank()) append(tx.paymentMethodLabel)
                            if (tx.txCode.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(tx.txCode)
                            }
                        }.ifBlank { "Wallet transaction" },
                        amountLabel = if (tx.amountDelta >= 0L) {
                            "+${SperxPricingHelper.formatSperx(tx.amountDelta)} Sperx"
                        } else {
                            "${SperxPricingHelper.formatSperx(tx.amountDelta)} Sperx"
                        },
                        isIncoming = tx.isTopUp,
                        timestampMs = tx.createdAt,
                        isGift = false,
                    ),
                )
            }
            sentGifts.forEach { g ->
                add(
                    SilentTransactionRowData(
                        key = "gs_${g.id}",
                        title = "Gift Sent • ${g.planLabel}",
                        subtitle = "To ${g.recipientName}" + if (g.recipientHandle.isNotBlank()) " (@${g.recipientHandle})" else "",
                        amountLabel = g.status.replaceFirstChar { it.uppercase() },
                        isIncoming = false,
                        timestampMs = g.createdAt,
                        isGift = true,
                    ),
                )
            }
            receivedGifts.forEach { g ->
                add(
                    SilentTransactionRowData(
                        key = "gr_${g.id}",
                        title = "Gift Received • ${g.planLabel}",
                        subtitle = "From ${g.senderName}" + if (g.senderHandle.isNotBlank()) " (@${g.senderHandle})" else "",
                        amountLabel = if (g.isRedeemed) "Claimed" else "Ready",
                        isIncoming = true,
                        timestampMs = g.createdAt,
                        isGift = true,
                    ),
                )
            }
        }.sortedByDescending { it.timestampMs }
    }

    BackHandler { onDismiss() }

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
                .widthIn(max = 600.dp),
        ) {
            // Redesigned header with top-right Close (X) button
            Surface(
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CachedLogoImage(
                        url = URL_NOTIFICATIONS_HEADER_ICON,
                        contentDescription = "Notifications icon",
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Notifications",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                            )
                            if (unreadGeneralCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = primary,
                                ) {
                                    Text(
                                        text = "$unreadGeneralCount",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (unreadGeneralCount > 0) {
                                "$unreadGeneralCount unread alert${if (unreadGeneralCount == 1) "" else "s"}"
                            } else {
                                "General alerts & silent prayer notices"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (anyUnreadCount > 0) {
                        IconButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.testTag("notifications_mark_all_read"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = "Mark all read",
                                tint = primary,
                            )
                        }
                    }
                    if (notifications.isNotEmpty()) {
                        IconButton(
                            onClick = onClearAll,
                            modifier = Modifier.testTag("notifications_clear_all"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear all notifications",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.width(2.dp))
                    Surface(
                        shape = CircleShape,
                        color = smile.mutedPill,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .testTag("notifications_close_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close notifications",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = smile.cardSurface,
                contentColor = primary,
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "General",
                                fontWeight = if (selectedTab == 0) FontWeight.ExtraBold else FontWeight.SemiBold,
                            )
                            if (generalNotifications.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selectedTab == 0) primary else smile.mutedPill,
                                ) {
                                    Text(
                                        text = "${generalNotifications.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selectedTab == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("notifications_tab_general"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Silent",
                                fontWeight = if (selectedTab == 1) FontWeight.ExtraBold else FontWeight.SemiBold,
                            )
                            if (silentNotifications.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selectedTab == 1) primary else smile.mutedPill,
                                ) {
                                    Text(
                                        text = "${silentNotifications.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selectedTab == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("notifications_tab_silent"),
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = "Transactions",
                                maxLines = 1,
                                fontWeight = if (selectedTab == 2) FontWeight.ExtraBold else FontWeight.SemiBold,
                            )
                            if (txEntries.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selectedTab == 2) primary else smile.mutedPill,
                                ) {
                                    Text(
                                        text = "${txEntries.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selectedTab == 2) mono.accentFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("notifications_tab_transactions"),
                )
            }

            if (selectedTab == 2) {
                SilentTransactionsList(
                    entries = txEntries,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (visibleNotifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(smile.blueSoft, smile.blueSoft.copy(alpha = 0.25f)),
                                        ),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (selectedTab == 1) Icons.Rounded.NotificationsOff else Icons.Rounded.NotificationsNone,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(40.dp),
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = if (selectedTab == 1) "No silent alerts" else "You're all caught up",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (selectedTab == 1) {
                                    "Quiet prayer, Fajr, and low-priority notices appear here without increasing your unread badge."
                                } else {
                                    "New app updates, bedtime reminders, Arena replies, and approved requests will appear right here."
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("notifications_empty_done_button"),
                            ) {
                                Text("Back to Smilesleep", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(visibleNotifications, key = { it.id }) { item ->
                        NotificationCard(
                            notification = item,
                            onClick = { onNotificationClick(item) },
                            onDelete = { onDeleteNotification(item) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notification: AppNotificationEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val context = LocalContext.current

    val (icon, iconBg, iconTint) = when (notification.type.uppercase(Locale.US)) {
        "WELCOME" -> Triple(Icons.Rounded.WavingHand, smile.blueSoft, primary)
        "BEDTIME" -> Triple(Icons.Rounded.Bedtime, smile.infoBg, smile.infoBadge)
        "FAJR" -> Triple(Icons.Rounded.WbTwilight, smile.amberSoft, smile.amberIcon)
        "PRAYER", "PRAYER_ADHAN" -> Triple(Icons.Rounded.Mosque, smile.successSoft, smile.successIcon)
        "SILENT" -> Triple(Icons.Rounded.NotificationsOff, smile.mutedPill, MaterialTheme.colorScheme.onSurfaceVariant)
        "EXPLORE_NEW" -> Triple(Icons.Rounded.Explore, smile.successSoft, smile.successIcon)
        "AI_TASK" -> Triple(Icons.Rounded.AutoAwesome, smile.blueSoft, primary)
        "BUG_APPROVED" -> Triple(Icons.Rounded.BugReport, smile.coralSoft, smile.coralIcon)
        "PRO_UNLOCKED" -> Triple(Icons.Rounded.WorkspacePremium, smile.amberSoft, smile.amberIcon)
        "PRO_GIFT" -> Triple(Icons.Rounded.CardGiftcard, smile.mutedPill, MaterialTheme.colorScheme.onSurface)
        "CHAT_ARENA" -> Triple(Icons.Rounded.ChatBubbleOutline, smile.successSoft, smile.successIcon)
        "UPDATE" -> Triple(Icons.Rounded.SystemUpdate, smile.blueSoft, primary)
        else -> Triple(Icons.Rounded.NotificationsNone, smile.mutedPill, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    val extractedImageUrl = extractHttpsImageUrl(notification.body)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (!notification.isRead) smile.cardSurface else smile.cardSurface.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (!notification.isRead) 1.5.dp else 1.dp,
            color = if (!notification.isRead) primary.copy(alpha = 0.42f) else smile.divider,
        ),
        shadowElevation = if (!notification.isRead) 3.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("notification_card_${notification.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (extractedImageUrl != null) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(extractedImageUrl)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(true)
                        .build(),
                    contentDescription = notification.title,
                    contentScale = ContentScale.Crop,
                    loading = {
                        ShimmerSkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                        )
                    },
                    error = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = notification.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (!notification.isRead) FontWeight.ExtraBold else FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (!notification.isRead) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(primary),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = notification.body.replace(Regex("https://\\S+\\.(?:jpg|jpeg|png|webp|gif)\\S*", RegexOption.IGNORE_CASE), "").trim(),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = formatRelativeTime(notification.createdAt),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (notification.parsedTarget != NotificationTarget.HOME) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = smile.blueSoft,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = notification.parsedTarget.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = primary,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("notification_delete_${notification.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss notification",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private fun extractHttpsImageUrl(text: String): String? {
    val match = Regex("https://\\S+\\.(?:jpg|jpeg|png|webp|gif)(?:\\?\\S*)?", RegexOption.IGNORE_CASE).find(text)
    return match?.value
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diff = System.currentTimeMillis() - timestampMs
    return when {
        diff < 60_000L -> "Just now"
        diff < 3_600_000L -> "${(diff / 60_000L).toInt()}m ago"
        diff < 86_400_000L -> "${(diff / 3_600_000L).toInt()}h ago"
        else -> SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(timestampMs))
    }
}

private data class SilentTransactionRowData(
    val key: String,
    val title: String,
    val subtitle: String,
    val amountLabel: String,
    val isIncoming: Boolean,
    val timestampMs: Long,
    val isGift: Boolean,
)

@Composable
private fun SilentTransactionsList(
    entries: List<SilentTransactionRowData>,
    modifier: Modifier = Modifier,
) {
    val mono = rememberMonoPalette()
    if (entries.isEmpty()) {
        Box(
            modifier = modifier.padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(mono.pill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = "No transactions",
                            tint = mono.ink,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Text(
                        text = "No transactions yet",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                    Text(
                        text = "Top-ups, AI credit purchases, and gifts sent or received appear silently here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(entries, key = { it.key }) { item ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(mono.pill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when {
                                item.isGift -> Icons.Rounded.CardGiftcard
                                item.isIncoming -> Icons.Rounded.ArrowDownward
                                else -> Icons.Rounded.ArrowUpward
                            },
                            contentDescription = item.title,
                            tint = mono.ink,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatRelativeTime(item.timestampMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = mono.muted,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (item.isIncoming) mono.accentBg else mono.pill,
                    ) {
                        Text(
                            text = item.amountLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (item.isIncoming) mono.accentFg else mono.ink,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

