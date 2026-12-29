package com.example.ui.components

import android.Manifest
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.data.WalletCard
import com.example.data.firebase.FirestoreWalletRepository
import com.example.smartcontrols.AppLockCameraHelper
import com.example.smartcontrols.AppLockFaceEnrollDialog
import com.example.smartcontrols.AppLockFingerprintSetupDialog
import com.example.smartcontrols.AppLockPrefs
import com.example.smartcontrols.AppLockSecretSetupDialog
import com.example.smartcontrols.AppLockType
import com.example.smartcontrols.DeviceBiometricHelper
import com.example.smartcontrols.DeviceBiometricStatus
import kotlinx.coroutines.delay

/**
 * Card Security Setup Modal mirroring App Lock UX exactly:
 *  - Set PIN or Password (reuses AppLockSecretSetupDialog)
 *  - Optionally add Faceprint (reuses AppLockFaceEnrollDialog) or Fingerprint (reuses AppLockFingerprintSetupDialog)
 *  - Privacy Policy agreement checkbox
 *  - "Get My Card" button
 */
@Composable
fun CardSecuritySetupOverlay(
    onComplete: (lockType: String, secret: String, faceEnabled: Boolean, fingerprintEnabled: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val mono = rememberMonoPalette()

    var selectedLockType by remember { mutableStateOf(AppLockType.PIN) }
    var configuredSecret by remember { mutableStateOf("") }
    var faceEnabled by remember { mutableStateOf(false) }
    var fingerprintEnabled by remember { mutableStateOf(false) }
    var privacyAccepted by remember { mutableStateOf(false) }

    var showSecretDialog by remember { mutableStateOf(false) }
    var showFaceDialog by remember { mutableStateOf(false) }
    var showFingerprintDialog by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            showFaceDialog = true
        } else {
            errorMsg = "Camera permission is required for Face Unlock setup."
        }
    }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("card_security_setup_overlay"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.pill,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = mono.ink, modifier = Modifier.size(28.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Protect your card",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                )
                Text(
                    text = "Choose a PIN or password to lock your Smilesleep Card, just like App Lock. Optionally add Faceprint or Fingerprint.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = mono.muted,
                )
            }

            // Lock type selector (PIN or Password)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf(AppLockType.PIN to Icons.Rounded.Pin, AppLockType.PASSWORD to Icons.Rounded.Password).forEach { (type, icon) ->
                    val active = selectedLockType == type
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) mono.accentBg else mono.card,
                        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) mono.accentBg else mono.divider),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (selectedLockType != type) {
                                    selectedLockType = type
                                    configuredSecret = ""
                                }
                            }
                            .testTag("card_lock_type_${type.name.lowercase()}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(icon, contentDescription = null, tint = if (active) mono.accentFg else mono.ink, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = type.label,
                                fontWeight = FontWeight.Bold,
                                color = if (active) mono.accentFg else mono.ink,
                            )
                        }
                    }
                }
            }

            // Secret setup tile
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, if (configuredSecret.isNotBlank()) Color(0xFF16A34A) else mono.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showSecretDialog = true }
                    .testTag("card_setup_secret_button"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = if (configuredSecret.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (configuredSecret.isNotBlank()) Color(0xFF16A34A) else mono.ink,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (configuredSecret.isNotBlank()) "${selectedLockType.label} configured" else "Set ${selectedLockType.label}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                        Text(
                            text = if (configuredSecret.isNotBlank()) "Tap to change your card lock secret" else selectedLockType.hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                    Text(
                        text = if (configuredSecret.isNotBlank()) "Done" else "Set",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (configuredSecret.isNotBlank()) Color(0xFF16A34A) else mono.ink,
                    )
                }
            }

            // Optional biometrics (exact same App Lock dialogs)
            Text(
                text = "Optional biometric unlock",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = mono.ink,
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, if (faceEnabled) Color(0xFF16A34A) else mono.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        if (AppLockCameraHelper.hasCameraPermission(context)) {
                            showFaceDialog = true
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                    .testTag("card_setup_face_button"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = if (faceEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Face,
                        contentDescription = null,
                        tint = if (faceEnabled) Color(0xFF16A34A) else mono.ink,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Faceprint", fontWeight = FontWeight.Bold, color = mono.ink)
                        Text(
                            text = if (faceEnabled) "Face unlock ready" else "Scan your face using the front camera",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                    Text(
                        text = if (faceEnabled) "Done" else "Add",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (faceEnabled) Color(0xFF16A34A) else mono.ink,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, if (fingerprintEnabled) Color(0xFF16A34A) else mono.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showFingerprintDialog = true }
                    .testTag("card_setup_fingerprint_button"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = if (fingerprintEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = if (fingerprintEnabled) Color(0xFF16A34A) else mono.ink,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fingerprint", fontWeight = FontWeight.Bold, color = mono.ink)
                        Text(
                            text = if (fingerprintEnabled) "Phone fingerprint ready" else "Use your device fingerprint sensor",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                    Text(
                        text = if (fingerprintEnabled) "Done" else "Add",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (fingerprintEnabled) Color(0xFF16A34A) else mono.ink,
                    )
                }
            }

            // Privacy policy consent
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = mono.pill,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        privacyAccepted = !privacyAccepted
                        errorMsg = null
                    }
                    .testTag("card_privacy_checkbox_row"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = privacyAccepted,
                        onCheckedChange = {
                            privacyAccepted = it
                            errorMsg = null
                        },
                        colors = CheckboxDefaults.colors(checkedColor = mono.accentBg, checkmarkColor = mono.accentFg),
                        modifier = Modifier.testTag("card_privacy_checkbox"),
                    )
                    Text(
                        text = "I agree to the Smilesleep Digital Card Privacy Policy. My lock secret is securely hashed.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = mono.ink,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    when {
                        configuredSecret.isBlank() -> errorMsg = "Please set your ${selectedLockType.label} first."
                        !privacyAccepted -> errorMsg = "Please agree to the Privacy Policy to continue."
                        else -> onComplete(
                            if (selectedLockType == AppLockType.PASSWORD) "password" else "pin",
                            configuredSecret,
                            faceEnabled,
                            fingerprintEnabled,
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("get_my_card_button"),
            ) {
                Text("Get My Card", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Cancel", color = mono.ink, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showSecretDialog) {
        AppLockSecretSetupDialog(
            lockType = selectedLockType,
            showInput = false,
            hapticSoundEnabled = true,
            onDismiss = { showSecretDialog = false },
            onSave = { secret ->
                configuredSecret = secret
                showSecretDialog = false
                errorMsg = null
            },
        )
    }

    if (showFaceDialog) {
        AppLockFaceEnrollDialog(
            onDismiss = { showFaceDialog = false },
            onEnrolled = { templates ->
                AppLockPrefs.saveFaceTemplates(context, templates)
                faceEnabled = true
            },
        )
    }

    if (showFingerprintDialog) {
        AppLockFingerprintSetupDialog(
            isCurrentlyEnabled = fingerprintEnabled,
            onEnableDeviceFingerprint = { fingerprintEnabled = true },
            onDismiss = { showFingerprintDialog = false },
        )
    }
}

/**
 * Full-screen Card Lock / Unlock window matching AppLockActivity's visual polish.
 * Gates entry to the Smilesleep Card Dashboard and optional gift card purchases.
 */
@Composable
fun CardUnlockOverlay(
    walletCard: WalletCard,
    title: String = "Smilesleep Card",
    subtitle: String = "Verify to access your card & balance",
    onUnlocked: () -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isPassword = walletCard.lockType == "password"

    var pinValue by remember { mutableStateOf("") }
    var passwordValue by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val deviceBioReady = remember(context, walletCard.fingerprintEnabled) {
        walletCard.fingerprintEnabled && DeviceBiometricHelper.getStatus(context) == DeviceBiometricStatus.READY
    }

    fun triggerFingerprint() {
        val act = context as? FragmentActivity ?: return
        DeviceBiometricHelper.showDeviceBiometricPrompt(
            activity = act,
            title = "Unlock $title",
            subtitle = "Use your phone fingerprint to unlock",
            onSuccess = {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                onUnlocked()
            },
            onError = { msg -> errorMessage = msg },
        )
    }

    LaunchedEffect(deviceBioReady) {
        if (deviceBioReady) {
            delay(200L)
            triggerFingerprint()
        }
    }

    fun verify(candidate: String) {
        if (FirestoreWalletRepository.verifySecret(walletCard, candidate)) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onUnlocked()
        } else {
            errorMessage = "Incorrect ${if (isPassword) "password" else "PIN"}. Please try again."
            pinValue = ""
            passwordValue = ""
            view.performHapticFeedback(HapticFeedbackConstants.REJECT)
        }
    }

    BackHandler { onCancel() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0F1E), Color(0xFF030712)),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 18.dp)
            .testTag("card_unlock_overlay"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.size(62.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFEF4444),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (isPassword) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = passwordValue,
                        onValueChange = { passwordValue = it; errorMessage = null },
                        label = { Text("Card password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (passwordValue.isNotBlank()) verify(passwordValue) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { verify(passwordValue) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0F0F0F)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                    ) {
                        Text("Unlock", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.widthIn(max = 340.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.height(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(pinValue.length.coerceAtLeast(4).coerceAtMost(6)) { idx ->
                            val filled = idx < pinValue.length
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) Color.White else Color.White.copy(alpha = 0.28f)),
                            )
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
                                        color = if (key == "OK") Color.White else Color.White.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                when (key) {
                                                    "BACK" -> if (pinValue.isNotEmpty()) pinValue = pinValue.dropLast(1)
                                                    "OK" -> if (pinValue.length >= 4) verify(pinValue) else errorMessage = "Enter at least 4 digits."
                                                    else -> if (pinValue.length < 6) {
                                                        pinValue += key
                                                        errorMessage = null
                                                    }
                                                }
                                            }
                                            .testTag("card_pin_key_$key"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            when (key) {
                                                "BACK" -> Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace", tint = Color.White, modifier = Modifier.size(22.dp))
                                                "OK" -> Text("OK", fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F0F0F))
                                                else -> Text(key, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Close", color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold)
                }
                if (deviceBioReady) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { triggerFingerprint() }
                            .testTag("card_unlock_fingerprint_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = "Fingerprint", tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Fingerprint", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
