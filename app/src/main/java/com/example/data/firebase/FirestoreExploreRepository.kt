package com.example.data.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.AlarmEntity
import com.example.data.BUG_IMPORTANCE_LEVELS
import com.example.data.BUG_REPORT_CATEGORIES
import com.example.data.BugReport
import com.example.data.CloudExploreTrack
import com.example.data.CREDIT_PACK_AMOUNT
import com.example.data.CreditTopUpOrder
import com.example.data.FREE_AI_CREDITS
import com.example.data.MONTH_MILLIS
import com.example.data.MusicRecommendation
import com.example.data.SleepStory
import com.example.data.UserEntitlement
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

@Keep
@IgnoreExtraProperties
data class SleepStoryDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val body: String = "",
    val category: String = "Evening Ritual",
    val authorName: String = "Smilesleep",
    val authorUid: String = "",
    val coverImageUrl: String? = null,
    val coverImageBase64: String? = null,
    val tags: List<String> = emptyList(),
    val readMinutes: Int = 3,
    val moderationStatus: String = "approved",
    val moderationReason: String = "",
    val likedByUids: List<String> = emptyList(),
    val dislikedByUids: List<String> = emptyList(),
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(): SleepStory = SleepStory(
        id = id,
        title = title.ifBlank { "Evening Note" },
        subtitle = subtitle,
        body = body,
        category = category.ifBlank { "Evening Ritual" },
        authorName = authorName.ifBlank { "Smilesleep" },
        authorUid = authorUid.ifBlank { createdBy },
        coverImageUrl = coverImageUrl?.takeIf { it.startsWith("https://") },
        coverImageBase64 = coverImageBase64?.takeIf { it.isNotBlank() },
        tags = tags.filter { it.isNotBlank() }.take(12),
        readMinutes = readMinutes.coerceIn(1, 60),
        moderationStatus = moderationStatus.ifBlank { "approved" },
        moderationReason = moderationReason,
        likedByUids = likedByUids.filter { it.isNotBlank() },
        dislikedByUids = dislikedByUids.filter { it.isNotBlank() },
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        isBundledStarter = false,
    )
}

data class CloudUserAlarm(
    val docId: String,
    val label: String,
    val hour: Int,
    val minute: Int,
    val repeatDaysMask: Int,
    val enabled: Boolean,
    val ringtoneUri: String,
    val ringtoneTitle: String,
    val fadeInSeconds: Int,
    val snoozeMinutes: Int,
    val vibrate: Boolean,
    val oneShotSleepWake: Boolean,
    val challengeJson: String,
    val localCreatedAt: Long,
) {
    fun toLocalEntity(existingId: Long = 0L): AlarmEntity = AlarmEntity(
        id = existingId,
        label = label.ifBlank { "Wake Up" },
        hour = hour.coerceIn(0, 23),
        minute = minute.coerceIn(0, 59),
        repeatDaysMask = repeatDaysMask.coerceIn(0, 127),
        enabled = enabled,
        ringtoneUri = ringtoneUri.ifBlank { "chime:sunrise" },
        ringtoneTitle = ringtoneTitle.ifBlank { "Gentle Sunrise Chime" },
        fadeInSeconds = fadeInSeconds.coerceIn(0, 300),
        snoozeMinutes = snoozeMinutes.coerceIn(1, 60),
        vibrate = vibrate,
        isOneShotSleepWake = oneShotSleepWake,
        createdAt = localCreatedAt.coerceAtLeast(1L),
    )
}

