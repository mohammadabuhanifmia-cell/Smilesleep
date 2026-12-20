package com.example.data.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.CloudExploreTrack
import com.example.data.MusicRecommendation
import com.example.data.SLEEP_AVATAR_STYLES
import com.example.data.SleepCheer
import com.example.data.SleepCircleMember
import com.example.data.SleepStory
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
    val coverImageUrl: String? = null,
    val readMinutes: Int = 3,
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
        coverImageUrl = coverImageUrl?.takeIf { it.startsWith("https://") },
        readMinutes = readMinutes.coerceIn(1, 60),
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        isBundledStarter = false,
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
        const val COLLECTION_SLEEP_CIRCLE = "sleep_circle"
        const val SUBCOLLECTION_CHEERS = "cheers"
        const val COLLECTION_USERS = "users"
        const val SUBCOLLECTION_FAVORITES = "favorites"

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
     * Deletes a Nightly sleep story (admin-only per firestore.rules).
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

    // --- Sleep Circle (Real Community Leaderboard, XP & Cheers) ---

    private fun DocumentSnapshot.toSleepCircleMemberOrNull(): SleepCircleMember? {
        val name = getString("displayName")?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val avatar = getString("avatarStyle")?.takeIf { it in SLEEP_AVATAR_STYLES } ?: "moon"
        val xp = (getLong("xp") ?: 0L).coerceAtLeast(0L)
        val level = (getLong("level") ?: 1L).toInt().coerceAtLeast(1)
        val totalMinutes = (getLong("totalMinutes") ?: 0L).coerceAtLeast(0L)
        val sessionsCompleted = (getLong("sessionsCompleted") ?: 0L).toInt().coerceAtLeast(0)
        val streakDays = (getLong("streakDays") ?: 0L).toInt().coerceAtLeast(0)
        val statusNote = getString("statusNote")?.trim()?.takeIf { it.isNotBlank() } ?: "Winding down peacefully"
        val lastActiveMs = (getLong("lastActiveMs") ?: 0L).takeIf { it > 0L }
            ?: getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        val updatedAtMs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: lastActiveMs
        return SleepCircleMember(
            userId = id,
            displayName = name,
            avatarStyle = avatar,
            xp = xp,
            level = level,
            totalMinutes = totalMinutes,
            sessionsCompleted = sessionsCompleted,
            streakDays = streakDays,
            statusNote = statusNote,
            lastActiveMs = lastActiveMs,
            updatedAt = updatedAtMs,
        )
    }

    private fun DocumentSnapshot.toSleepCheerOrNull(): SleepCheer? {
        val senderUid = getString("senderUid")?.takeIf { it.isNotBlank() } ?: return null
        val senderName = getString("senderName")?.trim()?.takeIf { it.isNotBlank() } ?: "Sleeper"
        val message = getString("message")?.trim()?.takeIf { it.isNotBlank() } ?: "Sweet dreams!"
        val createdAtMs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()
        return SleepCheer(
            id = id,
            senderUid = senderUid,
            senderName = senderName,
            message = message,
            createdAt = createdAtMs,
        )
    }

    fun observeSleepCircleMembers(): Flow<Result<List<SleepCircleMember>>> =
        db.collection(COLLECTION_SLEEP_CIRCLE)
            .orderBy("xp", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snapshot ->
                val members = snapshot.documents
                    .mapNotNull { it.toSleepCircleMemberOrNull() }
                    .sortedWith(
                        compareByDescending<SleepCircleMember> { it.xp }
                            .thenByDescending { it.streakDays }
                            .thenByDescending { it.totalMinutes },
                    )
                Result.success(members)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val friendly = handleFirestoreError(error, OperationType.LIST, COLLECTION_SLEEP_CIRCLE)
                emit(Result.failure(Exception(friendly, error)))
            }

    fun observeMyCheers(userId: String): Flow<Result<List<SleepCheer>>> =
        db.collection(COLLECTION_SLEEP_CIRCLE)
            .document(userId)
            .collection(SUBCOLLECTION_CHEERS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { snapshot ->
                val cheers = snapshot.documents.mapNotNull { it.toSleepCheerOrNull() }
                Result.success(cheers)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val friendly = handleFirestoreError(error, OperationType.LIST, "$COLLECTION_SLEEP_CIRCLE/$userId/$SUBCOLLECTION_CHEERS")
                emit(Result.failure(Exception(friendly, error)))
            }

    suspend fun upsertSleepCircleMember(member: SleepCircleMember): Result<Unit> = try {
        val uid = requireUid()
        require(uid == member.userId) { "You can only update your own Sleep Circle profile." }
        val cleanName = member.displayName.trim().ifBlank { "Sleeper" }.take(60)
        val cleanAvatar = if (member.avatarStyle in SLEEP_AVATAR_STYLES) member.avatarStyle else "moon"
        val cleanNote = member.statusNote.trim().ifBlank { "Winding down peacefully" }.take(120)
        val payload = mapOf(
            "displayName" to cleanName,
            "avatarStyle" to cleanAvatar,
            "xp" to member.xp.coerceIn(0L, 1_000_000L),
            "level" to member.level.coerceIn(1, 500),
            "totalMinutes" to member.totalMinutes.coerceIn(0L, 5_000_000L),
            "sessionsCompleted" to member.sessionsCompleted.coerceIn(0, 100_000),
            "streakDays" to member.streakDays.coerceIn(0, 36_500),
            "statusNote" to cleanNote,
            "lastActiveMs" to System.currentTimeMillis(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_SLEEP_CIRCLE).document(uid).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: Exception) {
        val msg = handleFirestoreError(e, OperationType.WRITE, COLLECTION_SLEEP_CIRCLE)
        Result.failure(Exception(msg, e))
    }

    suspend fun sendSleepCheer(
        targetUserId: String,
        senderName: String,
        message: String,
    ): Result<Unit> = try {
        val uid = requireUid()
        require(uid != targetUserId) { "You can cheer other sleepers in the circle." }
        val cleanName = senderName.trim().ifBlank { "Sleeper" }.take(60)
        val cleanMsg = message.trim().ifBlank { "Sweet dreams tonight!" }.take(140)
        val payload = mapOf(
            "senderUid" to uid,
            "senderName" to cleanName,
            "message" to cleanMsg,
            "createdAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_SLEEP_CIRCLE)
            .document(targetUserId)
            .collection(SUBCOLLECTION_CHEERS)
            .document(uid)
            .set(payload)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: Exception) {
        val safeUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: "me"
        val msg = handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_SLEEP_CIRCLE/$targetUserId/$SUBCOLLECTION_CHEERS/$safeUid")
        Result.failure(Exception(msg, e))
    }
}
