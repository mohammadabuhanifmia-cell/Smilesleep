package com.example.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AdhanReciters
import com.example.data.UserPreferences
import com.example.ui.theme.SmileTheme
import com.example.util.AsrSchool
import com.example.util.FormatUtils
import com.example.util.PermissionStatusSummary
import com.example.util.PrayerCalcMethod
import com.example.util.PrayerCityPreset
import com.example.util.PrayerLocationHelper
import com.example.util.PrayerName
import com.example.util.PrayerTimeCalculator
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerAdhanScreen(
    preferences: UserPreferences,
    permissions: PermissionStatusSummary,
    isDetectingLocation: Boolean,
    previewReciterId: String?,
    cachingReciterId: String?,
    adhanCacheVersion: Int,
    onDetectLocation: (Boolean) -> Unit,
    onSelectCityPreset: (PrayerCityPreset) -> Unit,
    onSetMasterEnabled: (Boolean) -> Unit,
    onTogglePrayerReminder: (PrayerName, Boolean) -> Unit,
    onEnableAllFive: () -> Unit,
    onSetPersistentNotifEnabled: (Boolean) -> Unit = {},
    onSetPreReminderEnabled: (Boolean) -> Unit = {},
    onSetPreReminderMinutes: (Int) -> Unit = {},
    onSetPreReminderLang: (String) -> Unit = {},
    onTestPreReminderVoice: (PrayerName) -> Unit = {},
    onSetCalcMethod: (PrayerCalcMethod) -> Unit,
    onSetAsrSchool: (AsrSchool) -> Unit,
    onSetVibrate: (Boolean) -> Unit,
    onSelectReciter: (String) -> Unit,
    onImportCustomAudio: (Uri) -> Unit,
    onTogglePreviewReciter: (String) -> Unit,
    onTestAdhanAlarm: (PrayerName?) -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestNotifications: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var showCityPicker by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        if (preferences.prayerUseAutoLocation &&
            preferences.prayerCityName.isBlank() &&
            PrayerLocationHelper.hasLocationPermission(context)
        ) {
            onDetectLocation(true)
        }
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result.values.any { it }
        if (granted) {
            onDetectLocation(false)
        } else {
            showCityPicker = true
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportCustomAudio(uri)
        }
    }

    val requestDetectPlace = {
        if (PrayerLocationHelper.hasLocationPermission(context)) {
            onDetectLocation(false)
        } else {
            locationPermLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    val method = remember(preferences.prayerCalcMethodId) {
        PrayerCalcMethod.fromId(preferences.prayerCalcMethodId)
    }
    val asrSchool = remember(preferences.prayerAsrSchoolId) {
        AsrSchool.fromId(preferences.prayerAsrSchoolId)
    }

    val schedule = remember(
        nowMs / 1000L,
        preferences.prayerLatitude,
        preferences.prayerLongitude,
        preferences.prayerCityName,
        method,
        asrSchool,
    ) {
        PrayerTimeCalculator.computeSchedule(
            nowMs = nowMs,
            latitude = preferences.prayerLatitude,
            longitude = preferences.prayerLongitude,
            cityName = preferences.prayerCityName.takeIf { it.isNotBlank() },
            method = method,
            asrSchool = asrSchool,
        )
    }

    val liveClockText = remember(nowMs / 1000L) {
        SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date(nowMs))
    }
    val gregorianDateText = remember(nowMs / 60_000L) {
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date(nowMs))
    }

    val remainingMs = (schedule.nextPrayer.triggerMillis - nowMs).coerceAtLeast(0L)
    val totalWindowMs = (schedule.nextPrayer.triggerMillis - schedule.currentStartedMillis).coerceAtLeast(1L)
    val windowProgress = ((nowMs - schedule.currentStartedMillis).toFloat() / totalWindowMs.toFloat()).coerceIn(0f, 1f)
    val countdownText = remember(remainingMs / 1000L) {
        formatCountdownHms(remainingMs)
    }

    val currentReciterDisplay = remember(
        preferences.prayerReciterId,
        preferences.prayerCustomAudioTitle,
    ) {
        AdhanReciters.displayNameFor(preferences.prayerReciterId, preferences.prayerCustomAudioTitle)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("prayer_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Prayer & Adhan",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Accurate local Salah times & Ajan alarm",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = smile.blueSoft,
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onTestAdhanAlarm(null) }
                        .testTag("prayer_top_test_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Test Adhan",
                            tint = primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Test Adhan",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Illustrated Hero Card: Place + Live Local Time + Gregorian & Hijri Date
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .shadow(
                                elevation = if (smile.isNight) 2.dp else 10.dp,
                                shape = RoundedCornerShape(26.dp),
                                ambientColor = primary.copy(alpha = 0.18f),
                                spotColor = primary.copy(alpha = 0.22f),
                            )
                            .clip(RoundedCornerShape(26.dp)),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_prayer_hero),
                            contentDescription = "Mosque crescent illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x99061630),
                                            Color(0x660B2347),
                                            Color(0xDD07142B),
                                        ),
                                    ),
                                ),
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // Top Row: Detected Place Pill + GPS / City Picker Trigger
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { showCityPicker = true }
                                        .testTag("prayer_location_pill"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = "Current place",
                                            tint = Color(0xFFFFE082),
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = schedule.locationLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Spacer(Modifier.width(8.dp))

                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.20f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable { requestDetectPlace() }
                                        .testTag("prayer_detect_gps_button"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isDetectingLocation) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.MyLocation,
                                                contentDescription = "Detect my GPS location",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Bottom: Live Clock + Gregorian Date + Hijri Date (التاريخ الهجري)
                            Column {
                                Text(
                                    text = liveClockText,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = gregorianDateText,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0x33FFD54F),
                                        border = BorderStroke(1.dp, Color(0x66FFE082)),
                                    ) {
                                        Text(
                                            text = schedule.hijri.formattedArabic,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFFFECB3),
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                    Text(
                                        text = schedule.hijri.formattedEnglish,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Current Prayer + Next Prayer & Live Countdown Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
                        shadowElevation = if (smile.isNight) 0.dp else 4.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = smile.successSoft,
                                    ) {
                                        Text(
                                            text = "NOW • ${schedule.currentPrayer.englishName.uppercase()} (${schedule.currentPrayer.arabicName})",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp,
                                            ),
                                            color = smile.successIcon,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Next: ${schedule.nextPrayer.prayer.englishName} • ${schedule.nextPrayer.prayer.arabicName}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Adhan at ${FormatUtils.formatAlarmTime(schedule.nextPrayer.hour, schedule.nextPrayer.minute)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = smile.blueSoft,
                                    border = BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.End,
                                    ) {
                                        Text(
                                            text = "STARTS IN",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.6.sp,
                                            ),
                                            color = primary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = countdownText,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = primary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { windowProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = primary,
                                trackColor = smile.blueSoft,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${schedule.method.shortName} • ${asrSchool.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = { showCityPicker = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "Change City",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Master Prayer Adhan Reminder Control Card (DEFAULT OFF)
                item {
                    val activeCount = preferences.prayerAdhanEnabledSet.size
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (preferences.prayerMasterEnabled) smile.blueSoft else smile.cardSurface,
                        border = BorderStroke(
                            1.2.dp,
                            if (preferences.prayerMasterEnabled) primary.copy(alpha = 0.40f) else smile.divider,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (preferences.prayerMasterEnabled) primary else smile.mutedPill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (preferences.prayerMasterEnabled) {
                                            Icons.Rounded.NotificationsActive
                                        } else {
                                            Icons.Rounded.NotificationsOff
                                        },
                                        contentDescription = null,
                                        tint = if (preferences.prayerMasterEnabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Prayer Adhan Reminders",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (!preferences.prayerMasterEnabled) {
                                            "Off by default — turn on to choose prayers below"
                                        } else if (activeCount == 0) {
                                            "Active — enable the prayers you want to hear below"
                                        } else {
                                            "$activeCount of 5 prayers armed • $currentReciterDisplay"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = preferences.prayerMasterEnabled,
                                    onCheckedChange = onSetMasterEnabled,
                                    colors = SwitchDefaults.colors(checkedTrackColor = primary),
                                    modifier = Modifier.testTag("prayer_master_switch"),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onEnableAllFive,
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("prayer_enable_all_button"),
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Turn On All 5",
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                                Button(
                                    onClick = { onTestAdhanAlarm(null) },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("prayer_preview_alarm_button"),
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Preview Adhan",
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                            }

                            if (!permissions.exactAlarmGranted || !permissions.notificationsGranted) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = smile.amberSoft,
                                    border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (!permissions.exactAlarmGranted) {
                                                "Allow Exact Alarms so Adhan rings on the exact minute."
                                            } else {
                                                "Allow Notifications so lock-screen Adhan appears."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            onClick = {
                                                if (!permissions.exactAlarmGranted) onRequestExactAlarm()
                                                else onRequestNotifications()
                                            },
                                        ) {
                                            Text("Allow", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3b. Ongoing Prayer Status Bar Card (Muslim Pro style)
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (preferences.prayerPersistentNotifEnabled) primary.copy(alpha = 0.35f) else smile.divider,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (preferences.prayerPersistentNotifEnabled) smile.blueSoft else smile.mutedPill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = if (preferences.prayerPersistentNotifEnabled) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ongoing Prayer Status Bar",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Live current & next prayer card in notifications until you close it",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = preferences.prayerPersistentNotifEnabled,
                                onCheckedChange = onSetPersistentNotifEnabled,
                                colors = SwitchDefaults.colors(checkedTrackColor = primary),
                                modifier = Modifier.testTag("prayer_persistent_notif_switch"),
                            )
                        }
                    }
                }

                // 3c. Pre-Prayer Voice Reminder (TTS) Card
                item {
                    val samplePrayer = schedule.nextPrayer.prayer.takeIf { it.isFard } ?: PrayerName.DHUHR
                    val previewContent = remember(
                        samplePrayer,
                        preferences.prayerPreReminderMinutes,
                        preferences.prayerPreReminderLang,
                        schedule.locationLabel,
                    ) {
                        com.example.alarm.PrayerPreReminderHelper.buildContent(
                            prayer = samplePrayer,
                            minutesBefore = preferences.prayerPreReminderMinutes,
                            preferredLangCode = preferences.prayerPreReminderLang,
                            locationLabel = schedule.locationLabel,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (preferences.prayerPreReminderEnabled) primary.copy(alpha = 0.35f) else smile.divider,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(if (preferences.prayerPreReminderEnabled) smile.blueSoft else smile.mutedPill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VolumeUp,
                                        contentDescription = null,
                                        tint = if (preferences.prayerPreReminderEnabled) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pre-Prayer Voice Reminder",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Spoken alert ${preferences.prayerPreReminderMinutes} min before each prayer",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = preferences.prayerPreReminderEnabled,
                                    onCheckedChange = onSetPreReminderEnabled,
                                    colors = SwitchDefaults.colors(checkedTrackColor = primary),
                                    modifier = Modifier.testTag("prayer_pre_reminder_switch"),
                                )
                            }

                            if (preferences.prayerPreReminderEnabled) {
                                Text(
                                    text = "Remind before prayer",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                                        FilterChip(
                                            selected = preferences.prayerPreReminderMinutes == mins,
                                            onClick = { onSetPreReminderMinutes(mins) },
                                            label = { Text("${mins}m", maxLines = 1, softWrap = false) },
                                        )
                                    }
                                }

                                Text(
                                    text = "Voice language",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    com.example.alarm.PreReminderLanguage.entries.forEach { lang ->
                                        FilterChip(
                                            selected = preferences.prayerPreReminderLang.equals(lang.code, ignoreCase = true),
                                            onClick = { onSetPreReminderLang(lang.code) },
                                            label = { Text(lang.shortLabel, maxLines = 1, softWrap = false) },
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = smile.blueSoft,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = previewContent.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        TextButton(
                                            onClick = { onTestPreReminderVoice(samplePrayer) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.align(Alignment.End),
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Test Voice Alert", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. All 6 Today's Prayer Times + Per-Prayer Adhan Switches
                item {
                    SectionLabel("Today's Prayer Times")
                }

                items(schedule.entries, key = { it.prayer.key }) { entry ->
                    val isCurrent = schedule.currentPrayer == entry.prayer
                    val isNext = schedule.nextPrayer.prayer == entry.prayer
                    val isPrayerArmed = preferences.prayerMasterEnabled &&
                        (entry.prayer.key in preferences.prayerAdhanEnabledSet)

                    PrayerRowCard(
                        entry = entry,
                        isCurrent = isCurrent,
                        isNext = isNext,
                        masterEnabled = preferences.prayerMasterEnabled,
                        prayerEnabled = entry.prayer.key in preferences.prayerAdhanEnabledSet,
                        isArmed = isPrayerArmed,
                        onToggle = { checked -> onTogglePrayerReminder(entry.prayer, checked) },
                        onTestPrayer = { onTestAdhanAlarm(entry.prayer) },
                    )
                }

                // 5. Adhan Reciter (Qari) Selection & Device Upload
                item {
                    Spacer(Modifier.height(4.dp))
                    SectionLabel("Adhan Sound & Qari Reciter")
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Upload Custom Adhan from Phone
                            val hasCustom = preferences.prayerCustomAudioPath.isNotBlank()
                            val customSelected = preferences.prayerReciterId == AdhanReciters.CUSTOM_RECITER_ID && hasCustom
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (customSelected) smile.blueSoft else smile.mutedPill,
                                border = BorderStroke(
                                    1.dp,
                                    if (customSelected) primary else Color.Transparent,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { audioPickerLauncher.launch(arrayOf("audio/*")) }
                                    .testTag("prayer_upload_custom_audio"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(primary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.UploadFile,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (hasCustom) {
                                                "Uploaded: ${preferences.prayerCustomAudioTitle}"
                                            } else {
                                                "Upload Custom Adhan Audio"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Pick any MP3 / M4A / WAV Adhan file from your phone",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (hasCustom) {
                                        val isPreviewingCustom = previewReciterId == AdhanReciters.CUSTOM_RECITER_ID
                                        IconButton(
                                            onClick = {
                                                if (!customSelected) {
                                                    onSelectReciter(AdhanReciters.CUSTOM_RECITER_ID)
                                                }
                                                onTogglePreviewReciter(AdhanReciters.CUSTOM_RECITER_ID)
                                            },
                                        ) {
                                            Icon(
                                                imageVector = if (isPreviewingCustom) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                contentDescription = "Preview uploaded Adhan",
                                                tint = primary,
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = primary,
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = smile.divider)

                            // Built-in Famous Qari Reciters
                            AdhanReciters.builtInReciters.forEach { reciter ->
                                val selected = preferences.prayerReciterId.equals(reciter.id, ignoreCase = true)
                                val isCaching = cachingReciterId == reciter.id
                                val isPlayingPreview = previewReciterId == reciter.id
                                val isOfflineReady = remember(adhanCacheVersion, reciter.id) {
                                    AdhanReciters.isCached(context, reciter.id)
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) smile.blueSoft else Color.Transparent,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) primary.copy(alpha = 0.55f) else smile.divider,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectReciter(reciter.id) }
                                        .testTag("prayer_reciter_${reciter.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) primary else smile.mutedPill),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MusicNote,
                                                contentDescription = null,
                                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = reciter.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${reciter.arabicName} • ${if (isOfflineReady) "Offline ready" else "Tap to save offline"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isOfflineReady) smile.successIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (isCaching) {
                                            CircularProgressIndicator(
                                                modifier = Modifier
                                                    .padding(10.dp)
                                                    .size(20.dp),
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            IconButton(
                                                onClick = { onTogglePreviewReciter(reciter.id) },
                                                modifier = Modifier.testTag("prayer_preview_${reciter.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = if (isPlayingPreview) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                    contentDescription = if (isPlayingPreview) "Stop preview" else "Listen to reciter",
                                                    tint = primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Calculation Method, Asr School & Vibration Settings
                item {
                    SectionLabel("Calculation & Alert Settings")
                }

                item {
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Calculation Method",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PrayerCalcMethod.entries.forEach { m ->
                                    val selected = m == method
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSetCalcMethod(m) },
                                        label = {
                                            Text(
                                                text = m.shortName,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = smile.blueSoft,
                                            selectedLabelColor = primary,
                                        ),
                                    )
                                }
                            }

                            Text(
                                text = "Asr Juristic School",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AsrSchool.entries.forEach { s ->
                                    val selected = s == asrSchool
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSetAsrSchool(s) },
                                        label = {
                                            Text(
                                                text = s.displayName,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = smile.blueSoft,
                                            selectedLabelColor = primary,
                                        ),
                                    )
                                }
                            }

                            HorizontalDivider(color = smile.divider)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Vibration,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Vibrate during Adhan alarm",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    Text(
                                        text = "Gentle vibration alongside your selected Qari audio",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = preferences.prayerVibrate,
                                    onCheckedChange = onSetVibrate,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        PrayerCityPickerSheet(
            currentCity = schedule.locationLabel,
            isDetecting = isDetectingLocation,
            onDetectGps = {
                showCityPicker = false
                requestDetectPlace()
            },
            onSelectCity = { preset ->
                onSelectCityPreset(preset)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false },
        )
    }
}

@Composable
private fun PrayerRowCard(
    entry: com.example.util.PrayerEntry,
    isCurrent: Boolean,
    isNext: Boolean,
    masterEnabled: Boolean,
    prayerEnabled: Boolean,
    isArmed: Boolean,
    onToggle: (Boolean) -> Unit,
    onTestPrayer: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val icon: ImageVector = when (entry.prayer) {
        PrayerName.FAJR -> Icons.Rounded.WbTwilight
        PrayerName.SUNRISE -> Icons.Rounded.WbSunny
        PrayerName.DHUHR -> Icons.Rounded.WbSunny
        PrayerName.ASR -> Icons.Rounded.Schedule
        PrayerName.MAGHRIB -> Icons.Rounded.DarkMode
        PrayerName.ISHA -> Icons.Rounded.NightsStay
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = when {
            isNext -> smile.blueSoft
            isCurrent -> smile.successSoft.copy(alpha = 0.6f)
            else -> smile.cardSurface
        },
        border = BorderStroke(
            width = if (isNext || isCurrent) 1.4.dp else 1.dp,
            color = when {
                isNext -> primary.copy(alpha = 0.55f)
                isCurrent -> smile.successIcon.copy(alpha = 0.45f)
                else -> smile.divider
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_row_${entry.prayer.key}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isNext -> primary
                            isCurrent -> smile.successIcon
                            else -> smile.mutedPill
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isNext || isCurrent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${entry.prayer.englishName} • ${entry.prayer.arabicName}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isNext) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = primary,
                        ) {
                            Text(
                                text = "NEXT",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    } else if (isCurrent) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = smile.successIcon,
                        ) {
                            Text(
                                text = "NOW",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = entry.prayer.rakaatInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = FormatUtils.formatAlarmTime(entry.hour, entry.minute),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (isNext) primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )

            if (entry.prayer.isFard) {
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = prayerEnabled && masterEnabled,
                    enabled = masterEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(checkedTrackColor = primary),
                    modifier = Modifier.testTag("prayer_switch_${entry.prayer.key}"),
                )
            } else {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Info",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrayerCityPickerSheet(
    currentCity: String,
    isDetecting: Boolean,
    onDetectGps: () -> Unit,
    onSelectCity: (PrayerCityPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var search by remember { mutableStateOf("") }
    val filtered = remember(search) {
        if (search.isBlank()) PrayerTimeCalculator.cityPresets
        else PrayerTimeCalculator.cityPresets.filter {
            it.name.contains(search, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = smile.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Prayer Location",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Current: $currentCity",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Button(
                onClick = onDetectGps,
                enabled = !isDetecting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isDetecting) "Detecting place..." else "Auto-Detect My Place (GPS)",
                    maxLines = 1,
                    softWrap = false,
                )
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search city or country") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { it.name }) { preset ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = smile.mutedPill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectCity(preset) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = preset.timeZoneId.replace('_', ' '),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 4.dp),
    )
}

private fun formatCountdownHms(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s)
}
