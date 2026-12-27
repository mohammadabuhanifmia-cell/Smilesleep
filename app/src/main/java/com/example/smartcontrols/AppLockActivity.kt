package com.example.smartcontrols

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import java.io.File

class AppLockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val cfg = AppLockPrefs.load(this)
        val targetPackage = intent?.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        val isTestMode = intent?.getBooleanExtra(EXTRA_TEST_MODE, false) ?: false

        val appLabel = if (targetPackage.isBlank() || isTestMode) {
            "App Lock Preview"
        } else {
            runCatching {
                val ai = packageManager.getApplicationInfo(targetPackage, 0)
                packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault(targetPackage)
        }
        val appIconDrawable: Drawable? = if (targetPackage.isNotBlank() && !isTestMode) {
            runCatching { packageManager.getApplicationIcon(targetPackage) }.getOrNull()
        } else {
            null
        }
        val appIconBitmap = rememberAppIconBitmap(appIconDrawable)

        setContent {
            BackHandler {
                if (isTestMode) finish() else goHomeLauncher()
            }

            AppLockScreenContent(
                config = cfg,
                appLabel = appLabel,
                appIconBitmap = appIconBitmap,
                isTestMode = isTestMode,
                onVerifySecret = { entered ->
                    AppLockPrefs.verifySecret(this, entered)
                },
                onWrongAttempt = {
                    if (cfg.intruderSelfieEnabled) {
                        AppLockCameraHelper.captureSingleFrontPhoto(
                            context = this,
                            saveToIntruders = true,
                        ) { bmp, _ -> bmp?.recycle() }
                    }
                },
                onVerifySecurityAnswer = { answer ->
                    AppLockPrefs.verifySecurityAnswer(this, answer)
                },
                onAttemptFaceUnlock = { callback ->
                    val template = AppLockPrefs.loadFaceTemplate(this)
                    if (template == null) {
                        callback(false, "No face enrolled yet. Enroll in App Lock settings.")
                    } else if (!AppLockCameraHelper.hasCameraPermission(this)) {
                        callback(false, "Camera permission is required for Face Unlock.")
                    } else {
                        AppLockCameraHelper.captureSingleFrontPhoto(
                            context = this,
                            saveToIntruders = false,
                        ) { bmp, _ ->
                            if (bmp == null) {
                                runOnUiThread { callback(false, "Could not capture face. Try again or use passcode.") }
                            } else {
                                val candidate = AppLockCameraHelper.extractFaceSignature(bmp)
                                bmp.recycle()
                                val score = AppLockCameraHelper.compareSignatures(template, candidate)
                                runOnUiThread {
                                    if (score >= 0.72f) {
                                        callback(true, "Face recognized")
                                    } else {
                                        if (cfg.intruderSelfieEnabled) {
                                            AppLockCameraHelper.captureSingleFrontPhoto(
                                                context = this,
                                                saveToIntruders = true,
                                            ) { b, _ -> b?.recycle() }
                                        }
                                        callback(false, "Face did not match. Improve lighting or enter passcode.")
                                    }
                                }
                            }
                        }
                    }
                },
                onUnlocked = {
                    if (!isTestMode && targetPackage.isNotBlank()) {
                        SmartScreenOffAccessibilityService.markAppUnlocked(targetPackage)
                    } else if (isTestMode) {
                        Toast.makeText(this, "Unlocked successfully!", Toast.LENGTH_SHORT).show()
                    }
                    finish()
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                },
                onCancel = {
                    if (isTestMode) finish() else goHomeLauncher()
                },
            )
        }
    }

    private fun rememberAppIconBitmap(drawable: Drawable?) = runCatching {
        drawable?.toBitmap(width = 128, height = 128)?.asImageBitmap()
    }.getOrNull()

    private fun goHomeLauncher() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { startActivity(home) }
        finish()
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        const val EXTRA_TEST_MODE = "extra_test_mode"
    }
}

