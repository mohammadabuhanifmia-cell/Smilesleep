package com.example.smartcontrols

import android.graphics.BitmapFactory
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import android.view.MotionEvent
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.KeyboardOptions
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AppLockSecretSetupDialog(
    lockType: AppLockType,
    showInput: Boolean,
    hapticSoundEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var step by remember { mutableIntStateOf(1) } // 1 = enter, 2 = confirm
    var firstEntry by remember { mutableStateOf("") }
    var inputValue by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun submitValue(candidate: String) {
        val clean = candidate.trim()
        val invalidReason = when (lockType) {
            AppLockType.PIN -> when {
                clean.length !in 4..6 || !clean.all { it.isDigit() } -> "Enter a 4 to 6 digit numeric PIN."
                else -> null
            }
            AppLockType.PATTERN -> when {
                clean.split("-").size < 4 -> "Connect at least 4 dots."
                else -> null
            }
            AppLockType.PASSWORD -> when {
                clean.length < 4 -> "Password must be at least 4 characters."
                else -> null
            }
        }
        if (invalidReason != null) {
            errorMsg = invalidReason
            return
        }
        if (step == 1) {
            firstEntry = clean
            inputValue = ""
            errorMsg = null
            step = 2
        } else {
            if (clean == firstEntry) {
                onSave(clean)
            } else {
                errorMsg = "Entries do not match. Please try again."
                inputValue = ""
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = if (step == 1) "Set ${lockType.label}" else "Confirm ${lockType.label}",
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F0F0F),
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (step == 1) lockType.hint else "Repeat your ${lockType.label} to confirm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF606060),
                )
                if (lockType == AppLockType.PATTERN) {
                    AppLockPatternPad(
                        showPath = showInput,
                        hapticSoundEnabled = hapticSoundEnabled,
                        isError = errorMsg != null,
                        accentColor = Color(0xFF0F0F0F),
                        idleDotColor = Color(0xFFBDBDBD),
                        modifier = Modifier.size(230.dp),
                        onPatternCompleted = { submitValue(it) },
                    )
                } else {
                    OutlinedTextField(
                        value = inputValue,
                        onValueChange = { raw ->
                            val filtered = if (lockType == AppLockType.PIN) {
                                raw.filter { it.isDigit() }.take(6)
                            } else raw
                            inputValue = filtered
                            errorMsg = null
                        },
                        label = { Text(if (step == 1) "Enter ${lockType.label}" else "Confirm ${lockType.label}") },
                        singleLine = true,
                        visualTransformation = if (showInput) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (lockType == AppLockType.PIN) KeyboardType.NumberPassword else KeyboardType.Password,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFDC2626),
                    )
                }
            }
        },
        confirmButton = {
            if (lockType != AppLockType.PATTERN) {
                Button(
                    onClick = { submitValue(inputValue) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0F0F0F),
                        contentColor = Color.White,
                    ),
                ) {
                    Text(if (step == 1) "Next" else "Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (step == 2) {
                    step = 1
                    inputValue = ""
                    errorMsg = null
                } else {
                    onDismiss()
                }
            }) {
                Text(if (step == 2) "Back" else "Cancel", color = Color(0xFF606060))
            }
        },
    )
}

@Composable
fun AppLockSecurityQuestionDialog(
    initialQuestion: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var question by remember { mutableStateOf(initialQuestion) }
    var answer by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text("Security Question", fontWeight = FontWeight.Bold, color = Color(0xFF0F0F0F))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Used to recover your locked apps if you ever forget your PIN, pattern, or password.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF606060),
                )
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it; errorMsg = null },
                    label = { Text("Your question (e.g. Favorite city?)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it; errorMsg = null },
                    label = { Text("Secret answer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.labelSmall, color = Color(0xFFDC2626))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (question.trim().length < 4 || answer.trim().length < 2) {
                        errorMsg = "Enter a valid question and answer."
                    } else {
                        onSave(question.trim(), answer.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0F0F0F),
                    contentColor = Color.White,
                ),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF606060))
            }
        },
    )
}

