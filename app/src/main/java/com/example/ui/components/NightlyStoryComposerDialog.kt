package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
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
import com.example.data.SleepStory
import java.io.ByteArrayOutputStream

/**
 * Full-screen-safe, keyboard-aware story composer/editor dialog for Nightly Reads.
 * Pinned header + scrollable form + pinned footer so nothing is ever cut off.
 */
@Composable
fun NightlyStoryComposerDialog(
    initialStory: SleepStory? = null,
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
    val mono = rememberMonoPalette()
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = mono.ink,
        unfocusedBorderColor = mono.divider,
        focusedLabelColor = mono.ink,
        unfocusedLabelColor = mono.muted,
        cursorColor = mono.ink,
        focusedTextColor = mono.ink,
        unfocusedTextColor = mono.ink,
    )
    val isEditing = initialStory != null
    val storyCategories = remember { NIGHTLY_CATEGORIES.filter { it != "All" } }

    var title by remember(initialStory?.id) { mutableStateOf(initialStory?.title.orEmpty()) }
    var subtitle by remember(initialStory?.id) { mutableStateOf(initialStory?.subtitle.orEmpty()) }
    var body by remember(initialStory?.id) { mutableStateOf(initialStory?.body.orEmpty()) }
    var category by remember(initialStory?.id) {
        mutableStateOf(
            initialStory?.category?.takeIf { it in storyCategories }
                ?: storyCategories.firstOrNull()
                ?: "Evening Ritual",
        )
    }
    var tagsRaw by remember(initialStory?.id) {
        mutableStateOf(initialStory?.tags?.joinToString(", ").orEmpty())
    }
    var coverModeUrl by remember(initialStory?.id) {
        mutableStateOf(!initialStory?.coverImageUrl.isNullOrBlank())
    }
    var coverImageUrl by remember(initialStory?.id) {
        mutableStateOf(initialStory?.coverImageUrl.orEmpty())
    }
    var coverImageBase64 by remember(initialStory?.id) {
        mutableStateOf(initialStory?.coverImageBase64)
    }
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
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = 760.dp),
                shape = RoundedCornerShape(26.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                tonalElevation = 0.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEditing) "Edit Nightly Story" else "Write a Nightly Story",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = mono.ink,
                            )
                            Text(
                                text = if (isEditing) {
                                    "Update your story details. Approved edits publish immediately."
                                } else {
                                    "Share a peaceful reflection, ritual, or calming bedtime read."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        }
                        IconButton(
                            onClick = { if (!isSubmitting) onDismiss() },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close story composer", tint = mono.ink)
                        }
                    }

                    HorizontalDivider(color = mono.divider)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (previewBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(144.dp)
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
                                        .background(mono.card.copy(alpha = 0.88f), RoundedCornerShape(24.dp)),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove cover image", tint = mono.ink)
                                }
                            }
                        } else if (coverModeUrl && coverImageUrl.startsWith("https://")) {
                            AsyncImage(
                                model = coverImageUrl.trim(),
                                contentDescription = "Cover image link preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(144.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, mono.divider),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = mono.ink,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Cover", color = mono.ink, maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = {
                                    coverModeUrl = !coverModeUrl
                                    if (coverModeUrl) coverImageBase64 = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, mono.divider),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = mono.ink,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Image Link", color = mono.ink, maxLines = 1, softWrap = false)
                            }
                        }

                        if (coverModeUrl) {
                            OutlinedTextField(
                                value = coverImageUrl,
                                onValueChange = { coverImageUrl = it },
                                label = { Text("HTTPS Cover Image URL") },
                                placeholder = { Text("https://...") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                            )
                        }

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(160) },
                            label = { Text("Title *") },
                            singleLine = true,
                            colors = fieldColors,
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
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Category",
                                style = MaterialTheme.typography.labelMedium,
                                color = mono.muted,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                storyCategories.forEach { cat ->
                                    val selected = category == cat
                                    FilterChip(
                                        selected = selected,
                                        onClick = { category = cat },
                                        label = { Text(cat, maxLines = 1, softWrap = false) },
                                        shape = RoundedCornerShape(50),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = mono.accentBg,
                                            selectedLabelColor = mono.accentFg,
                                            containerColor = mono.pill,
                                            labelColor = mono.muted,
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = mono.divider,
                                            selectedBorderColor = mono.accentBg,
                                        ),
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
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )

                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it.take(8000) },
                            label = { Text("Your Story *") },
                            placeholder = { Text("Write a thoughtful, peaceful read...") },
                            minLines = 5,
                            maxLines = 10,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("story_composer_body_input"),
                            shape = RoundedCornerShape(14.dp),
                        )

                        errorMessage?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFDC2626).copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFDC2626),
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = mono.divider)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { if (!isSubmitting) onDismiss() },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text("Cancel", color = mono.ink, maxLines = 1, softWrap = false)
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
                                val tags = tagsRaw.split(",")
                                    .map { it.trim().removePrefix("#") }
                                    .filter { it.isNotEmpty() }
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
                            colors = ButtonDefaults.buttonColors(
                                containerColor = mono.accentBg,
                                contentColor = mono.accentFg,
                            ),
                            modifier = Modifier
                                .weight(1.35f)
                                .heightIn(min = 48.dp)
                                .testTag("story_composer_submit_button"),
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = mono.accentFg,
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = when {
                                    isSubmitting -> if (isEditing) "Saving..." else "Reviewing..."
                                    isEditing -> "Save Changes"
                                    else -> "Publish Story"
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}
