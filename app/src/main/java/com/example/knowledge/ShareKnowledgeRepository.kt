package com.example.knowledge

import android.content.Context
import com.example.R
import com.example.data.ArenaUserProfile
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ShareKnowledgeRepository(context: Context) {
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id),
    )

    fun observeItems(): Flow<Result<List<SharedKnowledgeItem>>> = callbackFlow {
        val listener = firestore.collection(COLLECTION_SHARED_KNOWLEDGE)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    val friendly = handleFirestoreError(
                        error,
                        OperationType.LIST,
                        COLLECTION_SHARED_KNOWLEDGE,
                    )
                    trySend(Result.failure(IllegalStateException(friendly)))
                    return@addSnapshotListener
                }
                val items = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toSharedKnowledgeItem()
                }
                trySend(Result.success(items))
            }
        awaitClose { listener.remove() }
    }

    suspend fun publishItem(
        user: FirebaseUser,
        profile: ArenaUserProfile?,
        parsedLink: ParsedYouTubeLink,
        title: String,
        valuableNote: String,
        category: String,
    ): Result<String> {
        val safeTitle = title.trim().take(160)
        val safeNote = valuableNote.trim().take(600)
        val safeCategory = if (category in KNOWLEDGE_CATEGORIES) category else "Other"

        if (safeTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a title for this video."))
        }
        if (safeNote.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please share what you found valuable."))
        }
        if (!YouTubeUrlParser.isValidVideoId(parsedLink.videoId)) {
            return Result.failure(IllegalArgumentException("Invalid YouTube video ID."))
        }

        val docId = "sk_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        val displayName = profile?.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: user.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: "Smilesleep Member"
        val handle = profile?.handle?.trim().orEmpty().take(40)

        val payload = hashMapOf<String, Any>(
            "videoId" to parsedLink.videoId,
            "youtubeUrl" to parsedLink.normalizedUrl,
            "isShort" to parsedLink.isShort,
            "title" to safeTitle,
            "valuableNote" to safeNote,
            "category" to safeCategory,
            "authorUid" to user.uid,
            "authorName" to displayName.take(80),
            "authorHandle" to handle,
            "authorIsPro" to (profile?.isPro == true),
            "viewCount" to 0L,
            "viewedByUids" to emptyList<String>(),
            "lovedByUids" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )

        profile?.avatarBase64?.takeIf { it.isNotBlank() && it.length <= 239_000 }?.let {
            payload["authorAvatarBase64"] = it
        }
        profile?.proRingStyle?.takeIf { it in VALID_RINGS }?.let {
            payload["authorProRingStyle"] = it
        }
        profile?.proAnimStyle?.takeIf { it in VALID_ANIMS }?.let {
            payload["authorProAnimStyle"] = it
        }
        profile?.avatarDecorationUrl?.takeIf { it.startsWith("https://") }?.let {
            payload["authorAvatarDecorationUrl"] = it
        }
        profile?.nameplateUrl?.takeIf { it.startsWith("https://") }?.let {
            payload["authorNameplateUrl"] = it
        }

        return try {
            firestore.collection(COLLECTION_SHARED_KNOWLEDGE)
                .document(docId)
                .set(payload)
                .await()
            Result.success(docId)
        } catch (e: Exception) {
            val friendly = handleFirestoreError(
                e,
                OperationType.CREATE,
                "$COLLECTION_SHARED_KNOWLEDGE/$docId",
            )
            Result.failure(IllegalStateException(friendly))
        }
    }

    suspend fun recordUniqueView(itemId: String, uid: String): Result<Boolean> {
        if (itemId.isBlank() || uid.isBlank()) return Result.success(false)
        val docRef = firestore.collection(COLLECTION_SHARED_KNOWLEDGE).document(itemId)
        return try {
            val recorded = firestore.runTransaction { txn ->
                val snap = txn.get(docRef)
                if (!snap.exists()) return@runTransaction false
                val rawViewed = snap.get("viewedByUids") as? List<*>
                val viewedUids = rawViewed?.mapNotNull { it as? String } ?: emptyList()
                if (uid in viewedUids) return@runTransaction false
                val currentViews = snap.getLong("viewCount") ?: 0L
                txn.update(
                    docRef,
                    mapOf(
                        "viewedByUids" to (viewedUids + uid),
                        "viewCount" to (currentViews + 1L),
                    ),
                )
                true
            }.await()
            Result.success(recorded)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_SHARED_KNOWLEDGE/$itemId")
            Result.failure(e)
        }
    }

    suspend fun toggleLove(itemId: String, uid: String, currentlyLoved: Boolean): Result<Unit> {
        if (itemId.isBlank() || uid.isBlank()) return Result.failure(IllegalArgumentException("Sign in first"))
        return try {
            val op = if (currentlyLoved) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
            firestore.collection(COLLECTION_SHARED_KNOWLEDGE)
                .document(itemId)
                .update("lovedByUids", op)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            val friendly = handleFirestoreError(
                e,
                OperationType.UPDATE,
                "$COLLECTION_SHARED_KNOWLEDGE/$itemId",
            )
            Result.failure(IllegalStateException(friendly))
        }
    }

    suspend fun deleteItem(itemId: String): Result<Unit> {
        if (itemId.isBlank()) return Result.failure(IllegalArgumentException("Missing item ID"))
        return try {
            firestore.collection(COLLECTION_SHARED_KNOWLEDGE)
                .document(itemId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            val friendly = handleFirestoreError(
                e,
                OperationType.DELETE,
                "$COLLECTION_SHARED_KNOWLEDGE/$itemId",
            )
            Result.failure(IllegalStateException(friendly))
        }
    }

    private fun DocumentSnapshot.toSharedKnowledgeItem(): SharedKnowledgeItem? {
        val videoId = getString("videoId")?.trim().orEmpty()
        if (!YouTubeUrlParser.isValidVideoId(videoId)) return null
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val rawViewed = get("viewedByUids") as? List<*>
        val viewedUids = rawViewed?.mapNotNull { it as? String } ?: emptyList()
        val rawLoved = get("lovedByUids") as? List<*>
        val lovedUids = rawLoved?.mapNotNull { it as? String } ?: emptyList()

        return SharedKnowledgeItem(
            id = id,
            videoId = videoId,
            youtubeUrl = getString("youtubeUrl").orEmpty().ifBlank {
                "https://www.youtube.com/watch?v=$videoId"
            },
            shortVideo = getBoolean("isShort") ?: false,
            title = getString("title").orEmpty(),
            valuableNote = getString("valuableNote").orEmpty(),
            category = getString("category").orEmpty().ifBlank { "Learning" },
            authorUid = getString("authorUid").orEmpty(),
            authorName = getString("authorName").orEmpty().ifBlank { "Member" },
            authorHandle = getString("authorHandle").orEmpty(),
            authorAvatarBase64 = getString("authorAvatarBase64"),
            authorIsPro = getBoolean("authorIsPro") ?: false,
            authorProRingStyle = getString("authorProRingStyle").orEmpty().ifBlank { "classic" },
            authorProAnimStyle = getString("authorProAnimStyle").orEmpty().ifBlank { "none" },
            authorAvatarDecorationUrl = getString("authorAvatarDecorationUrl"),
            authorNameplateUrl = getString("authorNameplateUrl"),
            viewCount = getLong("viewCount") ?: 0L,
            viewedByUids = viewedUids,
            lovedByUids = lovedUids,
            createdAtMs = createdTs?.toDate()?.time ?: 0L,
            updatedAtMs = updatedTs?.toDate()?.time ?: 0L,
        )
    }

    companion object {
        const val COLLECTION_SHARED_KNOWLEDGE = "shared_knowledge"
        private val VALID_RINGS = setOf("classic", "aurora", "royal_gold", "neon_emerald", "cosmic_rose")
        private val VALID_ANIMS = setOf("none", "pulse", "orbit", "float")
    }
}