@Composable
fun AppLockFaceEnrollDialog(
    onDismiss: () -> Unit,
    onEnrolled: (List<FloatArray>) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current

    var livePreviewBmp by remember { mutableStateOf<ImageBitmap?>(null) }
    var lastAnalysis by remember { mutableStateOf(FaceFrameAnalysis()) }
    var scanProgress by remember { mutableFloatStateOf(0f) }
    var enrolledCompleted by remember { mutableStateOf(false) }
    var enrolledSnapshotBmp by remember { mutableStateOf<ImageBitmap?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var sessionRestartKey by remember { mutableIntStateOf(0) }
    val collectedSamples = remember { mutableStateListOf<FloatArray>() }
    val fillLightActive = !enrolledCompleted && (lastAnalysis.needsFillLight || lastAnalysis.isTooDark)

    // Gently boost display brightness while enrolling in a dim room so the face is illuminated cleanly
    DisposableEffect(fillLightActive, context) {
        val window = (context as? android.app.Activity)?.window
        val prevBrightness = window?.attributes?.screenBrightness ?: -1f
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
                    attrs.screenBrightness = prevBrightness
                    window.attributes = attrs
                }
            }
        }
    }

    DisposableEffect(sessionRestartKey, enrolledCompleted) {
        if (enrolledCompleted) {
            onDispose { }
        } else {
            val session = AppLockCameraHelper.LiveFaceCameraSession(
                context = context,
                onError = { err -> cameraError = err },
                onFrame = { bmp, analysis ->
                    cameraError = null
                    livePreviewBmp = bmp.asImageBitmap()
                    lastAnalysis = analysis

                    if (enrolledCompleted) return@LiveFaceCameraSession

                    if (analysis.faceDetected && !analysis.isTooDark && analysis.signature != null) {
                        val nextProgress = (scanProgress + 0.13f).coerceAtMost(1f)
                        scanProgress = nextProgress
                        val targetCount = when {
                            nextProgress >= 0.95f -> 5
                            nextProgress >= 0.74f -> 4
                            nextProgress >= 0.54f -> 3
                            nextProgress >= 0.34f -> 2
                            nextProgress >= 0.12f -> 1
                            else -> 0
                        }
                        if (collectedSamples.size < targetCount) {
                            collectedSamples.add(analysis.signature)
                        }

                        if (nextProgress >= 1f) {
                            enrolledCompleted = true
                            enrolledSnapshotBmp = bmp.asImageBitmap()
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onEnrolled(collectedSamples.toList().ifEmpty { listOf(analysis.signature) })
                        }
                    } else {
                        scanProgress = (scanProgress - 0.045f).coerceAtLeast(0f)
                        if (scanProgress < 0.08f) {
                            collectedSamples.clear()
                        }
                    }
                },
            )
            session.start()
            onDispose { session.stop() }
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = if (enrolledCompleted) 1f else scanProgress,
        animationSpec = tween(durationMillis = 120),
        label = "face_enroll_progress",
    )
    val tracerColor by animateColorAsState(
        targetValue = when {
            enrolledCompleted -> Color(0xFF16A34A)
            lastAnalysis.faceDetected && !lastAnalysis.isTooDark -> Color(0xFF22C55E)
            else -> Color(0xFFEF4444)
        },
        animationSpec = tween(durationMillis = 200),
        label = "face_tracer_color",
    )

    val statusText = when {
        cameraError != null -> cameraError.orEmpty()
        enrolledCompleted -> "1 face recognized! Auto-captured and saved."
        livePreviewBmp == null -> "Opening front camera…"
        lastAnalysis.isTooDark -> "Fill light ring active — keep looking at the camera."
        fillLightActive && !lastAnalysis.faceDetected -> "Bright ring light on — center your face inside the circle."
        !lastAnalysis.faceDetected -> "No face recognized — center your face inside the circle."
        animatedProgress < 0.5f -> "Face detected — hold steady while the green ring fills…"
        else -> "Almost there — capturing your face automatically…"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (fillLightActive) Color(0xFFFFFFFF) else Color.White,
        title = {
            Text("Smart Face Unlock Setup", fontWeight = FontWeight.Bold, color = Color(0xFF0F0F0F))
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier.size(240.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Glowing white Fill-Light Ring when ambient lighting is low
                    if (fillLightActive) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(14.dp, Color.White),
                            shadowElevation = 12.dp,
                            modifier = Modifier
                                .size(240.dp)
                                .testTag("face_enroll_fill_light_ring"),
                        ) {}
                    }

                    // Animated red / green circular ring tracer
                    Canvas(modifier = Modifier.size(220.dp)) {
                        val strokePx = 6.dp.toPx()
                        drawCircle(
                            color = Color(0xFFE5E7EB),
                            style = Stroke(width = strokePx),
                        )
                        if (enrolledCompleted || (lastAnalysis.faceDetected && !lastAnalysis.isTooDark)) {
                            drawArc(
                                color = tracerColor,
                                startAngle = -90f,
                                sweepAngle = (360f * animatedProgress).coerceAtLeast(22f),
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        } else {
                            drawCircle(
                                color = Color(0xFFEF4444),
                                style = Stroke(width = strokePx),
                            )
                        }
                    }

                    // Circular live front camera viewfinder
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF141414)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val shownBmp = if (enrolledCompleted) enrolledSnapshotBmp ?: livePreviewBmp else livePreviewBmp
                        if (shownBmp != null) {
                            Image(
                                bitmap = shownBmp,
                                contentDescription = "Live front camera face preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else if (cameraError == null) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(32.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Face,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(64.dp),
                            )
                        }

                        if (enrolledCompleted) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF16A34A).copy(alpha = 0.18f)),
                            )
                        }
                    }
                }

                // Live status badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        enrolledCompleted -> Color(0xFFE6F4EA)
                        lastAnalysis.faceDetected && !lastAnalysis.isTooDark -> Color(0xFFE6F4EA)
                        else -> Color(0xFFFEE2E2)
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (enrolledCompleted || (lastAnalysis.faceDetected && !lastAnalysis.isTooDark)) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.Face
                            },
                            contentDescription = null,
                            tint = tracerColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = when {
                                enrolledCompleted -> "1 face recognized"
                                lastAnalysis.faceDetected && !lastAnalysis.isTooDark -> {
                                    "Capturing ${(animatedProgress * 100).toInt().coerceIn(5, 100)}%"
                                }
                                else -> "No face recognized"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = tracerColor,
                            maxLines = 1,
                        )
                    }
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = Color(0xFF525252),
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = {
            if (enrolledCompleted) {
                Button(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0F0F0F),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("face_enroll_done_button"),
                ) {
                    Text("Done", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    enabled = lastAnalysis.faceDetected && !lastAnalysis.isTooDark && lastAnalysis.signature != null,
                    onClick = {
                        val sig = lastAnalysis.signature ?: return@Button
                        val samples = (collectedSamples.toList() + listOf(sig)).distinct().take(3)
                        enrolledCompleted = true
                        enrolledSnapshotBmp = livePreviewBmp
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        onEnrolled(samples)
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0F0F0F),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("face_enroll_capture_button"),
                ) {
                    Text("Capture Face", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (enrolledCompleted) {
                TextButton(
                    onClick = {
                        collectedSamples.clear()
                        scanProgress = 0f
                        enrolledSnapshotBmp = null
                        enrolledCompleted = false
                        sessionRestartKey += 1
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF0F0F0F))
                    Spacer(Modifier.width(4.dp))
                    Text("Retake", color = Color(0xFF0F0F0F), fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Close", color = Color(0xFF606060), maxLines = 1)
                }
            }
        },
    )
}

@Composable
fun IntruderPhotosDialog(
    photos: List<IntruderPhotoItem>,
    onDelete: (File) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val gridFormatter = remember { SimpleDateFormat("MMM d, h:mm:ss a", Locale.US) }
    val fullFormatter = remember { SimpleDateFormat("EEE, MMM d, yyyy • h:mm:ss a", Locale.US) }
    var viewingIndex by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Intruder Photos (${photos.size})", fontWeight = FontWeight.Bold, color = Color(0xFF0F0F0F))
                if (photos.isNotEmpty()) {
                    Text(
                        text = "Tap any photo to open full-screen & zoom",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF606060),
                    )
                }
            }
        },
        text = {
            if (photos.isEmpty()) {
                Text(
                    text = "No failed unlock attempts recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF606060),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                ) {
                    itemsIndexed(photos, key = { _, item -> item.file.absolutePath }) { index, item ->
                        val bmp = remember(item.file.absolutePath) {
                            runCatching { BitmapFactory.decodeFile(item.file.absolutePath)?.asImageBitmap() }.getOrNull()
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF4F4F4),
                            border = BorderStroke(1.dp, Color(0xFFE5E5E5)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewingIndex = index }
                                .testTag("intruder_photo_card_$index"),
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(116.dp)
                                        .background(Color(0xFF1A1A1A)),
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "Intruder selfie captured ${gridFormatter.format(Date(item.timestampMs))}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ZoomIn,
                                            contentDescription = "Zoom photo",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .padding(4.dp)
                                                .size(14.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDelete(item.file) },
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    ) {
                                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.6f)) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Delete photo",
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .padding(4.dp)
                                                    .size(16.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = gridFormatter.format(Date(item.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color(0xFF404040),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(6.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (photos.isNotEmpty()) {
                OutlinedButton(
                    onClick = onClearAll,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Clear All", color = Color(0xFFDC2626), maxLines = 1, softWrap = false)
                }
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0F0F0F),
                    contentColor = Color.White,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Done", maxLines = 1, softWrap = false)
            }
        },
    )

    val activeIndex = viewingIndex?.takeIf { it in photos.indices }
    if (activeIndex != null) {
        val activeItem = photos[activeIndex]
        val fullBmp = remember(activeItem.file.absolutePath) {
            runCatching { BitmapFactory.decodeFile(activeItem.file.absolutePath)?.asImageBitmap() }.getOrNull()
        }
        var scale by remember(activeItem.file.absolutePath) { mutableFloatStateOf(1f) }
        var offset by remember(activeItem.file.absolutePath) { mutableStateOf(Offset.Zero) }

        Dialog(
            onDismissRequest = { viewingIndex = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activeItem.file.absolutePath) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = newScale
                                if (newScale > 1f) {
                                    offset += pan
                                } else {
                                    offset = Offset.Zero
                                }
                            }
                        }
                        .pointerInput(activeItem.file.absolutePath) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.5f
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (fullBmp != null) {
                        Image(
                            bitmap = fullBmp,
                            contentDescription = "Full-screen intruder photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y,
                                ),
                        )
                    } else {
                        Text("Could not load photo", color = Color.White.copy(alpha = 0.7f))
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Top overlay header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { viewingIndex = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close viewer", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Intruder ${activeIndex + 1} of ${photos.size}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = fullFormatter.format(Date(activeItem.timestampMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextListSize = photos.size - 1
                                onDelete(activeItem.file)
                                viewingIndex = when {
                                    nextListSize <= 0 -> null
                                    activeIndex >= nextListSize -> nextListSize - 1
                                    else -> activeIndex
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete intruder photo", tint = Color(0xFFEF4444))
                        }
                    }

                    // Bottom controls for multi-photo stepping + zoom hint
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            enabled = activeIndex > 0,
                            onClick = { viewingIndex = (activeIndex - 1).coerceAtLeast(0) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = Color.White)
                            Text("Prev", color = Color.White)
                        }

                        Text(
                            text = if (scale > 1.05f) "${String.format(Locale.US, "%.1f", scale)}x zoom" else "Pinch or double-tap to zoom",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )

                        OutlinedButton(
                            enabled = activeIndex < photos.lastIndex,
                            onClick = { viewingIndex = (activeIndex + 1).coerceAtMost(photos.lastIndex) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Next", color = Color.White)
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppLockFingerprintSetupDialog(
    initialMode: AppLockFingerprintMode,
    hasInAppFingerprint: Boolean,
    onSaveInAppFingerprint: (InAppFingerprintProfile) -> Unit,
    onEnableDeviceFingerprint: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedMode by remember(initialMode) { mutableStateOf(initialMode) }
    var deviceStatus by remember { mutableStateOf(DeviceBiometricHelper.getStatus(context)) }
    var deviceVerified by remember { mutableStateOf(false) }

    // In-App finger capture states
    var sensorBoxSize by remember { mutableStateOf(IntSize.Zero) }
    var isHoldingFinger by remember { mutableStateOf(false) }
    var latestSample by remember { mutableStateOf<FingerTouchSample?>(null) }
    val collectedSamples = remember { mutableStateListOf<FingerTouchSample>() }
    var scanProgress by remember { mutableFloatStateOf(if (hasInAppFingerprint && initialMode == AppLockFingerprintMode.IN_APP) 1f else 0f) }
    var capturedCompleted by remember { mutableStateOf(hasInAppFingerprint && initialMode == AppLockFingerprintMode.IN_APP) }
    var promptHint by remember {
        mutableStateOf(
            if (hasInAppFingerprint && initialMode == AppLockFingerprintMode.IN_APP) {
                "1 fingerprint recognized"
            } else {
                "Place your finger inside the box and hold steadily"
            },
        )
    }

    DisposableEffect(context, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                deviceStatus = DeviceBiometricHelper.getStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    androidx.compose.runtime.LaunchedEffect(isHoldingFinger, capturedCompleted, selectedMode) {
        if (selectedMode != AppLockFingerprintMode.IN_APP || !isHoldingFinger || capturedCompleted) return@LaunchedEffect
        val targetSamples = 22
        while (isHoldingFinger && !capturedCompleted) {
            latestSample?.let { s ->
                collectedSamples.add(s)
                val p = (collectedSamples.size.toFloat() / targetSamples).coerceIn(0f, 1f)
                scanProgress = p
                if (collectedSamples.size in listOf(6, 12, 18)) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                if (collectedSamples.size >= targetSamples) {
                    val profile = InAppFingerprintEngine.buildProfile(collectedSamples.toList())
                    if (profile != null) {
                        capturedCompleted = true
                        isHoldingFinger = false
                        scanProgress = 1f
                        promptHint = "1 fingerprint recognized"
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        onSaveInAppFingerprint(profile)
                    } else {
                        collectedSamples.clear()
                        scanProgress = 0f
                        isHoldingFinger = false
                        promptHint = "Could not read finger steadily — try again"
                    }
                    break
                }
            }
            delay(58L)
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = scanProgress,
        animationSpec = tween(durationMillis = 120),
        label = "fp_enroll_progress",
    )
    val ringColor by animateColorAsState(
        targetValue = when {
            capturedCompleted -> Color(0xFF16A34A)
            isHoldingFinger -> Color(0xFF22C55E)
            else -> Color(0xFFD4D4D4)
        },
        animationSpec = tween(180),
        label = "fp_ring_color",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = Color(0xFF0F0F0F),
                    modifier = Modifier.size(26.dp),
                )
                Column {
                    Text(
                        text = "Fingerprint Unlock",
                        color = Color(0xFF0F0F0F),
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "In-app scanner for any phone or device sensor",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF606060),
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Mode selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val inAppSelected = selectedMode == AppLockFingerprintMode.IN_APP
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (inAppSelected) Color(0xFF0F0F0F) else Color(0xFFF3F3F3),
                        border = BorderStroke(1.dp, if (inAppSelected) Color(0xFF0F0F0F) else Color(0xFFE5E5E5)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedMode = AppLockFingerprintMode.IN_APP }
                            .testTag("fp_mode_in_app_tab"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "In-App Scanner",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (inAppSelected) Color.White else Color(0xFF0F0F0F),
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = "Works on all phones",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (inAppSelected) Color.White.copy(alpha = 0.78f) else Color(0xFF606060),
                                maxLines = 1,
                            )
                        }
                    }

                    val deviceSelected = selectedMode == AppLockFingerprintMode.DEVICE
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (deviceSelected) Color(0xFF0F0F0F) else Color(0xFFF3F3F3),
                        border = BorderStroke(1.dp, if (deviceSelected) Color(0xFF0F0F0F) else Color(0xFFE5E5E5)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedMode = AppLockFingerprintMode.DEVICE }
                            .testTag("fp_mode_device_tab"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "Phone Sensor",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (deviceSelected) Color.White else Color(0xFF0F0F0F),
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = "System biometrics",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (deviceSelected) Color.White.copy(alpha = 0.78f) else Color(0xFF606060),
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (selectedMode == AppLockFingerprintMode.IN_APP) {
                    // Outlined box for placing user's finger with circular green scan progress
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFF7F7F8),
                        border = BorderStroke(
                            1.5.dp,
                            when {
                                capturedCompleted -> Color(0xFF16A34A)
                                isHoldingFinger -> Color(0xFF22C55E)
                                else -> Color(0xFFD4D4D4)
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .onSizeChanged { sensorBoxSize = it }
                            .pointerInteropFilter { event ->
                                if (capturedCompleted) return@pointerInteropFilter false
                                val w = sensorBoxSize.width.toFloat().coerceAtLeast(1f)
                                val h = sensorBoxSize.height.toFloat().coerceAtLeast(1f)
                                when (event.actionMasked) {
                                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                        if (event.pointerCount > 1) {
                                            isHoldingFinger = false
                                            collectedSamples.clear()
                                            scanProgress = 0f
                                            promptHint = "Use only one finger inside the box"
                                            return@pointerInteropFilter true
                                        }
                                        val normDist = InAppFingerprintEngine.isInsideCircle(event.x, event.y, w, h)
                                        if (normDist <= 0.96f) {
                                            latestSample = FingerTouchSample(
                                                touchMajor = event.touchMajor,
                                                touchMinor = event.touchMinor,
                                                size = event.size,
                                                pressure = event.pressure,
                                                normDistFromCenter = normDist,
                                            )
                                            if (!isHoldingFinger) {
                                                collectedSamples.clear()
                                                scanProgress = 0f
                                                isHoldingFinger = true
                                                promptHint = "Scanning fingerprint… hold steady"
                                            }
                                        } else {
                                            isHoldingFinger = false
                                            collectedSamples.clear()
                                            scanProgress = 0f
                                            promptHint = "Center your finger inside the circle"
                                        }
                                        true
                                    }
                                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                        if (!capturedCompleted && isHoldingFinger) {
                                            isHoldingFinger = false
                                            collectedSamples.clear()
                                            scanProgress = 0f
                                            promptHint = "Hold until the green circle reaches 100%"
                                        }
                                        true
                                    }
                                    else -> false
                                }
                            }
                            .testTag("in_app_fingerprint_capture_box"),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier.size(134.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokePx = 6.dp.toPx()
                                    drawArc(
                                        color = Color(0xFFE5E7EB),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                    )
                                    if (animatedProgress > 0.01f) {
                                        drawArc(
                                            color = ringColor,
                                            startAngle = -90f,
                                            sweepAngle = animatedProgress * 360f,
                                            useCenter = false,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (capturedCompleted) Color(0xFFE6F4EA) else Color.White,
                                    border = BorderStroke(1.dp, ringColor.copy(alpha = 0.4f)),
                                    modifier = Modifier.size(102.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (capturedCompleted) {
                                                Icons.Rounded.CheckCircle
                                            } else {
                                                Icons.Rounded.Fingerprint
                                            },
                                            contentDescription = "Fingerprint capture area",
                                            tint = if (capturedCompleted) Color(0xFF16A34A) else if (isHoldingFinger) Color(0xFF16A34A) else Color(0xFF0F0F0F),
                                            modifier = Modifier.size(54.dp),
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "${(animatedProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (capturedCompleted || isHoldingFinger) Color(0xFF0F7B3F) else Color(0xFF606060),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp),
                            )
                        }
                    }

                    if (capturedCompleted) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFE6F4EA),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF0F7B3F),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "1 fingerprint recognized",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF0F7B3F),
                                )
                            }
                        }
                    } else {
                        Text(
                            text = promptHint,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFF404040),
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    // Phone System Sensor tab
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF7F7F8),
                        border = BorderStroke(1.dp, Color(0xFFE5E5E5)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = Color(0xFF0F0F0F),
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = when (deviceStatus) {
                                    DeviceBiometricStatus.READY ->
                                        if (deviceVerified) {
                                            "Phone fingerprint verified and active!"
                                        } else {
                                            "Your phone has a hardware fingerprint sensor with enrolled fingerprints ready."
                                        }
                                    DeviceBiometricStatus.NOT_ENROLLED ->
                                        "This phone has biometric hardware, but no fingerprint is enrolled in Android Settings yet."
                                    DeviceBiometricStatus.NO_HARDWARE ->
                                        "No hardware fingerprint sensor was detected on this phone. Use the In-App Scanner instead — it works on every device!"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                color = Color(0xFF404040),
                                textAlign = TextAlign.Center,
                            )

                            when (deviceStatus) {
                                DeviceBiometricStatus.READY -> {
                                    Button(
                                        onClick = {
                                            val act = context as? FragmentActivity
                                            if (act != null) {
                                                DeviceBiometricHelper.showDeviceBiometricPrompt(
                                                    activity = act,
                                                    title = "Verify Phone Fingerprint",
                                                    subtitle = "Confirm your device fingerprint for Smilesleep App Lock",
                                                    onSuccess = {
                                                        deviceVerified = true
                                                        onEnableDeviceFingerprint()
                                                    },
                                                    onError = { msg ->
                                                        deviceVerified = false
                                                        promptHint = msg
                                                    },
                                                )
                                            } else {
                                                deviceVerified = true
                                                onEnableDeviceFingerprint()
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF0F0F0F),
                                            contentColor = Color.White,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("fp_device_verify_button"),
                                    ) {
                                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (deviceVerified) "Phone Fingerprint Active" else "Verify & Use Phone Sensor",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                DeviceBiometricStatus.NOT_ENROLLED -> {
                                    Button(
                                        onClick = {
                                            DeviceBiometricHelper.openDeviceFingerprintSettings(context)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF0F0F0F),
                                            contentColor = Color.White,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("fp_open_device_settings_button"),
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Add in Phone Settings",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                DeviceBiometricStatus.NO_HARDWARE -> {
                                    Button(
                                        onClick = { selectedMode = AppLockFingerprintMode.IN_APP },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF0F0F0F),
                                            contentColor = Color.White,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp),
                                    ) {
                                        Text("Use In-App Scanner", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0F0F0F),
                    contentColor = Color.White,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = if (capturedCompleted || deviceVerified) "Done" else "Close",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        },
        dismissButton = {
            if (selectedMode == AppLockFingerprintMode.IN_APP && capturedCompleted) {
                TextButton(
                    onClick = {
                        collectedSamples.clear()
                        latestSample = null
                        isHoldingFinger = false
                        scanProgress = 0f
                        capturedCompleted = false
                        promptHint = "Place your finger inside the box and hold steadily"
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF0F0F0F))
                    Spacer(Modifier.width(4.dp))
                    Text("Scan Again", color = Color(0xFF0F0F0F), fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        },
    )
}

