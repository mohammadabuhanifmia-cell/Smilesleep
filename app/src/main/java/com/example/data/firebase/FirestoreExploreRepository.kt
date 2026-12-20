package com.example.data.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.CloudExploreTrack
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class ExploreTrackDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val artist: String = "",
    val category: String = "Sleep Music",
    val audioUrl: String = "",
    val thumbnailUrl: String? = null,
    val durationMs: Long = 0L,
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(): CloudExploreTrack = CloudExploreTrack(
        id = id,
        title = title.ifBlank { "Sleep Track" },
        artist = artist.ifBlank { "Smilesleep" },
        category = category.ifBlank { "Sleep Music" },
        audioUrl = audioUrl,
        thumbnailUrl = thumbnailUrl?.takeIf { it.startsWith("https://") },
        durationMs = durationMs.coerceAtLeast(0L),
        uploadedAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val displayName: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FavoriteTrackDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val artist: String = "",
    val category: String = "",
    val audioUrl: String = "",
    val thumbnailUrl: String? = null,
    val durationMs: Long = 0L,
    val createdAt: Timestamp? = null,
)

data class CloudCatalogStats(
    val trackCount: Int = 0,
    val databaseId: String = "",
    val isConnected: Boolean = true,
)

/**
 * Firestore repository for Smilesleep's shared Explore catalog, Admin Studio mutations,
 * user profile, and synced Favorites — always connected to the named database.
 */
