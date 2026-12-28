package com.example.smartcontrols

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.fragment.app.FragmentActivity
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import java.io.File

private enum class FaceScanUiState {
    IDLE,
    SCANNING,
    LOOK_AT_CAMERA,
    RECOGNIZED,
    NOT_RECOGNIZED,
}

class AppLockActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val cfg = AppLockPrefs.load(this)
        val targetPackage = intent?.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        val isTestMode = intent?.getBooleanExtra(EXTRA_TEST_MODE, false) ?: false
        val isVaultMode = intent?.getBooleanExtra(EXTRA_VAULT_MODE, false) ?: false
        val isVaultAppLaunch = intent?.getBooleanExtra(EXTRA_VAULT_APP_LAUNCH, false) ?: false

        if (isVaultMode || isVaultAppLaunch) {
            window.setFlags(
                android.view.WindowManager.LayoutParams.FLAG_SECURE,
                android.view.WindowManager.LayoutParams.FLAG_SECURE,
            )
        }

        val appLabel = when {
            isVaultMode -> "Smart Files Hider Vault"
            isVaultAppLaunch && targetPackage.isNotBlank() -> runCatching {
                val ai = packageManager.getApplicationInfo(targetPackage, 0)
                packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault("Hidden Vault App")
            targetPackage.isBlank() || isTestMode -> "App Lock Preview"
            else -> runCatching {
                val ai = packageManager.getApplicationInfo(targetPackage, 0)
                packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault(targetPackage)
        }
        val appIconDrawable: Drawable? = if (targetPackage.isNotBlank() && !isTestMode && !isVaultMode) {
            runCatching { packageManager.getApplicationIcon(targetPackage) }.getOrNull()
        } else {
            null
        }
        val appIconBitmap = rememberAppIconBitmap(appIconDrawable)

        setContent {
            BackHandler {
                when {
                    isTestMode || isVaultMode -> {
                        if (isVaultMode) setResult(RESULT_CANCELED)
                        finish()
                    }
                    else -> goHomeLauncher()
                }
            }

            AppLockScreenContent(
                config = cfg,
                appLabel = appLabel,
                appIconBitmap = appIconBitmap,
                isTestMode = isTestMode,
                isVaultMode = isVaultMode,
                onVerifySecret = { entered ->
                    AppLockPrefs.verifySecret(this, entered)
                },
                onWrongAttempt = {
                    // ONLY called from handleAttempt() on wrong PIN / Pattern / Password!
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
                onUnlocked = {
                    when {
                        isVaultMode -> {
                            setResult(RESULT_OK)
                        }
                        isVaultAppLaunch && targetPackage.isNotBlank() -> {
                            SmartControlsService.markAppUnlocked(targetPackage)
                            val launch = packageManager.getLaunchIntentForPackage(targetPackage)
                            if (launch != null) {
                                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { startActivity(launch) }
                            }
                        }
                        !isTestMode && targetPackage.isNotBlank() -> {
                            SmartControlsService.markAppUnlocked(targetPackage)
                        }
                        isTestMode -> {
                            Toast.makeText(this, "Unlocked successfully!", Toast.LENGTH_SHORT).show()
                        }
                    }
                    finish()
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                },
                onCancel = {
                    if (isTestMode || isVaultMode) {
                        if (isVaultMode) setResult(RESULT_CANCELED)
                        finish()
                    } else {
                        goHomeLauncher()
                    }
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
        const val EXTRA_VAULT_MODE = "extra_vault_mode"
        const val EXTRA_VAULT_APP_LAUNCH = "extra_vault_app_launch"
    }
}

@Composable
private fun AppLockScreenContent(
    config: AppLockConfig,
    appLabel: String,
    appIconBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    isTestMode: Boolean,
    isVaultMode: Boolean = false,
    onVerifySecret: (String) -> Boolean,
    onWrongAttempt: () -> Unit,
    onVerifySecurityAnswer: (String) -> Boolean,
    onUnlocked: () -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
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

    val defaultWallFile = remember { AppLockPrefs.defaultWallpaperCacheFile(context) }
    val defaultWallBitmap = remember(config.wallpaperId, defaultWallFile.exists()) {
        if (config.wallpaperId == APP_LOCK_DEFAULT_WALLPAPER_ID && defaultWallFile.exists()) {
            runCatching { BitmapFactory.decodeFile(defaultWallFile.absolutePath)?.asImageBitmap() }.getOrNull()
        } else null
    }

    LaunchedEffect(config.wallpaperId) {
        if (config.wallpaperId == APP_LOCK_DEFAULT_WALLPAPER_ID) {
            AppLockPrefs.ensureDefaultWallpaperDownloaded(context)
        }
    }

    val usesImageWallpaper = customBitmap != null ||
        defaultWallBitmap != null ||
        (config.wallpaperId == APP_LOCK_DEFAULT_WALLPAPER_ID)
    val isLight = !usesImageWallpaper && preset.isLightSurface
    val inkPrimary = if (isLight) Color(0xFF0F0F0F) else Color.White
    val inkSecondary = if (isLight) Color(0xFF525252) else Color.White.copy(alpha = 0.80f)
    val buttonSurface = if (isLight) Color(0xFF0F0F0F).copy(alpha = 0.08f) else Color.White.copy(alpha = 0.16f)
    val accentBg = if (isLight) Color(0xFF0F0F0F) else Color.White
    val accentInk = if (isLight) Color.White else Color(0xFF0F0F0F)

    var pinValue by remember { mutableStateOf("") }
    var passwordValue by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var showForgotDialog by remember { mutableStateOf(false) }

    val enrolledTemplates = remember(config.faceTemplateJson) {
        AppLockPrefs.loadFaceTemplates(context)
    }
    val canAutoFaceUnlock = config.faceUnlockEnabled &&
        enrolledTemplates.isNotEmpty() &&
        AppLockCameraHelper.hasCameraPermission(context)

    val inAppFingerprintProfile = remember(config.inAppFingerprintJson) {
        InAppFingerprintProfile.fromJson(config.inAppFingerprintJson)
    }
    val deviceBiometricStatus = remember(context, config.fingerprintMode) {
        if (config.fingerprintMode == AppLockFingerprintMode.DEVICE) {
            DeviceBiometricHelper.getStatus(context)
        } else {
            DeviceBiometricStatus.NO_HARDWARE
        }
    }
    val fingerprintUnlockReady = config.fingerprintUnlockEnabled && (
        (config.fingerprintMode == AppLockFingerprintMode.IN_APP && inAppFingerprintProfile != null) ||
            (config.fingerprintMode == AppLockFingerprintMode.DEVICE && deviceBiometricStatus == DeviceBiometricStatus.READY)
    )

    var faceScanState by remember(canAutoFaceUnlock) {
        mutableStateOf(if (canAutoFaceUnlock) FaceScanUiState.SCANNING else FaceScanUiState.IDLE)
    }
    var faceStatusMessage by remember { mutableStateOf("Face ID") }
    var faceSessionRunId by remember { mutableIntStateOf(0) }
    var unlockedTriggered by remember { mutableStateOf(false) }
    var fillLightActive by remember { mutableStateOf(false) }

    fun launchSystemBiometric() {
        val act = context as? FragmentActivity ?: return
        DeviceBiometricHelper.showDeviceBiometricPrompt(
            activity = act,
            title = "Unlock $appLabel",
            subtitle = "Use your phone fingerprint to unlock",
            onSuccess = {
                unlockedTriggered = true
                if (config.hapticSoundEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
                onUnlocked()
            },
            onError = { msg ->
                errorMessage = msg
            },
        )
    }

    LaunchedEffect(fingerprintUnlockReady, config.fingerprintMode, canAutoFaceUnlock) {
        if (fingerprintUnlockReady &&
            config.fingerprintMode == AppLockFingerprintMode.DEVICE &&
            !canAutoFaceUnlock &&
            !unlockedTriggered
        ) {
            delay(180L)
            launchSystemBiometric()
        }
    }

    // Temporarily brighten screen like Apple Retina Flash when Fill-Light activates in dark rooms
    DisposableEffect(fillLightActive, context) {
        val window = (context as? android.app.Activity)?.window
        val previousBrightness = window?.attributes?.screenBrightness ?: -1f
        if (fillLightActive && window != null) {
            runCatching {
                val attrs = window.attributes
                attrs.screenBrightness = 0.94f
                window.attributes = attrs
            }
        }
        onDispose {
            if (fillLightActive && window != null) {
                runCatching {
                    val attrs = window.attributes
                    attrs.screenBrightness = previousBrightness
                    window.attributes = attrs
                }
            }
        }
    }

    // Automatically run continuous front-camera preview face unlock upon opening lock screen
    DisposableEffect(canAutoFaceUnlock, faceSessionRunId, showForgotDialog) {
        if (!canAutoFaceUnlock || showForgotDialog || unlockedTriggered) {
            fillLightActive = false
            onDispose { }
        } else {
            faceScanState = FaceScanUiState.SCANNING
            faceStatusMessage = "Scanning face…"
            var totalFrames = 0
            var consecutiveMatches = 0
            var ended = false

            lateinit var session: AppLockCameraHelper.LiveFaceCameraSession
            session = AppLockCameraHelper.LiveFaceCameraSession(
                context = context,
                onError = { msg ->
                    if (!ended) {
                        ended = true
                        fillLightActive = false
                        faceScanState = FaceScanUiState.NOT_RECOGNIZED
                        faceStatusMessage = msg
                    }
                },
                onFrame = { _, analysis ->
                    if (ended || unlockedTriggered) return@LiveFaceCameraSession
                    totalFrames += 1

                    // Activate white Fill-Light halo whenever ambient lighting is dim
                    if (analysis.needsFillLight || analysis.isTooDark) {
                        fillLightActive = true
                    } else if (analysis.meanLuma > 92f && fillLightActive) {
                        fillLightActive = false
                    }

                    // Brief AE warmup frames after Fill-Light kicks in
                    if (analysis.meanLuma < 14f && totalFrames <= 5) {
                        faceStatusMessage = "Lighting up face…"
                        return@LiveFaceCameraSession
                    }

                    if (!analysis.faceDetected || analysis.signature == null) {
                        consecutiveMatches = 0
                        if (totalFrames > 4) {
                            faceScanState = FaceScanUiState.LOOK_AT_CAMERA
                            faceStatusMessage = if (analysis.isTooDark || analysis.needsFillLight) {
                                "Fill light on • Look at camera"
                            } else {
                                "Look at camera…"
                            }
                        }
                        if (totalFrames >= 54) {
                            ended = true
                            fillLightActive = false
                            session.stop()
                            faceScanState = FaceScanUiState.NOT_RECOGNIZED
                            faceStatusMessage = "No face found • Tap to retry"
                        }
                        return@LiveFaceCameraSession
                    }

                    val candidates = analysis.shiftedSignatures.ifEmpty { listOf(analysis.signature) }
                    val score = AppLockCameraHelper.compareAnyShifted(enrolledTemplates, candidates)

                    if (score >= 0.62f) {
                        consecutiveMatches += 1
                        if (score >= 0.72f || consecutiveMatches >= 2) {
                            ended = true
                            unlockedTriggered = true
                            fillLightActive = false
                            session.stop()
                            faceScanState = FaceScanUiState.RECOGNIZED
                            faceStatusMessage = "Face Recognized"
                            if (config.hapticSoundEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            }
                        } else {
                            faceScanState = FaceScanUiState.SCANNING
                            faceStatusMessage = "Hold still…"
                        }
                    } else {
                        consecutiveMatches = 0
                        if (totalFrames >= 54) {
                            ended = true
                            fillLightActive = false
                            session.stop()
                            faceScanState = FaceScanUiState.NOT_RECOGNIZED
                            faceStatusMessage = "Not recognized • Enter passcode"
                            // NOTE: Never capture Intruder Selfie on failed Face Unlock!
                            // Intruder Selfie ONLY fires inside handleAttempt() on wrong PIN/Pattern/Password.
                        } else {
                            faceScanState = FaceScanUiState.SCANNING
                            faceStatusMessage = if (fillLightActive) "Fill light on • Matching…" else "Checking face…"
                        }
                    }
                },
            )
            session.start()
            onDispose {
                fillLightActive = false
                session.stop()
            }
        }
    }

    // Smooth celebratory pause after Apple Face ID green checkmark before closing overlay
    LaunchedEffect(faceScanState) {
        if (faceScanState == FaceScanUiState.RECOGNIZED) {
            delay(260L)
            onUnlocked()
        }
    }

    fun restartFaceScan() {
        if (!config.faceUnlockEnabled || enrolledTemplates.isEmpty()) return
        if (!AppLockCameraHelper.hasCameraPermission(context)) {
            faceScanState = FaceScanUiState.NOT_RECOGNIZED
            faceStatusMessage = "Camera permission needed"
            return
        }
        unlockedTriggered = false
        faceScanState = FaceScanUiState.SCANNING
        faceStatusMessage = "Scanning face…"
        faceSessionRunId += 1
    }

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
            when {
                customBitmap != null -> {
                    Image(
                        bitmap = customBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                defaultWallBitmap != null -> {
                    Image(
                        bitmap = defaultWallBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                config.wallpaperId == APP_LOCK_DEFAULT_WALLPAPER_ID -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(APP_LOCK_DEFAULT_WALLPAPER_URL)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            if (usesImageWallpaper) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.48f),
                                    Color.Black.copy(alpha = 0.58f),
                                ),
                            ),
                        ),
                )
            }

            // Automatic soft-white Screen Fill-Light Ring around edges when room lighting is low
            if (fillLightActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.25f),
                                    Color.White.copy(alpha = 0.92f),
                                ),
                            ),
                        )
                        .testTag("app_lock_fill_light_ring"),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Header with Apple Face ID dynamic capsule + app icon + name
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (config.faceUnlockEnabled && enrolledTemplates.isNotEmpty()) {
                        AppleFaceIdCapsule(
                            state = faceScanState,
                            message = faceStatusMessage,
                            onTapRetry = { restartFaceScan() },
                        )
                    } else {
                        Spacer(Modifier.height(6.dp))
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = buttonSurface,
                        border = BorderStroke(1.dp, inkPrimary.copy(alpha = 0.14f)),
                        modifier = Modifier.size(62.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (appIconBitmap != null) {
                                Image(
                                    bitmap = appIconBitmap,
                                    contentDescription = "$appLabel icon",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "App locked",
                                    tint = inkPrimary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = appLabel,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp,
                        ),
                        color = inkPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            isVaultMode -> "Unlock Vault • Enter your ${config.lockType.label}"
                            isTestMode -> "Preview mode • Enter your ${config.lockType.label}"
                            else -> "Enter your ${config.lockType.label} to unlock"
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
                }

                // Input area by lock type (always interactive even while Face ID scans above!)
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
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.height(38.dp),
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

                                val pinKeySize = if (fingerprintUnlockReady) 58.dp else 66.dp
                                val pinRowSpacing = if (fingerprintUnlockReady) 8.dp else 12.dp
                                val rows = listOf(
                                    listOf("1", "2", "3"),
                                    listOf("4", "5", "6"),
                                    listOf("7", "8", "9"),
                                    listOf("BACK", "0", "OK"),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(pinRowSpacing)) {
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
                                                        .size(pinKeySize)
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
                                    .widthIn(max = if (fingerprintUnlockReady) 244.dp else 276.dp)
                                    .padding(6.dp),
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
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentBg,
                                        contentColor = accentInk,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("lock_password_unlock_button"),
                                ) {
                                    Text("Unlock", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                // Middle-bottom transparent Fingerprint pad (positioned cleanly above bottom action bar so it never overlaps any button)
                if (fingerprintUnlockReady) {
                    MiddleBottomTransparentFingerprintPad(
                        mode = config.fingerprintMode,
                        enrolledProfile = inAppFingerprintProfile,
                        isLightSurface = isLight,
                        inkPrimary = inkPrimary,
                        inkSecondary = inkSecondary,
                        hapticEnabled = config.hapticSoundEnabled,
                        onRequestDeviceBiometric = { launchSystemBiometric() },
                        onVerified = {
                            errorMessage = null
                            unlockedTriggered = true
                            onUnlocked()
                        },
                        onMismatch = { msg ->
                            errorMessage = msg
                        },
                    )
                }

                // Bottom actions: Home/Close, Face ID retry, Forgot?
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lock_cancel_button"),
                    ) {
                        Text(
                            text = if (isTestMode || isVaultMode) "Close" else "Home",
                            color = inkSecondary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    if (config.faceUnlockEnabled && enrolledTemplates.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = buttonSurface,
                            border = BorderStroke(1.dp, inkPrimary.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { restartFaceScan() }
                                .testTag("lock_face_unlock_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Face,
                                    contentDescription = "Retry Face ID",
                                    tint = inkPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Face ID",
                                    color = inkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    if (config.hasSecurityQuestion) {
                        TextButton(
                            onClick = { showForgotDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lock_forgot_button"),
                        ) {
                            Text(
                                text = "Forgot?",
                                color = inkPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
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
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Verify & Unlock", maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgotDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Cancel", color = Color(0xFF606060))
                }
            },
        )
    }
}

/**
 * Apple Face ID inspired dynamic pill that sits unobtrusively near the top of the lock screen,
 * animating a live bracket scan beam while verifying the front-camera face descriptor.
 */
@Composable
private fun AppleFaceIdCapsule(
    state: FaceScanUiState,
    message: String,
    onTapRetry: () -> Unit,
) {
    val pillBg by animateColorAsState(
        targetValue = when (state) {
            FaceScanUiState.RECOGNIZED -> Color(0xFF0A2E1A)
            FaceScanUiState.NOT_RECOGNIZED -> Color(0xFF2B1111)
            else -> Color(0xFF0D0D0F).copy(alpha = 0.92f)
        },
        animationSpec = tween(260),
        label = "face_pill_bg",
    )
    val accentColor by animateColorAsState(
        targetValue = when (state) {
            FaceScanUiState.RECOGNIZED -> Color(0xFF22C55E)
            FaceScanUiState.NOT_RECOGNIZED -> Color(0xFFEF4444)
            FaceScanUiState.LOOK_AT_CAMERA -> Color(0xFFFBBF24)
            else -> Color.White
        },
        animationSpec = tween(220),
        label = "face_pill_accent",
    )

    val transition = rememberInfiniteTransition(label = "apple_face_id_scan")
    val sweepFraction by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scan_sweep",
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = pillBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.34f)),
        shadowElevation = 8.dp,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onTapRetry)
            .testTag("apple_face_id_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedContent(
                targetState = state,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                label = "face_pill_icon",
            ) { s ->
                when (s) {
                    FaceScanUiState.RECOGNIZED -> Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Face recognized",
                        tint = Color(0xFF22C55E),
                        modifier = Modifier.size(24.dp),
                    )
                    FaceScanUiState.NOT_RECOGNIZED -> Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Face not recognized",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(24.dp),
                    )
                    else -> AppleFaceBracketCanvas(
                        tint = accentColor,
                        sweepFraction = sweepFraction,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Text(
                text = message,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                ),
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AppleFaceBracketCanvas(
    tint: Color,
    sweepFraction: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 2.dp.toPx()
        val cornerLen = w * 0.28f
        val r = w * 0.16f

        // 4 Apple Face ID corner brackets
        val brackets = Path().apply {
            // Top-left
            moveTo(0f, cornerLen)
            lineTo(0f, r)
            quadraticTo(0f, 0f, r, 0f)
            lineTo(cornerLen, 0f)
            // Top-right
            moveTo(w - cornerLen, 0f)
            lineTo(w - r, 0f)
            quadraticTo(w, 0f, w, r)
            lineTo(w, cornerLen)
            // Bottom-left
            moveTo(0f, h - cornerLen)
            lineTo(0f, h - r)
            quadraticTo(0f, h, r, h)
            lineTo(cornerLen, h)
            // Bottom-right
            moveTo(w - cornerLen, h)
            lineTo(w - r, h)
            quadraticTo(w, h, w, h - r)
            lineTo(w, h - cornerLen)
        }
        drawPath(
            path = brackets,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )

        // Subtle eyes + smile
        val eyeY = h * 0.38f
        drawCircle(color = tint, radius = w * 0.055f, center = Offset(w * 0.36f, eyeY))
        drawCircle(color = tint, radius = w * 0.055f, center = Offset(w * 0.64f, eyeY))
        val smile = Path().apply {
            moveTo(w * 0.36f, h * 0.63f)
            quadraticTo(w * 0.50f, h * 0.76f, w * 0.64f, h * 0.63f)
        }
        drawPath(
            path = smile,
            color = tint,
            style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round),
        )

        // Animated horizontal laser sweep
        val beamY = h * (0.18f + sweepFraction * 0.64f)
        drawRoundRect(
            color = Color(0xFF38BDF8).copy(alpha = 0.85f),
            topLeft = Offset(w * 0.14f, beamY - 1.dp.toPx()),
            size = Size(w * 0.72f, 2.dp.toPx()),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun MiddleBottomTransparentFingerprintPad(
    mode: AppLockFingerprintMode,
    enrolledProfile: InAppFingerprintProfile?,
    isLightSurface: Boolean,
    inkPrimary: Color,
    inkSecondary: Color,
    hapticEnabled: Boolean,
    onRequestDeviceBiometric: () -> Unit,
    onVerified: () -> Unit,
    onMismatch: (String) -> Unit,
) {
    val view = LocalView.current
    var padSize by remember { mutableStateOf(IntSize.Zero) }
    var isHolding by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableFloatStateOf(0f) }
    var verified by remember { mutableStateOf(false) }
    var latestSample by remember { mutableStateOf<FingerTouchSample?>(null) }
    val samples = remember { mutableStateListOf<FingerTouchSample>() }

    LaunchedEffect(isHolding, mode, verified) {
        if (mode != AppLockFingerprintMode.IN_APP || !isHolding || verified) return@LaunchedEffect
        val targetSamples = 12
        while (isHolding && !verified) {
            latestSample?.let { s ->
                samples.add(s)
                val p = (samples.size.toFloat() / targetSamples).coerceIn(0f, 1f)
                scanProgress = p
                if (samples.size in listOf(4, 8)) {
                    if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                if (samples.size >= targetSamples) {
                    isHolding = false
                    val matched = enrolledProfile != null && InAppFingerprintEngine.verifyMatch(enrolledProfile, samples.toList())
                    if (matched) {
                        verified = true
                        scanProgress = 1f
                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        delay(160L)
                        onVerified()
                    } else {
                        samples.clear()
                        scanProgress = 0f
                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        onMismatch("Fingerprint not recognized. Hold steadily or try again.")
                    }
                    break
                }
            }
            delay(55L)
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = scanProgress,
        animationSpec = tween(durationMillis = 100),
        label = "lock_fp_progress",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(vertical = 2.dp),
    ) {
        val padFill = if (isLightSurface) {
            Color(0xFF0F0F0F).copy(alpha = 0.06f)
        } else {
            Color.White.copy(alpha = 0.12f)
        }
        val baseModifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .onSizeChanged { padSize = it }
            .let { mod ->
                if (mode == AppLockFingerprintMode.DEVICE) {
                    mod.clickable {
                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onRequestDeviceBiometric()
                    }
                } else {
                    mod.pointerInteropFilter { event ->
                        if (verified) return@pointerInteropFilter false
                        val w = padSize.width.toFloat().coerceAtLeast(1f)
                        val h = padSize.height.toFloat().coerceAtLeast(1f)
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                if (event.pointerCount > 1) {
                                    isHolding = false
                                    samples.clear()
                                    scanProgress = 0f
                                    return@pointerInteropFilter true
                                }
                                val normDist = InAppFingerprintEngine.isInsideCircle(event.x, event.y, w, h)
                                if (normDist <= 1.08f) {
                                    latestSample = FingerTouchSample(
                                        touchMajor = event.touchMajor,
                                        touchMinor = event.touchMinor,
                                        size = event.size,
                                        pressure = event.pressure,
                                        normDistFromCenter = normDist,
                                    )
                                    if (!isHolding) {
                                        samples.clear()
                                        scanProgress = 0f
                                        isHolding = true
                                    }
                                } else {
                                    isHolding = false
                                    samples.clear()
                                    scanProgress = 0f
                                }
                                true
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                if (!verified && isHolding) {
                                    isHolding = false
                                    samples.clear()
                                    scanProgress = 0f
                                }
                                true
                            }
                            else -> false
                        }
                    }
                }
            }
            .testTag("lock_middle_bottom_fingerprint_button")

        Box(
            modifier = baseModifier,
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 3.dp.toPx()
                drawCircle(
                    color = padFill,
                    radius = (size.minDimension / 2f) - 2.dp.toPx(),
                )
                drawCircle(
                    color = inkPrimary.copy(alpha = if (verified) 0.55f else 0.24f),
                    radius = (size.minDimension / 2f) - 2.dp.toPx(),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
                if (animatedProgress > 0.01f) {
                    drawArc(
                        color = Color(0xFF22C55E),
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                        size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }
            Icon(
                imageVector = if (verified) Icons.Rounded.CheckCircle else Icons.Rounded.Fingerprint,
                contentDescription = "Unlock with Fingerprint",
                tint = if (verified || isHolding) Color(0xFF22C55E) else inkPrimary.copy(alpha = 0.88f),
                modifier = Modifier.size(30.dp),
            )
        }
        Text(
            text = when {
                verified -> "Fingerprint recognized"
                isHolding -> "Scanning…"
                mode == AppLockFingerprintMode.DEVICE -> "Tap Fingerprint"
                else -> "Hold Fingerprint"
            },
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = if (verified || isHolding) Color(0xFF22C55E) else inkSecondary,
            maxLines = 1,
            softWrap = false,
        )
    }
}
