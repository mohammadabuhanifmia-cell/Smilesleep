package com.example.smartcontrols

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.delay
import java.util.Locale

class PhoneRestrictionActivity : ComponentActivity() {

    companion object {
        private const val CHANNEL_ID = "phone_restriction_active"
        private const val NOTIF_ID = 9412

        fun launch(context: Context) {
            val intent = Intent(context, PhoneRestrictionActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            runCatching { context.startActivity(intent) }
        }

        fun cancelNotification(context: Context) {
            val nm = context.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.cancel(NOTIF_ID)
        }
    }

    private var pendingVoiceSmsNumber: String = ""

    private val voiceSmsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            .orEmpty()
            .trim()
        val number = pendingVoiceSmsNumber
        pendingVoiceSmsNumber = ""
        val uri = if (number.isBlank()) Uri.parse("smsto:") else Uri.parse("smsto:${Uri.encode(number)}")
        val smsIntent = Intent(Intent.ACTION_SENDTO, uri).apply {
            if (spoken.isNotBlank()) putExtra("sms_body", spoken)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { startActivity(smsIntent) }.onFailure {
            Toast.makeText(this, "Could not open SMS app.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        PhoneRestrictionDndHelper.enableRestrictionDnd(this)
        postOngoingNotification()

        setContent {
            MaterialTheme {
                PhoneRestrictionScreen(
                    context = this,
                    onFinished = {
                        PhoneRestrictionDndHelper.restoreDndIfOwned(this)
                        cancelNotification(this)
                        finish()
                    },
                    onOpenDialCall = { rawNumber ->
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(rawNumber)}")).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        runCatching { startActivity(intent) }
                    },
                    onOpenSms = { rawNumber ->
                        val uri = if (rawNumber.isBlank()) Uri.parse("smsto:") else Uri.parse("smsto:${Uri.encode(rawNumber)}")
                        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        runCatching { startActivity(intent) }
                    },
                    onOpenTalkingSms = { rawNumber ->
                        pendingVoiceSmsNumber = rawNumber
                        val voiceIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your SMS message")
                        }
                        runCatching {
                            voiceSmsLauncher.launch(voiceIntent)
                        }.onFailure {
                            val uri = if (rawNumber.isBlank()) Uri.parse("smsto:") else Uri.parse("smsto:${Uri.encode(rawNumber)}")
                            val fallback = Intent(Intent.ACTION_SENDTO, uri).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            runCatching { startActivity(fallback) }
                        }
                    },
                    onOpenCamera = {
                        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        runCatching { startActivity(intent) }.onFailure {
                            Toast.makeText(this, "Could not open camera.", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
        }
    }

    override fun onDestroy() {
        if (!PhoneRestrictionPrefs.isRestrictionActiveNow(this)) {
            PhoneRestrictionDndHelper.restoreDndIfOwned(this)
            cancelNotification(this)
        }
        super.onDestroy()
    }

    private fun postOngoingNotification() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Phone Restriction Mode",
                NotificationManager.IMPORTANCE_LOW,
            )
            nm.createNotificationChannel(ch)
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            Intent(this, PhoneRestrictionActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Phone Restriction Mode Active")
            .setContentText("Enjoy life without your phone. Tap to return.")
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
        nm.notify(NOTIF_ID, notif)
    }
}

@Composable
private fun PhoneRestrictionScreen(
    context: Context,
    onFinished: () -> Unit,
    onOpenDialCall: (String) -> Unit,
    onOpenSms: (String) -> Unit,
    onOpenTalkingSms: (String) -> Unit,
    onOpenCamera: () -> Unit,
) {
    BackHandler { /* keep restricted until timer finishes or emergency exit code entered */ }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDialer by remember { mutableStateOf(false) }
    var dialedText by remember { mutableStateOf("") }
    var dialerFeedback by remember { mutableStateOf<String?>(null) }

    val (isActive, endMs, reasonLabel) = remember(nowMs) {
        PhoneRestrictionPrefs.activeWindow(context, nowMs)
    }

    LaunchedEffect(Unit) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMs = current
            if (!PhoneRestrictionPrefs.isRestrictionActiveNow(context, current)) {
                PhoneRestrictionDndHelper.restoreDndIfOwned(context)
                onFinished()
                break
            }
            PhoneRestrictionDndHelper.enableRestrictionDnd(context)
            delay(1_000L)
        }
    }

    val remainingSeconds = ((endMs - nowMs).coerceAtLeast(0L) / 1000L)
    val hrs = remainingSeconds / 3600L
    val mins = (remainingSeconds % 3600L) / 60L
    val secs = remainingSeconds % 60L
    val countdownLabel = if (hrs > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("phone_restriction_active_screen"),
    ) {
        // Center calm focus display
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val isPrayerWindow = reasonLabel.contains("Prayer", ignoreCase = true)
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            ) {
                Text(
                    text = if (isPrayerWindow) {
                        "PRAYER RESTRICTION • ${reasonLabel.replace(" Prayer Time", "", ignoreCase = true).uppercase(Locale.US)}"
                    } else {
                        reasonLabel.ifBlank { "Phone Restriction" }.uppercase(Locale.US)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                    ),
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Text(
                text = countdownLabel,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 64.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
            )
            Text(
                text = if (isPrayerWindow) "Time for Salah — your phone is paused for 15 minutes" else "Enjoy life without your phone",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Only Calls, SMS, Talking SMS, and Camera are allowed. Other apps & notifications are paused.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.52f),
                textAlign = TextAlign.Center,
            )
        }

        // Bottom-left Phone / Dialer & Bottom-right Camera
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .clickable {
                        dialerFeedback = null
                        showDialer = true
                    }
                    .testTag("phone_restriction_dialer_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Open emergency dialer",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenCamera)
                    .testTag("phone_restriction_camera_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = "Open camera",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }

        // In-screen monochrome Dialer + Emergency Exit Code overlay
        AnimatedVisibility(
            visible = showDialer,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0A0A).copy(alpha = 0.98f))
                    .padding(horizontal = 24.dp, vertical = 20.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Dialer & Emergency Exit",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        IconButton(onClick = { showDialer = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close dialer", tint = Color.White)
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = dialedText.ifBlank { "Enter number or exit code" },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (dialedText.isBlank()) Color.White.copy(alpha = 0.35f) else Color.White,
                            textAlign = TextAlign.Center,
                        )
                        dialerFeedback?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFCA5A5))
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val rows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("*", "0", "#"),
                        )
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                row.forEach { key ->
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.10f),
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                dialerFeedback = null
                                                val next = (dialedText + key).take(16)
                                                dialedText = next
                                                if (PhoneRestrictionPrefs.verifyEmergencyCode(context, next)) {
                                                    PhoneRestrictionPrefs.emergencyExitNow(context)
                                                    SmartControlsService.syncFromPrefs(context)
                                                    onFinished()
                                                }
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(key, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { onOpenSms(dialedText) },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Sms, contentDescription = "SMS", tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("SMS", color = Color.White, fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    if (PhoneRestrictionPrefs.verifyEmergencyCode(context, dialedText)) {
                                        PhoneRestrictionPrefs.emergencyExitNow(context)
                                        SmartControlsService.syncFromPrefs(context)
                                        onFinished()
                                    } else if (dialedText.isNotBlank()) {
                                        onOpenDialCall(dialedText)
                                    } else {
                                        dialerFeedback = "Enter a phone number or your secret exit code."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0A0A0A)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1.2f).height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "Call", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Call", fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = {
                                    if (dialedText.isNotEmpty()) dialedText = dialedText.dropLast(1)
                                },
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace", tint = Color.White)
                            }
                        }

                        OutlinedButton(
                            onClick = { onOpenTalkingSms(dialedText) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Talking SMS", tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Talking SMS (Speak to Send SMS)", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
