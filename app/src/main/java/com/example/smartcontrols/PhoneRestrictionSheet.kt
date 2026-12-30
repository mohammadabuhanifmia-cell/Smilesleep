package com.example.smartcontrols

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PreferencesStore
import com.example.ui.components.rememberMonoPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneRestrictionSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mono = rememberMonoPalette()
    val cfg by PhoneRestrictionPrefs.config.collectAsStateWithLifecycle()
    val prefsStore = remember(context) { PreferencesStore(context.applicationContext) }
    val livePrefs by prefsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = null)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showTimeDialog by remember { mutableStateOf<String?>(null) } // "start" or "end"
    var codeInput by remember { mutableStateOf("") }
    var codeFeedback by remember { mutableStateOf<String?>(null) }
    var durationMinutes by remember { mutableIntStateOf(30) }
    var hasUsageAccess by remember { mutableStateOf(SmartControlsPermissions.hasUsageStatsAccess(context)) }
    var hasOverlayAccess by remember { mutableStateOf(SmartControlsPermissions.hasOverlayPermission(context)) }
    var hasDndAccess by remember { mutableStateOf(SmartControlsPermissions.hasDndPolicyAccess(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = SmartControlsPermissions.hasUsageStatsAccess(context)
                hasOverlayAccess = SmartControlsPermissions.hasOverlayPermission(context)
                hasDndAccess = SmartControlsPermissions.hasDndPolicyAccess(context)
                SmartControlsService.syncFromPrefs(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = mono.bg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(mono.accentBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneDisabled,
                        contentDescription = "Phone Restriction Mode",
                        tint = mono.accentFg,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Phone Restriction Mode",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                    Text(
                        text = "Full-screen lock allowing Calls, SMS, Talking SMS & Camera only",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("phone_restrict_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Phone Restriction Mode",
                        tint = mono.ink,
                    )
                }
            }

            // Permissions card so app relocking & non-Call/SMS notification muting work reliably
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = mono.ink, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Protection & Notification Guard",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            Text(
                                text = "Blocks other apps and mutes notifications except Calls & SMS",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        }
                    }
                    RestrictionPermRow(
                        title = "App Usage Access",
                        subtitle = "Detects and blocks disallowed apps immediately",
                        granted = hasUsageAccess,
                        mono = mono,
                        onEnable = { SmartControlsPermissions.openUsageAccessSettings(context) },
                    )
                    RestrictionPermRow(
                        title = "Display Over Other Apps",
                        subtitle = "Relocks screen if Home or Recents is pressed",
                        granted = hasOverlayAccess,
                        mono = mono,
                        onEnable = { SmartControlsPermissions.openOverlaySettings(context) },
                    )
                    RestrictionPermRow(
                        title = "Do Not Disturb Access",
                        subtitle = "Mutes other apps' notifications (allows Calls & SMS only)",
                        granted = hasDndAccess,
                        mono = mono,
                        onEnable = { SmartControlsPermissions.openDndPolicySettings(context) },
                    )
                }
            }

            // Daily schedule card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = mono.ink, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Schedule",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            Text(
                                text = "Restrict automatically during chosen hours",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        }
                        Switch(
                            checked = cfg.scheduleEnabled,
                            onCheckedChange = { enabled ->
                                PhoneRestrictionPrefs.update(context) { it.copy(scheduleEnabled = enabled) }
                                SmartControlsService.syncFromPrefs(context)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = mono.accentFg,
                                checkedTrackColor = mono.accentBg,
                            ),
                            modifier = Modifier.testTag("phone_restrict_schedule_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = mono.pill,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showTimeDialog = "start" }
                                .testTag("phone_restrict_start_time"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text("From", style = MaterialTheme.typography.labelSmall, color = mono.muted)
                                Text(
                                    text = formatMinutesOfDay(cfg.scheduleStartMinutes),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = mono.ink,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = mono.pill,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showTimeDialog = "end" }
                                .testTag("phone_restrict_end_time"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text("To", style = MaterialTheme.typography.labelSmall, color = mono.muted)
                                Text(
                                    text = formatMinutesOfDay(cfg.scheduleEndMinutes),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = mono.ink,
                                )
                            }
                        }
                    }
                }
            }

            // Prayer Auto-Restriction card (15 minutes at each fard prayer)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Mosque, contentDescription = null, tint = mono.ink, modifier = Modifier.size(20.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Prayer Auto-Restriction (15 min)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            Text(
                                text = "Locks the phone for 15 minutes when Fajr, Dhuhr, Asr, Maghrib, or Isha arrives",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        }
                        Switch(
                            checked = cfg.prayerAutoLockEnabled,
                            onCheckedChange = { enabled ->
                                PhoneRestrictionPrefs.update(context) { it.copy(prayerAutoLockEnabled = enabled) }
                                SmartControlsService.syncFromPrefs(context)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = mono.accentFg,
                                checkedTrackColor = mono.accentBg,
                            ),
                            modifier = Modifier.testTag("phone_restrict_prayer_switch"),
                        )
                    }

                    // Local Prayer Times & 15-min restriction windows (exact parity with Prayer screen)
                    val (prayerLocation, fardEntries) = remember(context, cfg.prayerAutoLockEnabled, livePrefs) {
                        PhoneRestrictionPrefs.todayFardPrayerEntries(
                            context = context,
                            livePrefs = livePrefs,
                        )
                    }
                    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.US) }
                    if (fardEntries.isNotEmpty()) {
                        HorizontalDivider(color = mono.divider, modifier = Modifier.padding(horizontal = 16.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Today's Prayer Windows",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = prayerLocation,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.muted,
                                    maxLines = 1,
                                )
                            }
                            val nowMs = System.currentTimeMillis()
                            fardEntries.forEach { entry ->
                                val startStr = timeFmt.format(Date(entry.triggerMillis))
                                val endMs = entry.triggerMillis + PhoneRestrictionPrefs.PRAYER_LOCK_DURATION_MS
                                val endStr = timeFmt.format(Date(endMs))
                                val isActiveNow = cfg.prayerAutoLockEnabled && nowMs in entry.triggerMillis until endMs
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isActiveNow) mono.accentBg else mono.pill,
                                    border = if (isActiveNow) null else BorderStroke(1.dp, mono.divider),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = entry.prayer.englishName,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isActiveNow) mono.accentFg else mono.ink,
                                            )
                                            Text(
                                                text = if (isActiveNow) {
                                                    "Restricting now until $endStr"
                                                } else {
                                                    "Locks 15 min: $startStr → $endStr"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isActiveNow) mono.accentFg.copy(alpha = 0.82f) else mono.muted,
                                            )
                                        }
                                        Text(
                                            text = startStr,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = if (isActiveNow) mono.accentFg else mono.ink,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Secret emergency exit code card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = mono.ink, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Secret Emergency Exit Code",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            Text(
                                text = if (cfg.hasCustomCode) {
                                    "Custom 4–6 digit code is saved. Enter it in the lock screen dialer to exit early."
                                } else {
                                    "Default code is 7645. Set your own private 4–6 digit exit code below."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { raw ->
                                codeInput = raw.filter { it.isDigit() }.take(6)
                                codeFeedback = null
                            },
                            placeholder = { Text("New 4–6 digit code") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("phone_restrict_code_input"),
                        )
                        Button(
                            enabled = codeInput.length in 4..6,
                            onClick = {
                                PhoneRestrictionPrefs.setEmergencyCode(context, codeInput)
                                codeInput = ""
                                codeFeedback = "Secret emergency code updated."
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = mono.accentBg,
                                contentColor = mono.accentFg,
                            ),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("phone_restrict_save_code_button"),
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                    codeFeedback?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = mono.ink)
                    }
                }
            }

            HorizontalDivider(color = mono.divider)

            // Quick manual start session
            Text(
                text = "Start Restriction Now",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = mono.ink,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(15, 30, 60).forEach { mins ->
                    val active = durationMinutes == mins
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) mono.accentBg else mono.pill,
                        border = if (active) null else BorderStroke(1.dp, mono.divider),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { durationMinutes = mins },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${mins}m",
                                fontWeight = FontWeight.Bold,
                                color = if (active) mono.accentFg else mono.ink,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val endMs = System.currentTimeMillis() + durationMinutes * 60_000L
                    PhoneRestrictionPrefs.startManualRestriction(context, endMs)
                    SmartControlsService.syncFromPrefs(context)
                    PhoneRestrictionActivity.launch(context)
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = mono.accentBg,
                    contentColor = mono.accentFg,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("phone_restrict_start_now_button"),
            ) {
                Icon(Icons.Rounded.LockClock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Start ${durationMinutes}-Min Restriction", fontWeight = FontWeight.ExtraBold)
            }

            if (cfg.isManualActive()) {
                OutlinedButton(
                    onClick = {
                        PhoneRestrictionPrefs.stopManualRestriction(context)
                        SmartControlsService.syncFromPrefs(context)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, mono.ink),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("End Current Session", color = mono.ink, fontWeight = FontWeight.Bold)
                }
            }

            Text(
                text = "Note: On non-rooted Android devices, the physical power button cannot be disabled. You can still lock the screen, and Restriction Mode re-engages when you return.",
                style = MaterialTheme.typography.labelSmall,
                color = mono.muted,
            )
        }
    }

    showTimeDialog?.let { which ->
        val currentMins = if (which == "start") cfg.scheduleStartMinutes else cfg.scheduleEndMinutes
        var hour by remember(which) { mutableIntStateOf(currentMins / 60) }
        var minute by remember(which) { mutableIntStateOf(currentMins % 60) }
        AlertDialog(
            onDismissRequest = { showTimeDialog = null },
            title = { Text(if (which == "start") "Start Time (From)" else "End Time (To)", fontWeight = FontWeight.Bold) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Hour", style = MaterialTheme.typography.labelSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { hour = (hour + 23) % 24 }) { Text("−", fontSize = 20.sp) }
                            Text(String.format(Locale.US, "%02d", hour), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                            TextButton(onClick = { hour = (hour + 1) % 24 }) { Text("+", fontSize = 20.sp) }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Min", style = MaterialTheme.typography.labelSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { minute = (minute + 55) % 60 }) { Text("−", fontSize = 20.sp) }
                            Text(String.format(Locale.US, "%02d", minute), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                            TextButton(onClick = { minute = (minute + 5) % 60 }) { Text("+", fontSize = 20.sp) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val total = hour * 60 + minute
                        PhoneRestrictionPrefs.update(context) {
                            if (which == "start") it.copy(scheduleStartMinutes = total) else it.copy(scheduleEndMinutes = total)
                        }
                        SmartControlsService.syncFromPrefs(context)
                        showTimeDialog = null
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimeDialog = null }) { Text("Cancel") }
            },
        )
    }
}

private fun formatMinutesOfDay(minutes: Int): String {
    val safe = ((minutes % 1440) + 1440) % 1440
    val h24 = safe / 60
    val m = safe % 60
    val amPm = if (h24 < 12) "AM" else "PM"
    val h12 = when {
        h24 == 0 -> 12
        h24 > 12 -> h24 - 12
        else -> h24
    }
    return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
}

@Composable
private fun RestrictionPermRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    mono: com.example.ui.components.MonoPalette,
    onEnable: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = mono.pill,
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !granted, onClick = onEnable),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = mono.ink,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.muted,
                )
            }
            if (granted) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = mono.accentBg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Granted",
                            tint = mono.accentFg,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Ready",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = mono.accentFg,
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.ink),
                ) {
                    Text(
                        text = "Enable",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}
