package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.claw.EngineState
import com.example.claw.InstalledModelStatus
import com.example.claw.ModelDownloadState
import com.example.claw.OpenRouterKeyInfo
import com.example.claw.SmileClawModelVariant
import com.example.claw.SmileClawProviderMode
import com.example.claw.formatByteSize
import com.example.ui.components.monoTextFieldColors
import com.example.ui.components.rememberMonoPalette
import com.example.ui.theme.SmileTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsOfflineAiSheetContent(
    clawModelStatuses: List<InstalledModelStatus>,
    clawActiveModelId: String,
    clawDownloadState: ModelDownloadState,
    clawEngineState: EngineState,
    clawIsImporting: Boolean,
    clawProviderMode: SmileClawProviderMode,
    clawOpenRouterModelId: String,
    clawOpenRouterKeyInfo: OpenRouterKeyInfo,
    clawIsVerifyingKey: Boolean,
    clawKeyError: String?,
    apiKeyDraft: String,
    showApiKey: Boolean,
    onApiKeyDraftChange: (String) -> Unit,
    onToggleShowApiKey: () -> Unit,
    onPickLocalGguf: () -> Unit,
    onClawVerifyAndSaveKey: (String, (Boolean) -> Unit) -> Unit,
    onClawClearOpenRouterKey: () -> Unit,
    onClawSetProviderMode: (SmileClawProviderMode) -> Unit,
    onClawSelectOrDownload: (SmileClawModelVariant) -> Unit,
    onClawPauseDownload: () -> Unit,
    onClawResumeDownload: () -> Unit,
    onClawCancelDownload: () -> Unit,
    onClawDeleteModel: (SmileClawModelVariant) -> Unit,
) {
    val mono = rememberMonoPalette()
    val smile = SmileTheme.colors
    val context = LocalContext.current
    val fieldColors = monoTextFieldColors(mono)

    SettingsSectionCard(title = "OpenRouter Online AI (Free & Paid Models)") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = mono.ink,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (clawOpenRouterKeyInfo.hasKey) {
                            "Connected (${clawOpenRouterKeyInfo.maskedKey})"
                        } else {
                            "Connect OpenRouter API Key"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    Text(
                        text = if (clawOpenRouterKeyInfo.hasKey) {
                            buildString {
                                append(if (clawOpenRouterKeyInfo.isVerified) "Verified" else "Saved")
                                append(
                                    if (clawOpenRouterKeyInfo.syncedToAccount) {
                                        " • Synced to Google account"
                                    } else {
                                        " • Encrypted on device"
                                    },
                                )
                                clawOpenRouterKeyInfo.limitRemainingText?.takeIf { it.isNotBlank() }?.let {
                                    append(" • $it")
                                }
                            }
                        } else {
                            "Access free online models like liquid/lfm-3-1.7b:free directly in Smile Offline Assistant."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (clawOpenRouterKeyInfo.hasKey) smile.successIcon else mono.muted,
                    )
                }
                if (clawOpenRouterKeyInfo.hasKey) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = smile.successSoft,
                    ) {
                        Text(
                            text = "READY",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = smile.successIcon,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = mono.pill,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "How to get your free OpenRouter API key:",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    Text(
                        text = "1. Tap \"Get Free API Key\" below and sign in to OpenRouter.\n2. Tap \"Create Key\", name it Smile Offline Assistant, and copy it (starts with sk-or-).\n3. Paste it below and tap \"Verify & Save Key\". Your key is encrypted on your device and saved privately to your account only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    runCatching {
                        val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://openrouter.ai/keys"))
                        context.startActivity(openIntent)
                    }
                },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, mono.divider),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_get_openrouter_key_button"),
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Get Free API Key (openrouter.ai/keys)", fontWeight = FontWeight.Bold)
            }

            OutlinedTextField(
                value = apiKeyDraft,
                onValueChange = onApiKeyDraftChange,
                label = { Text("OpenRouter API Key") },
                placeholder = { Text("sk-or-v1-...") },
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = onToggleShowApiKey) {
                        Icon(
                            imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showApiKey) "Hide API key" else "Show API key",
                        )
                    }
                },
                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_openrouter_key_input"),
            )

            if (!clawKeyError.isNullOrBlank()) {
                Text(
                    text = clawKeyError,
                    style = MaterialTheme.typography.bodySmall,
                    color = smile.coralIcon,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        onClawVerifyAndSaveKey(apiKeyDraft) { ok ->
                            if (ok) onApiKeyDraftChange("")
                        }
                    },
                    enabled = !clawIsVerifyingKey && apiKeyDraft.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = mono.accentBg,
                        contentColor = mono.accentFg,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_verify_openrouter_key_button"),
                ) {
                    if (clawIsVerifyingKey) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = mono.accentFg,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Checking...")
                    } else {
                        Text("Verify & Save Key", fontWeight = FontWeight.Bold)
                    }
                }

                if (clawOpenRouterKeyInfo.hasKey) {
                    OutlinedButton(
                        onClick = onClawClearOpenRouterKey,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, smile.coralIcon.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = smile.coralIcon),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_remove_openrouter_key_button"),
                    ) {
                        Text("Remove", color = smile.coralIcon)
                    }
                }
            }

            if (clawOpenRouterKeyInfo.hasKey) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val isOnline = clawProviderMode == SmileClawProviderMode.OPENROUTER
                    OutlinedButton(
                        onClick = { onClawSetProviderMode(SmileClawProviderMode.OPENROUTER) },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            if (isOnline) 1.6.dp else 1.dp,
                            if (isOnline) mono.ink else mono.divider,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isOnline) mono.accentBg else mono.card,
                            contentColor = if (isOnline) mono.accentFg else mono.ink,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_use_online_mode_button"),
                    ) {
                        Text(
                            text = if (isOnline) "Online Active" else "Use Online",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    OutlinedButton(
                        onClick = { onClawSetProviderMode(SmileClawProviderMode.OFFLINE) },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            if (!isOnline) 1.6.dp else 1.dp,
                            if (!isOnline) mono.ink else mono.divider,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (!isOnline) mono.accentBg else mono.card,
                            contentColor = if (!isOnline) mono.accentFg else mono.ink,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_use_offline_mode_button"),
                    ) {
                        Text(
                            text = if (!isOnline) "Offline Active" else "Use Offline",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Text(
                    text = "Selected online model: $clawOpenRouterModelId",
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.muted,
                )
            }
        }
    }

    SettingsSectionCard(title = "Local GGUF Engine & Import") {
        val activeStatus = clawModelStatuses.firstOrNull { it.variant.id == clawActiveModelId }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (clawEngineState) {
                        is EngineState.Ready -> clawEngineState.modelName
                        is EngineState.Loading -> "Loading ${clawEngineState.modelName}..."
                        is EngineState.Error -> clawEngineState.modelName
                        EngineState.Unloaded -> activeStatus?.variant?.fileName ?: "No Offline Model Loaded"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = mono.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when (clawEngineState) {
                        is EngineState.Ready -> "Engine loaded in memory and ready offline"
                        is EngineState.Loading -> "Initializing native GGUF weights..."
                        is EngineState.Error -> clawEngineState.message
                        EngineState.Unloaded -> "Download LiquidAI LFM3-1.7B below or import a local .gguf file"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (clawEngineState is EngineState.Error) smile.coralIcon else mono.muted,
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = when (clawEngineState) {
                    is EngineState.Ready -> smile.successSoft
                    is EngineState.Error -> smile.coralSoft
                    else -> mono.pill
                },
            ) {
                Text(
                    text = when (clawEngineState) {
                        is EngineState.Ready -> "READY"
                        is EngineState.Loading -> "LOADING"
                        is EngineState.Error -> "ERROR"
                        EngineState.Unloaded -> "IDLE"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = when (clawEngineState) {
                        is EngineState.Ready -> smile.successIcon
                        is EngineState.Loading -> mono.ink
                        is EngineState.Error -> smile.coralIcon
                        EngineState.Unloaded -> mono.muted
                    },
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        if (clawEngineState is EngineState.Error && activeStatus != null && activeStatus.isInstalled) {
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onClawSelectOrDownload(activeStatus.variant) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_retry_load_model_button"),
            ) {
                Text("Retry Loading Model", fontWeight = FontWeight.Bold)
            }
        }

        when (val dl = clawDownloadState) {
            is ModelDownloadState.Downloading -> {
                HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Downloading ${dl.fileName}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${dl.percent}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { dl.progress },
                        color = mono.ink,
                        trackColor = mono.pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${formatByteSize(dl.bytesDownloaded)} / ${formatByteSize(dl.totalBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(
                                onClick = onClawPauseDownload,
                                colors = ButtonDefaults.textButtonColors(contentColor = mono.ink),
                            ) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause download", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pause")
                            }
                            TextButton(
                                onClick = onClawCancelDownload,
                                colors = ButtonDefaults.textButtonColors(contentColor = smile.coralIcon),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel download", tint = smile.coralIcon, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Cancel", color = smile.coralIcon)
                            }
                        }
                    }
                }
            }

            is ModelDownloadState.Paused -> {
                HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (dl.waitingForNetwork) {
                            "Paused (waiting for network) • ${dl.fileName} (${dl.percent}%)"
                        } else {
                            "Paused • ${dl.fileName} (${dl.percent}%)"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    LinearProgressIndicator(
                        progress = { dl.progress },
                        color = mono.ink,
                        trackColor = mono.pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onClawCancelDownload,
                            colors = ButtonDefaults.textButtonColors(contentColor = smile.coralIcon),
                        ) {
                            Text("Cancel", color = smile.coralIcon)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onClawResumeDownload,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Resume (${dl.percent}%)")
                        }
                    }
                }
            }

            is ModelDownloadState.Error -> {
                HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Download failed (${dl.fileName}): ${dl.message}",
                        style = MaterialTheme.typography.bodySmall,
                        color = smile.coralIcon,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onClawCancelDownload,
                            colors = ButtonDefaults.textButtonColors(contentColor = mono.ink),
                        ) {
                            Text("Dismiss")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onClawResumeDownload,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Retry Download")
                        }
                    }
                }
            }

            else -> Unit
        }

        HorizontalDivider(color = mono.divider, modifier = Modifier.padding(vertical = 12.dp))

        OutlinedButton(
            onClick = onPickLocalGguf,
            enabled = !clawIsImporting,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, mono.divider),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_import_gguf_button"),
        ) {
            if (clawIsImporting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = mono.ink,
                )
                Spacer(Modifier.width(8.dp))
                Text("Importing .gguf model...", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Import Local .gguf File", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (clawModelStatuses.isNotEmpty()) {
        SettingsSectionCard(title = "Offline GGUF Models (LFM2.5-1.2B & LFM3-1.7B)") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                clawModelStatuses.forEach { status ->
                    val variant = status.variant
                    val isActive = variant.id == clawActiveModelId && status.isInstalled
                    val isDownloadingThis = clawDownloadState is ModelDownloadState.Downloading &&
                        clawDownloadState.modelId == variant.id
                    val isPausedThis = clawDownloadState is ModelDownloadState.Paused &&
                        clawDownloadState.modelId == variant.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isActive) mono.pill else mono.card,
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) mono.ink else mono.divider,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                when {
                                    isDownloadingThis -> onClawPauseDownload()
                                    isPausedThis -> onClawResumeDownload()
                                    else -> onClawSelectOrDownload(variant)
                                }
                            }
                            .testTag("settings_claw_model_${variant.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = variant.displayLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (status.isInstalled) {
                                            formatByteSize(status.actualSizeBytes)
                                        } else {
                                            variant.sizeLabel
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mono.muted,
                                    )
                                    if (variant.isLighter) {
                                        Surface(shape = RoundedCornerShape(50), color = smile.successSoft) {
                                            Text(
                                                text = "Lighter",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                color = smile.successIcon,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    if (variant.isRecommended) {
                                        Surface(shape = RoundedCornerShape(50), color = mono.pill) {
                                            Text(
                                                text = "Recommended",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                color = mono.ink,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    if (variant.isMemoryTight) {
                                        Surface(shape = RoundedCornerShape(50), color = smile.coralSoft) {
                                            Text(
                                                text = "Memory tight",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                color = smile.coralIcon,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    if (variant.isImported) {
                                        Surface(shape = RoundedCornerShape(50), color = smile.amberSoft) {
                                            Text(
                                                text = "Imported",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                color = smile.amberIcon,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    if (isActive) {
                                        Surface(shape = RoundedCornerShape(50), color = smile.successSoft) {
                                            Text(
                                                text = "Active",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                color = smile.successIcon,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (status.isInstalled) {
                                if (!isActive) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = mono.accentBg,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { onClawSelectOrDownload(variant) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                        ) {
                                            Text(
                                                text = "Use",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = mono.accentFg,
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = { onClawDeleteModel(variant) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete ${variant.fileName}",
                                        tint = smile.coralIcon,
                                    )
                                }
                            } else if (isDownloadingThis) {
                                IconButton(onClick = onClawPauseDownload) {
                                    Icon(
                                        imageVector = Icons.Rounded.Pause,
                                        contentDescription = "Pause download",
                                        tint = mono.ink,
                                    )
                                }
                            } else if (isPausedThis) {
                                IconButton(onClick = onClawResumeDownload) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Resume download",
                                        tint = mono.ink,
                                    )
                                }
                            } else {
                                IconButton(onClick = { onClawSelectOrDownload(variant) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = "Download ${variant.fileName}",
                                        tint = mono.ink,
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