data class CloudCatalogStats(
    val trackCount: Int = 0,
    val storyCount: Int = 0,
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
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }

    companion object {
        const val COLLECTION_ADMINS = "admins"
        const val COLLECTION_EXPLORE = "explore_tracks"
        const val COLLECTION_STORIES = "sleep_stories"
        const val COLLECTION_RECOMMENDATIONS = "music_recommendations"
        const val COLLECTION_BUG_REPORTS = "bug_reports"
        const val COLLECTION_CREDIT_ORDERS = "credit_orders"
        const val COLLECTION_USERS = "users"
        const val COLLECTION_ARENA_FOLLOWS = "arena_follows"
        const val SUBCOLLECTION_FAVORITES = "favorites"
        const val SUBCOLLECTION_ALARMS = "alarms"
        const val SUBCOLLECTION_SUBSCRIPTION = "subscription"
        const val SUBCOLLECTION_FOLLOWING = "following"
        const val SUBCOLLECTION_META = "meta"
        const val DOC_NOTIFICATIONS_META = "notifications"
        const val DOC_ENTITLEMENT = "entitlement"

        val ALLOWED_REC_KINDS = listOf(
            "Song",
            "Sleep Sound",
            "Ringtone",
            "YouTube Link",
        )

        val ALLOWED_CATEGORIES = listOf(
            "Sleep Music",
            "Rain & Nature",
            "Quran & Spiritual",
            "Lofi & Calm",
            "White Noise",
        )

        val ALLOWED_STORY_CATEGORIES = listOf(
            "Sleep Science",
            "Evening Ritual",
            "Calm Story",
            "Spiritual Peace",
            "Quick Tip",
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

    /**
     * Live stream of published Nightly sleep stories ordered newest-first.
     */
    fun observeSleepStories(): Flow<Result<List<SleepStory>>> =
        db.collection(COLLECTION_STORIES)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        SleepStoryDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )?.takeIf { it.title.isNotBlank() && it.body.isNotBlank() }
                        ?.toDomain()
                }
                Result.success(list)
            }
            .catch { error ->
                val firestoreErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreErr != null) {
                    val friendly = handleFirestoreError(firestoreErr, OperationType.LIST, COLLECTION_STORIES)
                    emit(Result.failure(Exception(friendly, firestoreErr)))
                } else if (error is CancellationException) {
                    throw error
                } else {
                    val friendly = handleFirestoreError(error, OperationType.LIST, COLLECTION_STORIES)
                    emit(Result.failure(Exception(friendly, error)))
                }
            }

    /**
     * Publishes a new Nightly Sleep Journal post (admin-only per firestore.rules).
     */
    suspend fun publishSleepStory(
        title: String,
        subtitle: String,
        body: String,
        category: String,
        authorName: String,
        coverImageUrl: String?,
        readMinutes: Int,
    ): Result<SleepStory> = try {
        val uid = requireUid()
        val cleanTitle = title.trim()
        val cleanSubtitle = subtitle.trim().ifBlank { cleanTitle.take(120) }
        val cleanBody = body.trim()
        val cleanCategory = if (category in ALLOWED_STORY_CATEGORIES) category else ALLOWED_STORY_CATEGORIES.first()
        val cleanAuthor = authorName.trim().ifBlank { "Ismail Mohammed" }.take(80)
        val cleanCover = coverImageUrl?.trim()?.takeIf { it.isNotBlank() }
        val safeMinutes = readMinutes.coerceIn(1, 60)

        require(cleanTitle.length in 1..160) { "Title must be between 1 and 160 characters." }
        require(cleanSubtitle.length in 1..280) { "Summary must be between 1 and 280 characters." }
        require(cleanBody.length in 1..8000) { "Story content must be between 1 and 8000 characters." }
        if (cleanCover != null) {
            require(isValidHttpsUrl(cleanCover)) { "Cover image URL must be a valid https:// link." }
        }

        val docId = "story_${System.currentTimeMillis()}"
        val payload = hashMapOf<String, Any?>(
            "title" to cleanTitle,
            "subtitle" to cleanSubtitle,
            "body" to cleanBody,
            "category" to cleanCategory,
            "authorName" to cleanAuthor,
            "coverImageUrl" to cleanCover,
            "readMinutes" to safeMinutes,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

        db.collection(COLLECTION_STORIES).document(docId).set(payload).await()

        Result.success(
            SleepStory(
                id = docId,
                title = cleanTitle,
                subtitle = cleanSubtitle,
                body = cleanBody,
                category = cleanCategory,
                authorName = cleanAuthor,
                coverImageUrl = cleanCover,
                readMinutes = safeMinutes,
                createdAt = System.currentTimeMillis(),
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.CREATE, COLLECTION_STORIES)
        Result.failure(Exception(msg, e))
    }

    /**
     * User-submitted Nightly story saved quietly as pending before background review.
     */
    suspend fun submitUserSleepStory(
        title: String,
        subtitle: String,
        body: String,
        category: String,
        authorName: String,
        tags: List<String>,
        coverImageUrl: String?,
        coverImageBase64: String?,
        moderationStatus: String = "approved",
        moderationReason: String = "",
    ): Result<SleepStory> = try {
        val uid = requireUid()
        val cleanTitle = title.trim()
        val cleanSubtitle = subtitle.trim().ifBlank { cleanTitle.take(120) }
        val cleanBody = body.trim()
        val cleanCategory = if (category in ALLOWED_STORY_CATEGORIES) category else ALLOWED_STORY_CATEGORIES.first()
        val cleanAuthor = authorName.trim().ifBlank { "Smilesleep Member" }.take(80)
        val cleanTags = tags.map { it.trim().removePrefix("#").take(24) }.filter { it.isNotEmpty() }.distinct().take(10)
        val cleanCoverUrl = coverImageUrl?.trim()?.takeIf { it.isNotBlank() && isValidHttpsUrl(it) }
        val cleanCoverB64 = coverImageBase64?.takeIf { it.isNotBlank() && it.length <= 235_000 }
        val safeStatus = if (moderationStatus == "pending") "pending" else "approved"
        val cleanReason = moderationReason.trim().take(280)
        val wordCount = cleanBody.split(Regex("\\s+")).count { it.isNotBlank() }
        val readMinutes = ((wordCount / 180.0).toInt() + 1).coerceIn(1, 30)

        require(cleanTitle.length in 1..160) { "Title must be between 1 and 160 characters." }
        require(cleanSubtitle.length in 1..280) { "Subtitle must be between 1 and 280 characters." }
        require(cleanBody.length in 1..8000) { "Story content must be between 1 and 8000 characters." }
        if (!coverImageUrl.isNullOrBlank() && cleanCoverUrl == null) {
            throw IllegalArgumentException("Cover image URL must start with https://")
        }

        val docId = "ustory_${System.currentTimeMillis()}_${uid.take(6)}"
        val payload = hashMapOf<String, Any?>(
            "title" to cleanTitle,
            "subtitle" to cleanSubtitle,
            "body" to cleanBody,
            "category" to cleanCategory,
            "authorName" to cleanAuthor,
            "authorUid" to uid,
            "coverImageUrl" to cleanCoverUrl,
            "coverImageBase64" to cleanCoverB64,
            "tags" to cleanTags,
            "readMinutes" to readMinutes,
            "moderationStatus" to safeStatus,
            "moderationReason" to cleanReason,
            "likedByUids" to emptyList<String>(),
            "dislikedByUids" to emptyList<String>(),
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

        db.collection(COLLECTION_STORIES).document(docId).set(payload).await()

        Result.success(
            SleepStory(
                id = docId,
                title = cleanTitle,
                subtitle = cleanSubtitle,
                body = cleanBody,
                category = cleanCategory,
                authorName = cleanAuthor,
                authorUid = uid,
                coverImageUrl = cleanCoverUrl,
                coverImageBase64 = cleanCoverB64,
                tags = cleanTags,
                readMinutes = readMinutes,
                moderationStatus = safeStatus,
                moderationReason = cleanReason,
                likedByUids = emptyList(),
                dislikedByUids = emptyList(),
                createdAt = System.currentTimeMillis(),
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.CREATE, COLLECTION_STORIES)
        Result.failure(Exception(msg, e))
    }

    suspend fun updateUserSleepStory(
        storyId: String,
        title: String,
        subtitle: String,
        body: String,
        category: String,
        authorName: String,
        tags: List<String>,
        coverImageUrl: String?,
        coverImageBase64: String?,
        moderationStatus: String = "approved",
        moderationReason: String = "",
    ): Result<SleepStory> = try {
        val uid = requireUid()
        val cleanTitle = title.trim()
        val cleanSubtitle = subtitle.trim().ifBlank { cleanTitle.take(120) }
        val cleanBody = body.trim()
        val cleanCategory = if (category in ALLOWED_STORY_CATEGORIES) category else ALLOWED_STORY_CATEGORIES.first()
        val cleanAuthor = authorName.trim().ifBlank { "Smilesleep Member" }.take(80)
        val cleanTags = tags.map { it.trim().removePrefix("#").take(24) }.filter { it.isNotEmpty() }.distinct().take(10)
        val cleanCoverUrl = coverImageUrl?.trim()?.takeIf { it.isNotBlank() && isValidHttpsUrl(it) }
        val cleanCoverB64 = coverImageBase64?.takeIf { it.isNotBlank() && it.length <= 235_000 }
        val safeStatus = if (moderationStatus == "pending") "pending" else "approved"
        val cleanReason = moderationReason.trim().take(280)
        val wordCount = cleanBody.split(Regex("\\s+")).count { it.isNotBlank() }
        val readMinutes = ((wordCount / 180.0).toInt() + 1).coerceIn(1, 30)

        require(cleanTitle.length in 1..160) { "Title must be between 1 and 160 characters." }
        require(cleanSubtitle.length in 1..280) { "Subtitle must be between 1 and 280 characters." }
        require(cleanBody.length in 1..8000) { "Story content must be between 1 and 8000 characters." }
        if (!coverImageUrl.isNullOrBlank() && cleanCoverUrl == null) {
            throw IllegalArgumentException("Cover image URL must start with https://")
        }

        val updates = hashMapOf<String, Any>(
            "title" to cleanTitle,
            "subtitle" to cleanSubtitle,
            "body" to cleanBody,
            "category" to cleanCategory,
            "authorName" to cleanAuthor,
            "coverImageUrl" to (cleanCoverUrl ?: FieldValue.delete()),
            "coverImageBase64" to (cleanCoverB64 ?: FieldValue.delete()),
            "tags" to cleanTags,
            "readMinutes" to readMinutes,
            "moderationStatus" to safeStatus,
            "moderationReason" to cleanReason,
            "updatedAt" to FieldValue.serverTimestamp(),
        )

        db.collection(COLLECTION_STORIES).document(storyId).update(updates).await()

        Result.success(
            SleepStory(
                id = storyId,
                title = cleanTitle,
                subtitle = cleanSubtitle,
                body = cleanBody,
                category = cleanCategory,
                authorName = cleanAuthor,
                authorUid = uid,
                coverImageUrl = cleanCoverUrl,
                coverImageBase64 = cleanCoverB64,
                tags = cleanTags,
                readMinutes = readMinutes,
                moderationStatus = safeStatus,
                moderationReason = cleanReason,
                createdAt = System.currentTimeMillis(),
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_STORIES/$storyId")
        Result.failure(Exception(msg, e))
    }

    suspend fun updateStoryModeration(
        storyId: String,
        approved: Boolean,
        reason: String,
    ): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_STORIES).document(storyId).update(
            mapOf(
                "moderationStatus" to if (approved) "approved" else "rejected",
                "moderationReason" to reason.trim().take(280),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_STORIES/$storyId")
        Result.failure(Exception(msg, e))
    }

    suspend fun toggleStoryLike(
        storyId: String,
        uid: String,
        currentlyLiked: Boolean,
    ): Result<Unit> = try {
        requireUid()
        val updates = mutableMapOf<String, Any>(
            "likedByUids" to if (currentlyLiked) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid),
        )
        if (!currentlyLiked) {
            updates["dislikedByUids"] = FieldValue.arrayRemove(uid)
        }
        db.collection(COLLECTION_STORIES).document(storyId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_STORIES/$storyId")
        Result.failure(Exception(msg, e))
    }

    suspend fun toggleStoryDislike(
        storyId: String,
        uid: String,
        currentlyDisliked: Boolean,
    ): Result<Unit> = try {
        requireUid()
        val updates = mutableMapOf<String, Any>(
            "dislikedByUids" to if (currentlyDisliked) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid),
        )
        if (!currentlyDisliked) {
            updates["likedByUids"] = FieldValue.arrayRemove(uid)
        }
        db.collection(COLLECTION_STORIES).document(storyId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_STORIES/$storyId")
        Result.failure(Exception(msg, e))
    }

    fun observeFollowingUids(userId: String): Flow<Result<Set<String>>> =
        db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(SUBCOLLECTION_FOLLOWING)
            .snapshots()
            .map { snap ->
                Result.success(snap.documents.map { it.id }.toSet())
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(err))
            }

    suspend fun toggleFollowAuthor(
        targetUid: String,
        targetName: String,
        currentlyFollowing: Boolean,
    ): Result<Boolean> = try {
        val uid = requireUid()
        require(targetUid.isNotBlank() && targetUid != uid) { "Cannot follow yourself." }
        val userFollowRef = db.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_FOLLOWING)
            .document(targetUid)
        val publicFollowRef = db.collection(COLLECTION_ARENA_FOLLOWS)
            .document("${uid}_$targetUid")
        val batch = db.batch()
        if (currentlyFollowing) {
            batch.delete(userFollowRef)
            batch.delete(publicFollowRef)
            batch.commit().await()
            Result.success(false)
        } else {
            val cleanName = targetName.trim().take(80).ifBlank { "Author" }
            val nowMs = System.currentTimeMillis()
            batch.set(
                userFollowRef,
                mapOf(
                    "followedAt" to nowMs,
                    "targetName" to cleanName,
                ),
            )
            batch.set(
                publicFollowRef,
                mapOf(
                    "followerUid" to uid,
                    "targetUid" to targetUid,
                    "targetName" to cleanName,
                    "followedAt" to nowMs,
                ),
            )
            batch.commit().await()
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchFollowCounts(userId: String): Result<Pair<Int, Int>> = try {
        if (userId.isBlank()) return Result.success(0 to 0)
        val followersSnap = db.collection(COLLECTION_ARENA_FOLLOWS)
            .whereEqualTo("targetUid", userId)
            .get()
            .await()
        val followingSnap = db.collection(COLLECTION_ARENA_FOLLOWS)
            .whereEqualTo("followerUid", userId)
            .get()
            .await()
        Result.success(followersSnap.size() to followingSnap.size())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    data class NotificationMeta(
        val baselineMs: Long = 0L,
        val seenKeys: Set<String> = emptySet(),
    )

    suspend fun fetchNotificationMeta(userId: String): Result<NotificationMeta?> = try {
        val snap = db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(SUBCOLLECTION_META)
            .document(DOC_NOTIFICATIONS_META)
            .get()
            .await()
        if (!snap.exists()) {
            Result.success(null)
        } else {
            val baseline = snap.getLong("baselineMs") ?: 0L
            val seen = (snap.get("seenKeys") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.toSet()
                .orEmpty()
            Result.success(NotificationMeta(baselineMs = baseline, seenKeys = seen))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveNotificationMeta(
        userId: String,
        baselineMs: Long,
        seenKeys: Set<String>,
    ): Result<Unit> = try {
        val bounded = seenKeys.toList().takeLast(300)
        db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(SUBCOLLECTION_META)
            .document(DOC_NOTIFICATIONS_META)
            .set(
                mapOf(
                    "baselineMs" to baselineMs.coerceAtLeast(0L),
                    "seenKeys" to bounded,
                    "updatedAtMs" to System.currentTimeMillis(),
                ),
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Deletes a Nightly sleep story (admin or story author per firestore.rules).
     */
    suspend fun deleteSleepStory(storyId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_STORIES).document(storyId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_STORIES/$storyId")
        Result.failure(Exception(msg, e))
    }

    // --- User Music / Song / Ringtone Recommendations ---

    private fun DocumentSnapshot.toRecommendationOrNull(): MusicRecommendation? {
        val title = getString("title")?.takeIf { it.isNotBlank() } ?: return null
        val kind = getString("kind") ?: "Song"
        val submittedByUid = getString("submittedByUid") ?: return null
        val submittedByName = getString("submittedByName") ?: "Listener"
        val status = getString("status") ?: "pending"
        val mediaUrl = getString("mediaUrl")?.takeIf { it.isNotBlank() }
        val note = getString("note")?.takeIf { it.isNotBlank() }
        val adminMessage = getString("adminMessage")?.takeIf { it.isNotBlank() }
        val createdAtMs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        val updatedAtMs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: createdAtMs
        return MusicRecommendation(
            id = id,
            title = title,
            kind = kind,
            mediaUrl = mediaUrl,
            note = note,
            submittedByUid = submittedByUid,
            submittedByName = submittedByName,
            status = status,
            adminMessage = adminMessage,
            createdAt = createdAtMs,
            updatedAt = updatedAtMs,
        )
    }

    fun observeMyRecommendations(userId: String): Flow<Result<List<MusicRecommendation>>> =
        db.collection(COLLECTION_RECOMMENDATIONS)
            .whereEqualTo("submittedByUid", userId)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents
                    .mapNotNull { it.toRecommendationOrNull() }
                    .sortedByDescending { it.createdAt }
                Result.success(list)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val friendly = handleFirestoreError(error, OperationType.LIST, COLLECTION_RECOMMENDATIONS)
                emit(Result.failure(Exception(friendly, error)))
            }

    fun observeAllRecommendations(): Flow<Result<List<MusicRecommendation>>> =
        db.collection(COLLECTION_RECOMMENDATIONS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { it.toRecommendationOrNull() }
                Result.success(list)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val friendly = handleFirestoreError(error, OperationType.LIST, COLLECTION_RECOMMENDATIONS)
                emit(Result.failure(Exception(friendly, error)))
            }

    suspend fun submitRecommendation(
        title: String,
        kind: String,
        mediaUrl: String?,
        note: String?,
        submittedByName: String,
    ): Result<MusicRecommendation> = try {
        val uid = requireUid()
        val cleanTitle = title.trim()
        val cleanKind = if (kind in ALLOWED_REC_KINDS) kind else ALLOWED_REC_KINDS.first()
        val cleanUrl = mediaUrl?.trim()?.takeIf { it.isNotBlank() }
        val cleanNote = note?.trim()?.takeIf { it.isNotBlank() }?.take(500)
        val cleanName = submittedByName.trim().ifBlank { "Smilesleep Listener" }.take(100)

        require(cleanTitle.length in 1..160) { "Please enter a name for the song, sound, or ringtone." }
        if (cleanUrl != null) {
            require(isValidHttpsUrl(cleanUrl)) { "Helpful link must start with https://" }
        }

        val docId = "rec_${System.currentTimeMillis()}_${(uid.hashCode() and 0xFFFF)}"
        val payload = hashMapOf<String, Any?>(
            "title" to cleanTitle,
            "kind" to cleanKind,
            "mediaUrl" to cleanUrl,
            "note" to cleanNote,
            "submittedByUid" to uid,
            "submittedByName" to cleanName,
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

        db.collection(COLLECTION_RECOMMENDATIONS).document(docId).set(payload).await()
        Result.success(
            MusicRecommendation(
                id = docId,
                title = cleanTitle,
                kind = cleanKind,
                mediaUrl = cleanUrl,
                note = cleanNote,
                submittedByUid = uid,
                submittedByName = cleanName,
                status = "pending",
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.CREATE, COLLECTION_RECOMMENDATIONS)
        Result.failure(Exception(msg, e))
    }

    suspend fun reviewRecommendation(
        recId: String,
        status: String,
        adminMessage: String?,
    ): Result<Unit> = try {
        requireUid()
        val safeStatus = if (status in listOf("pending", "approved", "declined")) status else "approved"
        val cleanMsg = adminMessage?.trim()?.takeIf { it.isNotBlank() }?.take(300)
        val updates = hashMapOf<String, Any>(
            "status" to safeStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (cleanMsg != null) {
            updates["adminMessage"] = cleanMsg
        }
        db.collection(COLLECTION_RECOMMENDATIONS).document(recId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_RECOMMENDATIONS/$recId")
        Result.failure(Exception(msg, e))
    }

    suspend fun deleteRecommendation(recId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_RECOMMENDATIONS).document(recId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_RECOMMENDATIONS/$recId")
        Result.failure(Exception(msg, e))
    }

    // --- User Bug Reports ("Found a Bug?") ---

    private fun DocumentSnapshot.toBugReportOrNull(): BugReport? {
        val title = getString("title")?.takeIf { it.isNotBlank() } ?: return null
        val description = getString("description")?.takeIf { it.isNotBlank() } ?: return null
        val submittedByUid = getString("submittedByUid") ?: return null
        val submittedByName = getString("submittedByName") ?: "Sleeper"
        val category = getString("category")?.takeIf { it in BUG_REPORT_CATEGORIES } ?: "Technical Problem"
        val importance = getString("importance")?.takeIf { it in BUG_IMPORTANCE_LEVELS } ?: "Normal"
        val status = getString("status") ?: "pending"
        val recommendedSolution = getString("recommendedSolution")?.takeIf { it.isNotBlank() }
        val screenshotBase64 = getString("screenshotBase64")?.takeIf { it.isNotBlank() }
        val adminMessage = getString("adminMessage")?.takeIf { it.isNotBlank() }
        val createdAtMs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        val updatedAtMs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: createdAtMs
        return BugReport(
            id = id,
            title = title,
            category = category,
            importance = importance,
            description = description,
            recommendedSolution = recommendedSolution,
            screenshotBase64 = screenshotBase64,
            submittedByUid = submittedByUid,
            submittedByName = submittedByName,
            status = status,
            adminMessage = adminMessage,
            createdAt = createdAtMs,
            updatedAt = updatedAtMs,
        )
    }

    fun observeMyBugReports(userId: String): Flow<Result<List<BugReport>>> =
        db.collection(COLLECTION_BUG_REPORTS)
            .whereEqualTo("submittedByUid", userId)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents
                    .mapNotNull { it.toBugReportOrNull() }
                    .sortedByDescending { it.createdAt }
                Result.success(list)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val friendly = handleFirestoreError(error, OperationType.LIST, COLLECTION_BUG_REPORTS)
                emit(Result.failure(Exception(friendly, error)))
            }

    fun observeAllBugReports(): Flow<Result<List<BugReport>>> =
        db.collection(COLLECTION_BUG_REPORTS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { it.toBugReportOrNull() }
                Result.success(list)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val friendly = handleFirestoreError(error, OperationType.LIST, COLLECTION_BUG_REPORTS)
                emit(Result.failure(Exception(friendly, error)))
            }

    suspend fun submitBugReport(
        title: String,
        category: String,
        importance: String,
        description: String,
        recommendedSolution: String?,
        screenshotBase64: String?,
        submittedByName: String,
    ): Result<BugReport> = try {
        val uid = requireUid()
        val cleanTitle = title.trim().take(140)
        val cleanCategory = if (category in BUG_REPORT_CATEGORIES) category else BUG_REPORT_CATEGORIES.first()
        val cleanImportance = if (importance in BUG_IMPORTANCE_LEVELS) importance else "Normal"
        val cleanDesc = description.trim().take(2000)
        val cleanSolution = recommendedSolution?.trim()?.takeIf { it.isNotBlank() }?.take(1000)
        val cleanImage = screenshotBase64?.trim()?.takeIf { it.isNotBlank() && it.length <= 250_000 }
        val cleanName = submittedByName.trim().ifBlank { "Smilesleep Listener" }.take(100)

        require(cleanTitle.isNotEmpty()) { "Please enter a short summary title for the issue." }
        require(cleanDesc.isNotEmpty()) { "Please describe the problem you encountered." }

        val docId = "bug_${System.currentTimeMillis()}_${(uid.hashCode() and 0xFFFF)}"
        val payload = hashMapOf<String, Any?>(
            "title" to cleanTitle,
            "category" to cleanCategory,
            "importance" to cleanImportance,
            "description" to cleanDesc,
            "recommendedSolution" to cleanSolution,
            "screenshotBase64" to cleanImage,
            "submittedByUid" to uid,
            "submittedByName" to cleanName,
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

        db.collection(COLLECTION_BUG_REPORTS).document(docId).set(payload).await()
        Result.success(
            BugReport(
                id = docId,
                title = cleanTitle,
                category = cleanCategory,
                importance = cleanImportance,
                description = cleanDesc,
                recommendedSolution = cleanSolution,
                screenshotBase64 = cleanImage,
                submittedByUid = uid,
                submittedByName = cleanName,
                status = "pending",
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.CREATE, COLLECTION_BUG_REPORTS)
        Result.failure(Exception(msg, e))
    }

    suspend fun reviewBugReport(
        reportId: String,
        status: String,
        adminMessage: String?,
    ): Result<Unit> = try {
        requireUid()
        val safeStatus = if (status in listOf("pending", "approved", "fixed", "declined")) status else "approved"
        val cleanMsg = adminMessage?.trim()?.takeIf { it.isNotBlank() }?.take(300)
        val updates = hashMapOf<String, Any>(
            "status" to safeStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (cleanMsg != null) {
            updates["adminMessage"] = cleanMsg
        }
        db.collection(COLLECTION_BUG_REPORTS).document(reportId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_BUG_REPORTS/$reportId")
        Result.failure(Exception(msg, e))
    }

    suspend fun deleteBugReport(reportId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_BUG_REPORTS).document(reportId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_BUG_REPORTS/$reportId")
        Result.failure(Exception(msg, e))
    }

    // --- User Subscription, AI Credits & Rewarded Ad Progress ---

    fun observeSubscription(userId: String): Flow<Result<UserEntitlement?>> =
        db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(SUBCOLLECTION_SUBSCRIPTION)
            .document(DOC_ENTITLEMENT)
            .snapshots()
            .map { doc ->
                if (!doc.exists()) {
                    Result.success(null)
                } else {
                    val planType = doc.getString("planType")?.takeIf {
                        it in listOf("free", "monthly", "lifetime", "ad_monthly")
                    } ?: "free"
                    val credits = (doc.getLong("aiCredits") ?: FREE_AI_CREDITS.toLong()).toInt().coerceIn(0, 10_000)
                    val expires = (doc.getLong("proExpiresAtMs") ?: 0L).coerceAtLeast(0L)
                    val resetAt = (doc.getLong("creditsResetAtMs") ?: (System.currentTimeMillis() + MONTH_MILLIS)).coerceAtLeast(0L)
                    val adsWatched = (doc.getLong("adsWatched") ?: 0L).toInt().coerceIn(0, 5)
                    val payMethod = doc.getString("paymentMethod").orEmpty()
                    val country = doc.getString("countryCode").orEmpty()
                    Result.success(
                        UserEntitlement(
                            planType = planType,
                            aiCredits = credits,
                            proExpiresAtMs = expires,
                            creditsResetAtMs = resetAt,
                            adsWatched = adsWatched,
                            paymentMethod = payMethod,
                            countryCode = country,
                        ),
                    )
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val friendly = handleFirestoreError(
                    error,
                    OperationType.GET,
                    "$COLLECTION_USERS/$userId/$SUBCOLLECTION_SUBSCRIPTION/$DOC_ENTITLEMENT",
                )
                emit(Result.failure(Exception(friendly, error)))
            }

    suspend fun upsertSubscription(entitlement: UserEntitlement): Result<Unit> = try {
        val uid = requireUid()
        val cleanPlan = if (entitlement.planType in listOf("free", "monthly", "lifetime", "ad_monthly")) {
            entitlement.planType
        } else {
            "free"
        }
        val payload = hashMapOf<String, Any?>(
            "planType" to cleanPlan,
            "aiCredits" to entitlement.aiCredits.coerceIn(0, 10_000),
            "proExpiresAtMs" to entitlement.proExpiresAtMs.coerceAtLeast(0L),
            "creditsResetAtMs" to entitlement.creditsResetAtMs.coerceAtLeast(0L),
            "adsWatched" to entitlement.adsWatched.coerceIn(0, 5),
            "paymentMethod" to entitlement.paymentMethod.trim().take(60).takeIf { it.isNotEmpty() },
            "countryCode" to entitlement.countryCode.trim().take(8).takeIf { it.isNotEmpty() },
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

        db.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_SUBSCRIPTION)
            .document(DOC_ENTITLEMENT)
            .set(payload)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_USERS/$SUBCOLLECTION_SUBSCRIPTION")
        Result.failure(Exception(msg, e))
    }

    // --- Verified AI Credit Top-Up Orders (+100 Credits) ---

    private fun DocumentSnapshot.toCreditOrderOrNull(): CreditTopUpOrder? {
        val uid = getString("submittedByUid")?.takeIf { it.isNotBlank() } ?: return null
        val name = getString("submittedByName")?.takeIf { it.isNotBlank() } ?: "Sleeper"
        val country = getString("countryCode")?.takeIf { it.isNotBlank() } ?: "BD"
        val method = getString("paymentMethod")?.takeIf { it.isNotBlank() } ?: "bKash"
        val amount = getString("amountLabel")?.takeIf { it.isNotBlank() } ?: "৳50"
        val credits = (getLong("creditsRequested") ?: CREDIT_PACK_AMOUNT.toLong()).toInt()
        val trx = getString("transactionRef")?.takeIf { it.isNotBlank() } ?: return null
        val status = getString("status") ?: "pending"
        val adminMsg = getString("adminMessage")?.takeIf { it.isNotBlank() }
        val createdAtMs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        val updatedAtMs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: createdAtMs
        return CreditTopUpOrder(
            id = id,
            submittedByUid = uid,
            submittedByName = name,
            countryCode = country,
            paymentMethod = method,
            amountLabel = amount,
            creditsRequested = credits,
            transactionRef = trx,
            status = status,
            adminMessage = adminMsg,
            createdAt = createdAtMs,
            updatedAt = updatedAtMs,
        )
    }

    fun observeMyCreditOrders(userId: String): Flow<Result<List<CreditTopUpOrder>>> =
        db.collection(COLLECTION_CREDIT_ORDERS)
            .whereEqualTo("submittedByUid", userId)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents
                    .mapNotNull { it.toCreditOrderOrNull() }
                    .sortedByDescending { it.createdAt }
                Result.success(list)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val friendly = handleFirestoreError(error, OperationType.LIST, COLLECTION_CREDIT_ORDERS)
                emit(Result.failure(Exception(friendly, error)))
            }

    fun observeAllCreditOrders(): Flow<Result<List<CreditTopUpOrder>>> =
        db.collection(COLLECTION_CREDIT_ORDERS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { it.toCreditOrderOrNull() }
                Result.success(list)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val friendly = handleFirestoreError(error, OperationType.LIST, COLLECTION_CREDIT_ORDERS)
                emit(Result.failure(Exception(friendly, error)))
            }

    suspend fun submitCreditTopUpOrder(
        submittedByName: String,
        countryCode: String,
        paymentMethod: String,
        amountLabel: String,
        transactionRef: String,
    ): Result<CreditTopUpOrder> = try {
        val uid = requireUid()
        val cleanName = submittedByName.trim().ifBlank { "Sleeper" }.take(100)
        val cleanCountry = countryCode.trim().uppercase().take(8).ifBlank { "US" }
        val cleanMethod = paymentMethod.trim().take(60).ifBlank { "Card" }
        val cleanAmount = amountLabel.trim().take(30).ifBlank { "$0.59" }
        val cleanTrx = transactionRef.trim().take(80)
        require(cleanTrx.length >= 4) { "Please enter your payment Transaction ID / reference (at least 4 characters)." }

        val docId = "crd_${System.currentTimeMillis()}_${(uid.hashCode() and 0xFFFF)}"
        val payload = hashMapOf<String, Any>(
            "submittedByUid" to uid,
            "submittedByName" to cleanName,
            "countryCode" to cleanCountry,
            "paymentMethod" to cleanMethod,
            "amountLabel" to cleanAmount,
            "creditsRequested" to CREDIT_PACK_AMOUNT,
            "transactionRef" to cleanTrx,
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_CREDIT_ORDERS).document(docId).set(payload).await()
        Result.success(
            CreditTopUpOrder(
                id = docId,
                submittedByUid = uid,
                submittedByName = cleanName,
                countryCode = cleanCountry,
                paymentMethod = cleanMethod,
                amountLabel = cleanAmount,
                creditsRequested = CREDIT_PACK_AMOUNT,
                transactionRef = cleanTrx,
                status = "pending",
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.CREATE, COLLECTION_CREDIT_ORDERS)
        Result.failure(Exception(msg, e))
    }

    suspend fun fetchSubscriptionOnce(userId: String): Result<UserEntitlement?> = try {
        val doc = db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(SUBCOLLECTION_SUBSCRIPTION)
            .document(DOC_ENTITLEMENT)
            .get()
            .await()
        if (!doc.exists()) {
            Result.success(null)
        } else {
            val planType = doc.getString("planType")?.takeIf {
                it in listOf("free", "monthly", "lifetime", "ad_monthly")
            } ?: "free"
            val credits = (doc.getLong("aiCredits") ?: FREE_AI_CREDITS.toLong()).toInt().coerceIn(0, 10_000)
            val expires = (doc.getLong("proExpiresAtMs") ?: 0L).coerceAtLeast(0L)
            val resetAt = (doc.getLong("creditsResetAtMs") ?: (System.currentTimeMillis() + MONTH_MILLIS)).coerceAtLeast(0L)
            val adsWatched = (doc.getLong("adsWatched") ?: 0L).toInt().coerceIn(0, 5)
            val payMethod = doc.getString("paymentMethod").orEmpty()
            val country = doc.getString("countryCode").orEmpty()
            Result.success(
                UserEntitlement(
                    planType = planType,
                    aiCredits = credits,
                    proExpiresAtMs = expires,
                    creditsResetAtMs = resetAt,
                    adsWatched = adsWatched,
                    paymentMethod = payMethod,
                    countryCode = country,
                ),
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.GET, "$COLLECTION_USERS/$userId/$SUBCOLLECTION_SUBSCRIPTION/$DOC_ENTITLEMENT")
        Result.failure(Exception(msg, e))
    }

    suspend fun adminApproveCreditOrder(
        order: CreditTopUpOrder,
        adminMessage: String?,
    ): Result<Int> = try {
        requireUid()
        val orderRef = db.collection(COLLECTION_CREDIT_ORDERS).document(order.id)
        val subRef = db.collection(COLLECTION_USERS)
            .document(order.submittedByUid)
            .collection(SUBCOLLECTION_SUBSCRIPTION)
            .document(DOC_ENTITLEMENT)

        val cleanMsg = adminMessage?.trim()?.takeIf { it.isNotBlank() }?.take(300)
            ?: "Payment verified (${order.transactionRef})! +${order.creditsRequested} AI credits added to your account."

        val finalBalance = db.runTransaction { tx ->
            val orderSnap = tx.get(orderRef)
            val subSnap = tx.get(subRef)
            val now = System.currentTimeMillis()
            val curCredits = (subSnap.getLong("aiCredits") ?: FREE_AI_CREDITS.toLong()).toInt().coerceIn(0, 10_000)

            val currentStatus = orderSnap.getString("status") ?: "pending"
            if (currentStatus == "approved") {
                return@runTransaction curCredits
            }

            val newCredits = (curCredits + order.creditsRequested).coerceAtMost(10_000)

            tx.update(
                orderRef,
                mapOf(
                    "status" to "approved",
                    "adminMessage" to cleanMsg,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            if (subSnap.exists()) {
                val existingPlan = subSnap.getString("planType")?.takeIf {
                    it in listOf("free", "monthly", "lifetime", "ad_monthly")
                } ?: "free"
                val entFull = hashMapOf<String, Any?>(
                    "planType" to existingPlan,
                    "aiCredits" to newCredits,
                    "proExpiresAtMs" to (subSnap.getLong("proExpiresAtMs") ?: 0L).coerceAtLeast(0L),
                    "creditsResetAtMs" to (subSnap.getLong("creditsResetAtMs") ?: (now + MONTH_MILLIS)).coerceAtLeast(0L),
                    "adsWatched" to (subSnap.getLong("adsWatched") ?: 0L).toInt().coerceIn(0, 5),
                    "paymentMethod" to subSnap.getString("paymentMethod")?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
                    "countryCode" to (subSnap.getString("countryCode")?.trim()?.take(8)?.takeIf { it.isNotEmpty() } ?: order.countryCode.take(8).ifBlank { "US" }),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                tx.set(subRef, entFull)
            } else {
                val entCreate = hashMapOf<String, Any>(
                    "planType" to "free",
                    "aiCredits" to newCredits,
                    "proExpiresAtMs" to 0L,
                    "creditsResetAtMs" to (now + MONTH_MILLIS),
                    "adsWatched" to 0,
                    "countryCode" to order.countryCode.take(8).ifBlank { "US" },
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                tx.set(subRef, entCreate)
            }
            newCredits
        }.await()
        Result.success(finalBalance)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_CREDIT_ORDERS/${order.id}")
        Result.failure(Exception(msg, e))
    }

    suspend fun adminDeclineCreditOrder(orderId: String, adminMessage: String?): Result<Unit> = try {
        requireUid()
        val cleanMsg = adminMessage?.trim()?.takeIf { it.isNotBlank() }?.take(300)
            ?: "Transaction reference could not be verified. Please double-check your TrxID and try again."
        db.collection(COLLECTION_CREDIT_ORDERS).document(orderId).update(
            mapOf(
                "status" to "declined",
                "adminMessage" to cleanMsg,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_CREDIT_ORDERS/$orderId")
        Result.failure(Exception(msg, e))
    }

    suspend fun deleteCreditOrder(orderId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_CREDIT_ORDERS).document(orderId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_CREDIT_ORDERS/$orderId")
        Result.failure(Exception(msg, e))
    }

    // --- Per-User Synced Wake-Up Alarms (/users/{uid}/alarms/{alarmId}) ---
    fun cloudAlarmDocId(alarm: AlarmEntity): String {
        val keyTime = alarm.createdAt.takeIf { it > 0L } ?: alarm.id.takeIf { it > 0L } ?: System.currentTimeMillis()
        return "alarm_$keyTime"
    }

    fun observeUserAlarms(userId: String): Flow<Result<List<CloudUserAlarm>>> =
        db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(SUBCOLLECTION_ALARMS)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val label = (data["label"] as? String)?.trim().orEmpty().ifBlank { "Wake Up" }
                    val hour = (data["hour"] as? Number)?.toInt()?.coerceIn(0, 23) ?: return@mapNotNull null
                    val minute = (data["minute"] as? Number)?.toInt()?.coerceIn(0, 59) ?: return@mapNotNull null
                    CloudUserAlarm(
                        docId = doc.id,
                        label = label,
                        hour = hour,
                        minute = minute,
                        repeatDaysMask = (data["repeatDaysMask"] as? Number)?.toInt()?.coerceIn(0, 127) ?: 0,
                        enabled = (data["enabled"] as? Boolean) ?: true,
                        ringtoneUri = (data["ringtoneUri"] as? String)?.trim().orEmpty().ifBlank { "chime:sunrise" },
                        ringtoneTitle = (data["ringtoneTitle"] as? String)?.trim().orEmpty().ifBlank { "Gentle Sunrise Chime" },
                        fadeInSeconds = (data["fadeInSeconds"] as? Number)?.toInt()?.coerceIn(0, 300) ?: 0,
                        snoozeMinutes = (data["snoozeMinutes"] as? Number)?.toInt()?.coerceIn(1, 60) ?: 9,
                        vibrate = (data["vibrate"] as? Boolean) ?: true,
                        oneShotSleepWake = (data["oneShotSleepWake"] as? Boolean) ?: false,
                        challengeJson = (data["challengeJson"] as? String)?.trim().orEmpty(),
                        localCreatedAt = (data["localCreatedAt"] as? Number)?.toLong()?.coerceAtLeast(1L) ?: 1L,
                    )
                }.sortedBy { it.localCreatedAt }
                Result.success(list)
            }
            .catch { error ->
                val firestoreErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreErr != null) {
                    val friendly = handleFirestoreError(firestoreErr, OperationType.LIST, "$COLLECTION_USERS/$userId/$SUBCOLLECTION_ALARMS")
                    emit(Result.failure(Exception(friendly, firestoreErr)))
                } else if (error is CancellationException) {
                    throw error
                } else {
                    val friendly = handleFirestoreError(error, OperationType.LIST, "$COLLECTION_USERS/$userId/$SUBCOLLECTION_ALARMS")
                    emit(Result.failure(Exception(friendly, error)))
                }
            }

    suspend fun upsertUserAlarm(alarm: AlarmEntity, challengeJson: String = ""): Result<String> = try {
        val uid = requireUid()
        val docId = cloudAlarmDocId(alarm)
        val payload = hashMapOf<String, Any>(
            "label" to alarm.label.trim().take(80).ifBlank { "Wake Up" },
            "hour" to alarm.hour.coerceIn(0, 23),
            "minute" to alarm.minute.coerceIn(0, 59),
            "repeatDaysMask" to alarm.repeatDaysMask.coerceIn(0, 127),
            "enabled" to alarm.enabled,
            "ringtoneUri" to alarm.ringtoneUri.trim().take(300).ifBlank { "chime:sunrise" },
            "ringtoneTitle" to alarm.ringtoneTitle.trim().take(120).ifBlank { "Gentle Sunrise Chime" },
            "fadeInSeconds" to alarm.fadeInSeconds.coerceIn(0, 300),
            "snoozeMinutes" to alarm.snoozeMinutes.coerceIn(1, 60),
            "vibrate" to alarm.vibrate,
            "oneShotSleepWake" to alarm.isOneShotSleepWake,
            "challengeJson" to challengeJson.trim().take(3500),
            "localCreatedAt" to alarm.createdAt.coerceAtLeast(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_ALARMS)
            .document(docId)
            .set(payload)
            .await()
        Result.success(docId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_USERS/$SUBCOLLECTION_ALARMS")
        Result.failure(Exception(msg, e))
    }

    suspend fun deleteUserAlarm(alarm: AlarmEntity): Result<Unit> = try {
        val uid = requireUid()
        val docId = cloudAlarmDocId(alarm)
        db.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_ALARMS)
            .document(docId)
            .delete()
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_USERS/$SUBCOLLECTION_ALARMS")
        Result.failure(Exception(msg, e))
    }
}
