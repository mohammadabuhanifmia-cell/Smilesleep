package com.example.smartcontrols

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Face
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    var step by remember { mutableStateOf(1) } // 1 = enter, 2 = confirm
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
    onEnrolled: (FloatArray) -> Unit,
) {
    val context = LocalContext.current
    var capturing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Hold your phone comfortably at eye level in good lighting and tap Capture Face.") }
    var previewBmp by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text("Smart Face Unlock Setup", fontWeight = FontWeight.Bold, color = Color(0xFF0F0F0F))
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF2F2F2)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (previewBmp != null) {
                        Image(
                            bitmap = previewBmp!!,
                            contentDescription = "Captured face preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Face,
                            contentDescription = null,
                            tint = Color(0xFF0F0F0F),
                            modifier = Modifier.size(64.dp),
                        )
                    }
                    if (capturing) {
                        CircularProgressIndicator(color = Color(0xFF0F0F0F))
                    }
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = Color(0xFF525252),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !capturing,
                onClick = {
                    capturing = true
                    statusText = "Capturing front camera snapshot…"
                    AppLockCameraHelper.captureSingleFrontPhoto(
                        context = context,
                        saveToIntruders = false,
                    ) { bmp, _ ->
                        capturing = false
                        if (bmp == null) {
                            statusText = "Could not access the front camera on this device. Ensure Camera permission is granted."
                        } else {
                            val sig = AppLockCameraHelper.extractFaceSignature(bmp)
                            previewBmp = bmp.asImageBitmap()
                            statusText = "Face enrolled successfully!"
                            onEnrolled(sig)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0F0F0F),
                    contentColor = Color.White,
                ),
            ) {
                Text("Capture Face")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color(0xFF606060))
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
    val formatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text("Intruder Photos (${photos.size})", fontWeight = FontWeight.Bold, color = Color(0xFF0F0F0F))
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
                        .heightIn(max = 360.dp),
                ) {
                    items(photos, key = { it.file.absolutePath }) { item ->
                        val bmp = remember(item.file.absolutePath) {
                            runCatching { BitmapFactory.decodeFile(item.file.absolutePath)?.asImageBitmap() }.getOrNull()
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF4F4F4),
                            border = BorderStroke(1.dp, Color(0xFFE5E5E5)),
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                        .background(Color(0xFF1A1A1A)),
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "Intruder selfie",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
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
                                    text = formatter.format(Date(item.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF525252),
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
                OutlinedButton(onClick = onClearAll) {
                    Text("Clear All", color = Color(0xFFDC2626))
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
            ) {
                Text("Done")
            }
        },
    )
}
