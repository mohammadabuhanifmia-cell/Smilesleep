package com.example.smartcontrols

import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UtilityRecommendationSheet(
    onSubmit: (
        title: String,
        description: String,
        imageUrl: String?,
        imageBase64: String?,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val smile = SmileTheme.colors

    val sheetBg = if (smile.isNight) smile.cardSurface else Color.White
    val inkPrimary = if (smile.isNight) MaterialTheme.colorScheme.onSurface else Color(0xFF0F0F0F)
    val inkSecondary = if (smile.isNight) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF606060)
    val dividerColor = if (smile.isNight) smile.divider else Color(0xFFE5E5E5)
    val accentDark = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val accentOnDark = if (smile.isNight) Color(0xFF0F0F0F) else Color.White

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var useUrlField by remember { mutableStateOf(false) }
    var imageBase64 by remember { mutableStateOf<String?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val previewBitmap = remember(imageBase64) {
        imageBase64?.let { raw ->
            runCatching {
                val bytes = Base64.decode(raw, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            isProcessingImage = true
            errorMessage = null
            scope.launch {
                val res = SmartControlsRepository.compressUriToBase64(context, uri)
                isProcessingImage = false
                res.onSuccess { encoded ->
                    imageBase64 = encoded
                    imageUrl = ""
                    useUrlField = false
                }.onFailure { err ->
                    errorMessage = err.message ?: "Could not load selected image."
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("utility_recommendation_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recommend a Utility",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = inkPrimary,
                    )
                    Text(
                        text = "Suggest a useful system control or customization for Smart Controls.",
                        style = MaterialTheme.typography.bodySmall,
                        color = inkSecondary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = inkPrimary)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 140) title = it
                    errorMessage = null
                },
                label = { Text("Utility Title") },
                placeholder = { Text("e.g., Shake for Flashlight") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("utility_rec_title_input"),
            )

            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= 1500) description = it
                    errorMessage = null
                },
                label = { Text("What would it do & why is it useful?") },
                placeholder = { Text("Explain how it should work and when it helps you...") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("utility_rec_desc_input"),
            )

            Text(
                text = "Reference Image (Optional)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = inkPrimary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isProcessingImage && !isSubmitting,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, dividerColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("utility_rec_pick_photo_button"),
                ) {
                    if (isProcessingImage) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = inkPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Photo", color = inkPrimary, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        useUrlField = !useUrlField
                        if (useUrlField) imageBase64 = null
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, dividerColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("utility_rec_toggle_url_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = inkPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Image Link", color = inkPrimary, maxLines = 1)
                }
            }

            if (useUrlField) {
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = {
                        imageUrl = it
                        errorMessage = null
                    },
                    label = { Text("HTTPS Image URL") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("utility_rec_url_input"),
                )
            }

            if (previewBitmap != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = "Selected reference image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    ) {
                        IconButton(
                            onClick = { imageBase64 = null },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = Color.White)
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanDesc = description.trim()
                    val cleanUrl = imageUrl.trim().takeIf { useUrlField && it.isNotBlank() }
                    when {
                        cleanTitle.isEmpty() -> errorMessage = "Please enter a title for the utility."
                        cleanDesc.isEmpty() -> errorMessage = "Please describe how this utility would help."
                        cleanUrl != null && !cleanUrl.startsWith("https://") ->
                            errorMessage = "Image URL must start with https://"
                        else -> {
                            isSubmitting = true
                            errorMessage = null
                            onSubmit(cleanTitle, cleanDesc, cleanUrl, imageBase64) { ok, msg ->
                                isSubmitting = false
                                if (ok) {
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                } else {
                                    errorMessage = msg
                                }
                            }
                        }
                    }
                },
                enabled = !isSubmitting && !isProcessingImage,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentDark,
                    contentColor = accentOnDark,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("utility_rec_submit_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = accentOnDark,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Sending...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Recommendation", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
