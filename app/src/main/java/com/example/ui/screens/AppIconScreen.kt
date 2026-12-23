package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SmileTheme
import com.example.util.AppIconManager
import com.example.util.AppIconOption

@Composable
fun AppIconScreen(
    isProUser: Boolean,
    onOpenSubscription: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onIconChanged: (AppIconOption) -> Unit = {},
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var activeIcon by remember { mutableStateOf(AppIconManager.getActiveIcon(context)) }
    var previewIcon by remember { mutableStateOf(activeIcon) }

    val previewAccent by animateColorAsState(
        targetValue = Color(previewIcon.accentHex),
        animationSpec = tween(260),
        label = "icon_preview_accent",
    )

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
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("app_icon_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Settings",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App Icon",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Choose how Smilesleep looks on your home screen",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isProUser) smile.blueSoft else smile.amberSoft,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = if (isProUser) primary else smile.amberIcon,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (isProUser) "PRO" else "FREE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isProUser) primary else smile.amberIcon,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Live Home Screen Preview Card
                item {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, previewAccent.copy(alpha = 0.28f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = if (smile.isNight) {
                                            listOf(Color(0xFF151C2F), Color(0xFF1E2942))
                                        } else {
                                            listOf(Color(0xFFEFF5FF), Color(0xFFF6F1FF))
                                        },
                                    ),
                                )
                                .padding(vertical = 22.dp, horizontal = 20.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "HOME SCREEN PREVIEW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                // Mini launcher dock preview
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // Neighbor placeholder tiles
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                                    )

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = Color(previewIcon.bgHex),
                                            shadowElevation = 6.dp,
                                            border = BorderStroke(1.5.dp, previewAccent.copy(alpha = 0.45f)),
                                            modifier = Modifier.size(76.dp),
                                        ) {
                                            Image(
                                                painter = painterResource(id = previewIcon.previewRes),
                                                contentDescription = "${previewIcon.title} app icon preview",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Smilesleep",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                                    )
                                }

                                // Apply action button for the previewed icon
                                val isCurrentActive = previewIcon == activeIcon
                                val isLocked = previewIcon.isProOnly && !isProUser
                                Button(
                                    onClick = {
                                        when {
                                            isLocked -> onOpenSubscription()
                                            isCurrentActive -> onStatusMessage("${previewIcon.title} icon is already active.")
                                            else -> {
                                                val ok = AppIconManager.switchIcon(context, previewIcon)
                                                if (ok) {
                                                    activeIcon = previewIcon
                                                    onIconChanged(previewIcon)
                                                    onStatusMessage("App icon updated to ${previewIcon.title}. Your launcher may take a moment to refresh.")
                                                } else {
                                                    onStatusMessage("Could not change app icon on this device.")
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isCurrentActive,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isLocked) smile.amberIcon else primary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("app_icon_apply_button"),
                                ) {
                                    when {
                                        isCurrentActive -> {
                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("${previewIcon.title} Active", fontWeight = FontWeight.Bold)
                                        }
                                        isLocked -> {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Unlock ${previewIcon.title} with Pro", fontWeight = FontWeight.Bold)
                                        }
                                        else -> {
                                            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Use ${previewIcon.title} Icon", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "ALL ICONS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }

                // 2x2 Grid of Icons
                val rows = AppIconOption.entries.chunked(2)
                items(rows.size) { rowIndex ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rows[rowIndex].forEach { option ->
                            val isSelected = option == activeIcon
                            val isPreviewed = option == previewIcon
                            val locked = option.isProOnly && !isProUser
                            AppIconGridCard(
                                option = option,
                                isSelected = isSelected,
                                isPreviewed = isPreviewed,
                                isLocked = locked,
                                onClick = {
                                    previewIcon = option
                                    if (locked) {
                                        onOpenSubscription()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rows[rowIndex].size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // Helpful Launcher Info Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = smile.mutedPill.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Android updates home screen icons in the background without closing the app. Some launchers wait a few seconds or refresh when you return to the home screen. Existing widgets and notifications continue to work normally.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun AppIconGridCard(
    option: AppIconOption,
    isSelected: Boolean,
    isPreviewed: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val borderColor = when {
        isSelected -> primary
        isPreviewed -> Color(option.accentHex).copy(alpha = 0.7f)
        else -> smile.divider
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isSelected) smile.blueSoft.copy(alpha = 0.55f) else smile.cardSurface,
        border = BorderStroke(if (isSelected || isPreviewed) 1.8.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("app_icon_card_${option.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(option.bgHex),
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, smile.divider.copy(alpha = 0.6f)),
                    modifier = Modifier.size(72.dp),
                ) {
                    Image(
                        painter = painterResource(id = option.previewRes),
                        contentDescription = "${option.title} icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Corner Badge: Selected check or Pro Lock
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSelected -> primary
                                isLocked -> smile.amberIcon
                                else -> Color.Transparent
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        isSelected -> Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        isLocked -> Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Pro locked",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Text(
                text = option.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = option.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = when {
                    isSelected -> primary.copy(alpha = 0.14f)
                    option.isProOnly -> smile.amberSoft
                    else -> smile.successSoft
                },
            ) {
                Text(
                    text = when {
                        isSelected -> "SELECTED"
                        option.isProOnly -> "PRO"
                        else -> "FREE"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp,
                    ),
                    color = when {
                        isSelected -> primary
                        option.isProOnly -> smile.amberIcon
                        else -> smile.successIcon
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
    }
}