class FirestoreExploreRepository(context: Context) {
    private val appContext = context.applicationContext
    val databaseId: String = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)

    companion object {
        const val COLLECTION_ADMINS = "admins"
        const val COLLECTION_EXPLORE = "explore_tracks"
        const val COLLECTION_USERS = "users"
        const val SUBCOLLECTION_FAVORITES = "favorites"

        val ALLOWED_CATEGORIES = listOf(
            "Sleep Music",
            "Rain & Nature",
            "Quran & Spiritual",
            "Lofi & Calm",
            "White Noise",
        )

        fun isValidHttpsUrl(url: String?): Boolean {
            if (url.isNullOrBlank()) return false
            val clean = url.trim()
            return clean.length in 9..1000 &&
                clean.startsWith("https://") &&
                !clean.any { it.isWhitespace() }
        }
    }

    private fun requireUid(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access cloud features.")

    /**
     * Live stream of all published Explore tracks ordered newest-first.
     */
    fun observeExploreTracks(): Flow<Result<List<CloudExploreTrack>>> =
        db.collection(COLLECTION_EXPLORE)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        ExploreTrackDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )?.takeIf { it.audioUrl.startsWith("https://") }
                        ?.toDomain()
                }
                Result.success(list)
            }
            .catch { error ->
                val firestoreErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreErr != null) {
                    val friendly = handleFirestoreError(firestoreErr, OperationType.LIST, COLLECTION_EXPLORE)
                    emit(Result.failure(Exception(friendly, firestoreErr)))
                } else if (error is CancellationException) {
                    throw error
                } else {
                    val friendly = handleFirestoreError(error, OperationType.LIST, COLLECTION_EXPLORE)
                    emit(Result.failure(Exception(friendly, error)))
                }
            }

    /**
     * One-shot refresh for manual pull/refresh buttons.
     */
    suspend fun fetchExploreTracksOnce(): Result<List<CloudExploreTrack>> = try {
        requireUid()
        val snapshot = db.collection(COLLECTION_EXPLORE)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .await()
        val list = snapshot.documents.mapNotNull { doc ->
            doc.toObject(
                ExploreTrackDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )?.takeIf { it.audioUrl.startsWith("https://") }
                ?.toDomain()
        }
        Result.success(list)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.LIST, COLLECTION_EXPLORE)
        Result.failure(Exception(msg, e))
    }

    /**
     * Live set of favorite Explore track IDs for the signed-in user.
     */
    fun observeFavoriteIds(userId: String): Flow<Set<String>> =
        db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(SUBCOLLECTION_FAVORITES)
            .snapshots()
            .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
            .catch { error ->
                val firestoreErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreErr != null) {
                    handleFirestoreError(firestoreErr, OperationType.LIST, "$COLLECTION_USERS/$userId/$SUBCOLLECTION_FAVORITES")
                    emit(emptySet())
                } else if (error is CancellationException) {
                    throw error
                } else {
                    handleFirestoreError(error, OperationType.LIST, "$COLLECTION_USERS/$userId/$SUBCOLLECTION_FAVORITES")
                    emit(emptySet())
                }
            }

    /**
     * Creates or refreshes the user's private profile document (without storing raw email PII).
     */
    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> = try {
        val ref = db.collection(COLLECTION_USERS).document(user.uid)
        val snap = ref.get().await()
        val safeName = (user.displayName ?: "Listener").trim().take(120)
        if (!snap.exists()) {
            val data = mapOf(
                "displayName" to safeName,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(data).await()
        } else {
            val existingName = snap.getString("displayName").orEmpty()
            if (existingName != safeName) {
                ref.update(
                    mapOf(
                        "displayName" to safeName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_USERS/${user.uid}")
        Result.failure(Exception(msg, e))
    }

    /**
     * Checks if the signed-in user is authorized as an Admin (primary verified email OR /admins/{uid}).
     */
    suspend fun checkIsAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        if (GoogleAuthHelper.isPrimaryAdmin(user)) return true
        return try {
            db.collection(COLLECTION_ADMINS).document(user.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Publishes a new track to Firestore Explore catalog (admin-only per firestore.rules).
     */
    suspend fun publishTrack(
        title: String,
        artist: String,
        category: String,
        audioUrl: String,
        thumbnailUrl: String?,
        durationMs: Long,
    ): Result<CloudExploreTrack> = try {
        val uid = requireUid()
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim().ifBlank { "Smilesleep" }
        val cleanCategory = if (category in ALLOWED_CATEGORIES) category else ALLOWED_CATEGORIES.first()
        val cleanAudioUrl = audioUrl.trim()
        val cleanThumbUrl = thumbnailUrl?.trim()?.takeIf { it.isNotBlank() }

        require(cleanTitle.length in 1..160) { "Track title must be between 1 and 160 characters." }
        require(cleanArtist.length in 1..120) { "Artist name must be between 1 and 120 characters." }
        require(isValidHttpsUrl(cleanAudioUrl)) { "Audio URL must be a valid https:// link with no spaces." }
        if (cleanThumbUrl != null) {
            require(isValidHttpsUrl(cleanThumbUrl)) { "Cover artwork URL must be a valid https:// link." }
        }
        val safeDuration = durationMs.coerceIn(0L, 86_400_000L)

        val safeDocId = "track_${System.currentTimeMillis()}"
        val payload = hashMapOf<String, Any?>(
            "title" to cleanTitle,
            "artist" to cleanArtist,
            "category" to cleanCategory,
            "audioUrl" to cleanAudioUrl,
            "thumbnailUrl" to cleanThumbUrl,
            "durationMs" to safeDuration,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

        db.collection(COLLECTION_EXPLORE).document(safeDocId).set(payload).await()

        Result.success(
            CloudExploreTrack(
                id = safeDocId,
                title = cleanTitle,
                artist = cleanArtist,
                category = cleanCategory,
                audioUrl = cleanAudioUrl,
                thumbnailUrl = cleanThumbUrl,
                durationMs = safeDuration,
                uploadedAt = System.currentTimeMillis(),
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.CREATE, COLLECTION_EXPLORE)
        Result.failure(Exception(msg, e))
    }

    /**
     * Deletes a track from Firestore Explore catalog (admin-only per firestore.rules).
     */
    suspend fun deleteTrack(trackId: String): Result<Unit> = try {
        requireUid()
        val path = "$COLLECTION_EXPLORE/$trackId"
        db.collection(COLLECTION_EXPLORE).document(trackId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_EXPLORE/$trackId")
        Result.failure(Exception(msg, e))
    }

    /**
     * Saves or removes a favorite Explore track under /users/{uid}/favorites/{trackId}.
     */
    suspend fun toggleFavorite(track: CloudExploreTrack, currentlyFavorite: Boolean): Result<Boolean> = try {
        val uid = requireUid()
        val path = "$COLLECTION_USERS/$uid/$SUBCOLLECTION_FAVORITES/${track.id}"
        val ref = db.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_FAVORITES)
            .document(track.id)

        if (currentlyFavorite) {
            ref.delete().await()
            Result.success(false)
        } else {
            require(isValidHttpsUrl(track.audioUrl)) { "Cannot favorite a track without a valid https:// URL." }
            val cleanThumb = track.thumbnailUrl?.trim()?.takeIf { isValidHttpsUrl(it) }
            val data = hashMapOf<String, Any?>(
                "title" to track.title.trim().take(160).ifBlank { "Sleep Track" },
                "artist" to track.artist.trim().take(120).ifBlank { "Smilesleep" },
                "category" to track.category.trim().take(60).ifBlank { "Sleep Music" },
                "audioUrl" to track.audioUrl.trim(),
                "thumbnailUrl" to cleanThumb,
                "durationMs" to track.durationMs.coerceIn(0L, 86_400_000L),
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(data).await()
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_USERS/favorites/${track.id}")
        Result.failure(Exception(msg, e))
    }
}
