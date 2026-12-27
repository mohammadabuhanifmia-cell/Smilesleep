package com.example.smartcontrols

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

class SmartControlsRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private val collection = firestore.collection("utility_recommendations")

    suspend fun submitRecommendation(
        uid: String,
        displayName: String,
        email: String?,
        handle: String?,
        avatarBase64: String?,
        title: String,
        description: String,
        imageUrl: String?,
        imageBase64: String?,
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        val cleanUrl = imageUrl?.trim().takeIf { !it.isNullOrBlank() }
        val cleanBase64 = imageBase64?.trim().takeIf { !it.isNullOrBlank() }

        if (uid.isBlank()) return@withContext Result.failure(IllegalStateException("Please sign in to submit a utility idea."))
        if (cleanTitle.isEmpty() || cleanTitle.length > 140) {
            return@withContext Result.failure(IllegalArgumentException("Enter a title up to 140 characters."))
        }
        if (cleanDesc.isEmpty() || cleanDesc.length > 1500) {
            return@withContext Result.failure(IllegalArgumentException("Describe the utility in up to 1,500 characters."))
        }
        if (cleanUrl != null && !cleanUrl.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Image link must start with https://"))
        }
        if (cleanBase64 != null && cleanBase64.length > 250_000) {
            return@withContext Result.failure(IllegalArgumentException("Selected image is too large. Please pick a smaller image."))
        }

        val docId = "util_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        val payload = hashMapOf<String, Any>(
            "title" to cleanTitle,
            "description" to cleanDesc,
            "submittedByUid" to uid,
            "submittedByName" to displayName.trim().ifBlank { "Smilesleep User" }.take(100),
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        email?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["submittedByEmail"] = it.take(160) }
        handle?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["submittedByHandle"] = it.take(40) }
        avatarBase64?.takeIf { it.isNotBlank() && it.length <= 240_000 }?.let { payload["submittedByAvatarBase64"] = it }
        cleanUrl?.let { payload["imageUrl"] = it.take(1000) }
        cleanBase64?.let { payload["imageBase64"] = it }

        runCatching {
            collection.document(docId).set(payload).await()
            docId
        }
    }

    fun observeMyRecommendations(userId: String): Flow<Result<List<UtilityRecommendation>>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(Result.success(emptyList()))
            close()
            return@callbackFlow
        }
        val reg = collection
            .whereEqualTo("submittedByUid", userId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(Result.failure(err))
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    .orEmpty()
                    .mapNotNull { it.toUtilityRecommendation() }
                    .sortedByDescending { it.createdAt }
                trySend(Result.success(list))
            }
        awaitClose { reg.remove() }
    }

    fun observeAllRecommendationsForAdmin(): Flow<Result<List<UtilityRecommendation>>> = callbackFlow {
        val reg = collection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(Result.failure(err))
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    .orEmpty()
                    .mapNotNull { it.toUtilityRecommendation() }
                trySend(Result.success(list))
            }
        awaitClose { reg.remove() }
    }

    suspend fun reviewRecommendation(
        recId: String,
        newStatus: String,
        adminMessage: String?,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val safeStatus = newStatus.lowercase().takeIf { it in setOf("pending", "done", "declined") }
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid status"))
        val updates = hashMapOf<String, Any>(
            "status" to safeStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val trimmedNote = adminMessage?.trim().orEmpty()
        if (trimmedNote.isNotEmpty()) {
            updates["adminMessage"] = trimmedNote.take(300)
        }
        runCatching {
            collection.document(recId).update(updates).await()
            Unit
        }
    }

    suspend fun deleteRecommendation(recId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            collection.document(recId).delete().await()
            Unit
        }
    }

    private fun DocumentSnapshot.toUtilityRecommendation(): UtilityRecommendation? {
        val title = getString("title") ?: return null
        val created = (get("createdAt") as? Timestamp)?.toDate()?.time ?: 0L
        val updated = (get("updatedAt") as? Timestamp)?.toDate()?.time ?: created
        return UtilityRecommendation(
            id = id,
            title = title,
            description = getString("description").orEmpty(),
            imageUrl = getString("imageUrl"),
            imageBase64 = getString("imageBase64"),
            submittedByUid = getString("submittedByUid").orEmpty(),
            submittedByName = getString("submittedByName").orEmpty(),
            submittedByEmail = getString("submittedByEmail"),
            submittedByHandle = getString("submittedByHandle"),
            submittedByAvatarBase64 = getString("submittedByAvatarBase64"),
            status = getString("status") ?: "pending",
            adminMessage = getString("adminMessage"),
            createdAt = created,
            updatedAt = updated,
        )
    }

    companion object {
        suspend fun compressUriToBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
            runCatching {
                val inputBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Could not read selected image.")
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(inputBytes, 0, inputBytes.size, boundsOpts)
                var sample = 1
                val maxDim = 960
                while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val rawBitmap = BitmapFactory.decodeByteArray(inputBytes, 0, inputBytes.size, decodeOpts)
                    ?: throw IllegalStateException("Unsupported image format.")
                var bitmap = rawBitmap
                val width = bitmap.width
                val height = bitmap.height
                if (width > maxDim || height > maxDim) {
                    val scale = maxDim.toFloat() / maxOf(width, height).toFloat()
                    bitmap = Bitmap.createScaledBitmap(
                        bitmap,
                        (width * scale).toInt().coerceAtLeast(1),
                        (height * scale).toInt().coerceAtLeast(1),
                        true,
                    )
                }
                var quality = 82
                var encoded: String
                do {
                    val out = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    quality -= 12
                } while (encoded.length > 220_000 && quality >= 34)
                if (bitmap !== rawBitmap) bitmap.recycle()
                rawBitmap.recycle()
                if (encoded.length > 240_000) {
                    throw IllegalStateException("Image is too complex after compression. Please pick another image.")
                }
                encoded
            }
        }
    }
}