@Composable
private fun AppLockScreenContent(
    config: AppLockConfig,
    appLabel: String,
    appIconBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    isTestMode: Boolean,
    onVerifySecret: (String) -> Boolean,
    onWrongAttempt: () -> Unit,
    onVerifySecurityAnswer: (String) -> Boolean,
    onAttemptFaceUnlock: ((Boolean, String) -> Unit) -> Unit,
    onUnlocked: () -> Unit,
    onCancel: () -> Unit,
) {
    val view = LocalView.current
    val preset = remember(config.wallpaperId) {
        APP_LOCK_WALLPAPERS.firstOrNull { it.id == config.wallpaperId } ?: APP_LOCK_WALLPAPERS.first()
    }
    val customBitmap = remember(config.wallpaperId, config.customWallpaperPath) {
        if (config.wallpaperId == "custom" && config.customWallpaperPath.isNotBlank()) {
            val f = File(config.customWallpaperPath)
            if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull() else null
        } else null
    }
    val isLight = customBitmap == null && preset.isLightSurface
    val inkPrimary = if (isLight) Color(0xFF0F0F0F) else Color.White
    val inkSecondary = if (isLight) Color(0xFF525252) else Color.White.copy(alpha = 0.76f)
    val buttonSurface = if (isLight) Color(0xFF0F0F0F).copy(alpha = 0.08f) else Color.White.copy(alpha = 0.14f)
    val accentBg = if (isLight) Color(0xFF0F0F0F) else Color.White
    val accentInk = if (isLight) Color.White else Color(0xFF0F0F0F)

    var pinValue by remember { mutableStateOf("") }
    var passwordValue by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var faceChecking by remember { mutableStateOf(false) }
    var faceStatus by remember { mutableStateOf<String?>(null) }

    fun feedback() {
        if (!config.hapticSoundEnabled) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        view.playSoundEffect(SoundEffectConstants.CLICK)
    }

    fun handleAttempt(raw: String) {
        if (onVerifySecret(raw)) {
            errorMessage = null
            onUnlocked()
        } else {
            failedAttempts += 1
            errorMessage = "Incorrect ${config.lockType.label}. Try again ($failedAttempts)."
            pinValue = ""
            passwordValue = ""
            if (config.hapticSoundEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
            onWrongAttempt()
        }
    }

    MaterialTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(preset.startHex), Color(preset.endHex)),
                    ),
                ),
        ) {
            if (customBitmap != null) {
                Image(
                    bitmap = customBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.52f)),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Header: app icon + name
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 18.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = buttonSurface,
                        border = BorderStroke(1.dp, inkPrimary.copy(alpha = 0.14f)),
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (appIconBitmap != null) {
                                Image(
                                    bitmap = appIconBitmap,
                                    contentDescription = "$appLabel icon",
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "App locked",
                                    tint = inkPrimary,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = appLabel,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                        ),
                        color = inkPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (isTestMode) {
                            "Preview mode • Enter your ${config.lockType.label}"
                        } else {
                            "Enter your ${config.lockType.label} to unlock"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = inkSecondary,
                    )
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFEF4444),
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (faceStatus != null) {
                        Text(
                            text = faceStatus.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = inkSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Input area by lock type
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when (config.lockType) {
                        AppLockType.PIN -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                            ) {
                                // PIN display
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.height(40.dp),
                                ) {
                                    if (config.visibilityEnabled) {
                                        Text(
                                            text = pinValue.ifEmpty { "Enter PIN" },
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = if (pinValue.isEmpty()) 0.sp else 6.sp,
                                            ),
                                            color = if (pinValue.isEmpty()) inkSecondary else inkPrimary,
                                        )
                                    } else {
                                        repeat(pinValue.length.coerceAtLeast(4).coerceAtMost(6)) { idx ->
                                            val filled = idx < pinValue.length
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (filled) inkPrimary else inkPrimary.copy(alpha = 0.25f),
                                                    ),
                                            )
                                        }
                                    }
                                }

                                val rows = listOf(
                                    listOf("1", "2", "3"),
                                    listOf("4", "5", "6"),
                                    listOf("7", "8", "9"),
                                    listOf("BACK", "0", "OK"),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    rows.forEach { row ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                        ) {
                                            row.forEach { key ->
                                                Surface(
                                                    shape = CircleShape,
                                                    color = when (key) {
                                                        "OK" -> accentBg
                                                        else -> buttonSurface
                                                    },
                                                    modifier = Modifier
                                                        .size(68.dp)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            feedback()
                                                            when (key) {
                                                                "BACK" -> if (pinValue.isNotEmpty()) {
                                                                    pinValue = pinValue.dropLast(1)
                                                                }
                                                                "OK" -> if (pinValue.length >= 4) {
                                                                    handleAttempt(pinValue)
                                                                } else {
                                                                    errorMessage = "Enter at least 4 digits."
                                                                }
                                                                else -> if (pinValue.length < 6) {
                                                                    pinValue += key
                                                                    errorMessage = null
                                                                }
                                                            }
                                                        }
                                                        .testTag("lock_pin_key_$key"),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        when (key) {
                                                            "BACK" -> Icon(
                                                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                                                contentDescription = "Backspace",
                                                                tint = inkPrimary,
                                                                modifier = Modifier.size(22.dp),
                                                            )
                                                            "OK" -> Text(
                                                                text = "OK",
                                                                style = MaterialTheme.typography.titleMedium.copy(
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                ),
                                                                color = accentInk,
                                                            )
                                                            else -> Text(
                                                                text = key,
                                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                ),
                                                                color = inkPrimary,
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

                        AppLockType.PATTERN -> {
                            AppLockPatternPad(
                                showPath = config.visibilityEnabled,
                                hapticSoundEnabled = config.hapticSoundEnabled,
                                isError = errorMessage != null,
                                accentColor = inkPrimary,
                                idleDotColor = inkPrimary.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .padding(8.dp),
                                onPatternCompleted = { pattern ->
                                    if (pattern.split("-").size < 4) {
                                        errorMessage = "Connect at least 4 dots."
                                    } else {
                                        handleAttempt(pattern)
                                    }
                                },
                            )
                        }

                        AppLockType.PASSWORD -> {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedTextField(
                                    value = passwordValue,
                                    onValueChange = {
                                        passwordValue = it
                                        errorMessage = null
                                    },
                                    label = { Text("Password") },
                                    singleLine = true,
                                    visualTransformation = if (config.visibilityEnabled) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = if (config.visibilityEnabled) {
                                                Icons.Rounded.Visibility
                                            } else {
                                                Icons.Rounded.VisibilityOff
                                            },
                                            contentDescription = if (config.visibilityEnabled) {
                                                "Password visible"
                                            } else {
                                                "Password hidden"
                                            },
                                            tint = inkSecondary,
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (passwordValue.isNotBlank()) handleAttempt(passwordValue)
                                        },
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = inkPrimary,
                                        unfocusedTextColor = inkPrimary,
                                        focusedBorderColor = inkPrimary,
                                        unfocusedBorderColor = inkPrimary.copy(alpha = 0.4f),
                                        focusedLabelColor = inkPrimary,
                                        unfocusedLabelColor = inkSecondary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lock_password_input"),
                                )
                                Button(
                                    onClick = {
                                        feedback()
                                        if (passwordValue.isBlank()) {
                                            errorMessage = "Enter your password."
                                        } else {
                                            handleAttempt(passwordValue)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentBg,
                                        contentColor = accentInk,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("lock_password_unlock_button"),
                                ) {
                                    Text("Unlock", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Bottom actions: Face Unlock, Forgot?, Exit
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("lock_cancel_button"),
                    ) {
                        Text(
                            text = if (isTestMode) "Close" else "Home",
                            color = inkSecondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    if (config.faceUnlockEnabled && config.hasFaceTemplate) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = buttonSurface,
                            border = BorderStroke(1.dp, inkPrimary.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !faceChecking) {
                                    faceChecking = true
                                    faceStatus = "Checking face…"
                                    onAttemptFaceUnlock { ok, msg ->
                                        faceChecking = false
                                        faceStatus = msg
                                        if (ok) onUnlocked()
                                    }
                                }
                                .testTag("lock_face_unlock_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (faceChecking) {
                                    CircularProgressIndicator(
                                        color = inkPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Face,
                                        contentDescription = "Unlock with Face",
                                        tint = inkPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = "Face Unlock",
                                    color = inkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }

                    if (config.hasSecurityQuestion) {
                        TextButton(
                            onClick = { showForgotDialog = true },
                            modifier = Modifier.testTag("lock_forgot_button"),
                        ) {
                            Text(
                                text = "Forgot?",
                                color = inkPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else {
                        Spacer(Modifier.width(64.dp))
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        var answerInput by remember { mutableStateOf("") }
        var recoveryError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Security Recovery",
                    color = Color(0xFF0F0F0F),
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = config.securityQuestion,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF0F0F0F),
                    )
                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = {
                            answerInput = it
                            recoveryError = null
                        },
                        label = { Text("Your answer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (recoveryError != null) {
                        Text(
                            text = recoveryError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFDC2626),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onVerifySecurityAnswer(answerInput)) {
                            showForgotDialog = false
                            onUnlocked()
                        } else {
                            recoveryError = "Incorrect answer. Please try again."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0F0F0F),
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Verify & Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Cancel", color = Color(0xFF606060))
                }
            },
        )
    }
}
