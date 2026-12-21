package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.NIGHTLY_CATEGORIES
import java.io.ByteArrayOutputStream

/**
 * Clean story composer dialog for Nightly Reads users.
 * Supports cover images via Android Photo Picker upload (compressed JPEG base64) OR HTTPS link.
 * Shows only quiet submission feedback ("Submitted") — never exposes background checks.
 */
@Composable
fun NightlyStoryComposerDialog(
    onSubmit: (
        title: String,
        subtitle: String,
        body: String,
        category: String,
        tags: List<String>,
        coverImageUrl: String?,
        coverImageBase64: String?,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val storyCategories = remember { NIGHTLY_CATEGORIES.filter { it != "All" } }

    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(storyCategories.firstOrNull() ?: "Evening Ritual") }
    var tagsRaw by remember { mutableStateOf("") }
    var coverModeUrl by remember { mutableStateOf(false) }
    var coverImageUrl by remember { mutableStateOf("") }
    var coverImageBase64 by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val previewBitmap = remember(coverImageBase64) {
        coverImageBase64?.let { b64 ->
            runCatching {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val stream = context.contentResolver.openInputStream(uri)
            val original = BitmapFactory.decodeStream(stream)
            stream?.close()
            if (original != null) {
                val maxWidth = 720
                val scale = (maxWidth.toFloat() / original.width.coerceAtLeast(1)).coerceAtMost(1f)
                val scaled = Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
                var quality = 80
                var outBytes: ByteArray
                do {
                    val bos = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, bos)
                    outBytes = bos.toByteArray()
                    quality -= 10
                } while (outBytes.size > 150_000 && quality >= 35)
                val b64 = Base64.encodeToString(outBytes, Base64.NO_WRAP)
                if (b64.length <= 230_000) {
                    coverImageBase64 = b64
                    coverImageUrl = ""
                    coverModeUrl = false
                    errorMessage = null
                } else {
                    errorMessage = "Please choose a smaller cover image."
                }
            }
        }.onFailure {
            errorMessage = "Could not load that photo."
        }
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Write a Nightly Story",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Share a peaceful reflection, evening ritual, or calming story.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { if (!isSubmitting) onDismiss() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close story composer")
                    }
                }

                // Cover image picker or link
                if (previewBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    ) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Story cover preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        IconButton(
                            onClick = { coverImageBase64 = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), RoundedCornerShape(24.dp)),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove cover image")
                        }
                    }
                } else if (coverModeUrl && coverImageUrl.startsWith("https://")) {
                    AsyncImage(
                        model = coverImageUrl.trim(),
                        contentDescription = "Cover image link preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Upload Cover", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            coverModeUrl = !coverModeUrl
                            if (coverModeUrl) coverImageBase64 = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Image Link", maxLines = 1, softWrap = false)
                    }
                }

                if (coverModeUrl) {
                    OutlinedTextField(
                        value = coverImageUrl,
                        onValueChange = { coverImageUrl = it },
                        label = { Text("HTTPS Cover Image URL") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(160) },
                    label = { Text("Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_composer_title_input"),
                    shape = RoundedCornerShape(14.dp),
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it.take(280) },
                    label = { Text("Short Subtitle") },
                    placeholder = { Text("One-line summary for readers") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        storyCategories.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat, maxLines = 1, softWrap = false) },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = tagsRaw,
                    onValueChange = { tagsRaw = it.take(140) },
                    label = { Text("Tags (optional)") },
                    placeholder = { Text("calm, bedtime, gratitude") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it.take(8000) },
                    label = { Text("Your Story *") },
                    placeholder = { Text("Write a thoughtful, peaceful read...") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_composer_body_input"),
                    shape = RoundedCornerShape(14.dp),
                )

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { if (!isSubmitting) onDismiss() },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            val cleanTitle = title.trim()
                            val cleanBody = body.trim()
                            if (cleanTitle.isEmpty()) {
                                errorMessage = "Please add a title."
                                return@Button
                            }
                            if (cleanBody.length < 30) {
                                errorMessage = "Write a bit more so readers enjoy your story."
                                return@Button
                            }
                            val urlClean = coverImageUrl.trim().takeIf { coverModeUrl && it.isNotEmpty() }
                            if (urlClean != null && !urlClean.startsWith("https://")) {
                                errorMessage = "Image link must start with https://"
                                return@Button
                            }
                            errorMessage = null
                            isSubmitting = true
                            val tags = tagsRaw.split(",").map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() }
                            onSubmit(
                                cleanTitle,
                                subtitle.trim().ifBlank { cleanTitle },
                                cleanBody,
                                category,
                                tags,
                                urlClean,
                                coverImageBase64,
                            ) { ok, msg ->
                                isSubmitting = false
                                if (ok) onDismiss() else errorMessage = msg
                            }
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("story_composer_submit_button"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (isSubmitting) "Submitting..." else "Publish Story", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
