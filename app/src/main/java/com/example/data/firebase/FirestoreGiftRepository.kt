package com.example.data.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.PRO_GIFT_CARD_IMAGE_URL
import com.example.data.ProGift
import com.example.data.aiCreditImageForAmount
import com.example.data.sperxGiftImageForAmount
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class ProGiftDoc(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderHandle: String = "",
    val senderAvatarBase64: String? = null,
    val recipientUid: String = "",
    val recipientName: String = "",
    val recipientHandle: String = "",
    val planType: String = "monthly",
    val giftCategory: String = "pro",
    val giftAmount: Long = 0L,
    val giftName: String = "Pro Subscription",
    val giftImageUrl: String = PRO_GIFT_CARD_IMAGE_URL,
    val message: String = "",
    val status: String = "sent",
    val openedAtMs: Long = 0L,
    val redeemedAtMs: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(snapshot: DocumentSnapshot? = null): ProGift {
        val created = snapshot?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: createdAt
        val updated = snapshot?.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: updatedAt
        val safeCategory = when (giftCategory) {
            "ai_credits", "sperx" -> giftCategory
            else -> "pro"
        }
        val safePlan = when (planType) {
            "lifetime", "credits", "sperx" -> planType
            else -> "monthly"
        }
        return ProGift(
            id = id,
            senderUid = senderUid,
            senderName = senderName.ifBlank { "Smilesleep Friend" },
            senderHandle = senderHandle,
            senderAvatarBase64 = senderAvatarBase64?.takeIf { it.isNotBlank() },
            recipientUid = recipientUid,
            recipientName = recipientName.ifBlank { "Friend" },
            recipientHandle = recipientHandle,
            planType = safePlan,
            giftCategory = safeCategory,
            giftAmount = giftAmount.coerceAtLeast(0L),
            giftName = giftName.ifBlank { "Pro Subscription" },
            giftImageUrl = giftImageUrl.takeIf { it.startsWith("https://") } ?: PRO_GIFT_CARD_IMAGE_URL,
            message = message,
            status = when (status) {
                "opened", "redeemed" -> status
                else -> "sent"
            },
            openedAtMs = openedAtMs.coerceAtLeast(0L),
            redeemedAtMs = redeemedAtMs.coerceAtLeast(0L),
            createdAt = created?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAt = updated?.toDate()?.time ?: System.currentTimeMillis(),
        )
    }
}

class FirestoreGiftRepository(context: Context) {
    private val appContext = context.applicationContext
    private val databaseId: String = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }

    companion object {
        const val COLLECTION_PRO_GIFTS = "pro_gifts"
    }

    private fun requireUid(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to send or receive gifts.")

    fun observeReceivedGifts(recipientUid: String): Flow<Result<List<ProGift>>> =
        db.collection(COLLECTION_PRO_GIFTS)
            .whereEqualTo("recipientUid", recipientUid)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { doc ->
                    doc.toObject(ProGiftDoc::class.java)?.copy(id = doc.id)?.toDomain(doc)
                }.sortedByDescending { it.createdAt }
                Result.success(list)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(Result.failure(e))
            }

    fun observeSentGifts(senderUid: String): Flow<Result<List<ProGift>>> =
        db.collection(COLLECTION_PRO_GIFTS)
            .whereEqualTo("senderUid", senderUid)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { doc ->
                    doc.toObject(ProGiftDoc::class.java)?.copy(id = doc.id)?.toDomain(doc)
                }.sortedByDescending { it.createdAt }
                Result.success(list)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(Result.failure(e))
            }

    suspend fun sendProGift(
        senderName: String,
        senderHandle: String,
        senderAvatarBase64: String?,
        recipientUid: String,
        recipientName: String,
        recipientHandle: String,
        planType: String,
        message: String,
        giftCategory: String = "pro",
        giftAmount: Long = 0L,
    ): Result<ProGift> = try {
        val uid = requireUid()
        require(recipientUid.isNotBlank()) { "Choose a friend to receive this gift." }
        require(recipientUid != uid) { "You cannot send a gift to yourself." }
        val safeCategory = when (giftCategory) {
            "ai_credits", "sperx" -> giftCategory
            else -> "pro"
        }
        val safeAmount = giftAmount.coerceIn(0L, 100_000L)
        val normalizedPlan = when (safeCategory) {
            "ai_credits" -> "credits"
            "sperx" -> "sperx"
            else -> if (planType == "lifetime") "lifetime" else "monthly"
        }
        val resolvedName = when (safeCategory) {
            "ai_credits" -> "$safeAmount AI Credits"
            "sperx" -> "$safeAmount Sperx"
            else -> "Pro Subscription"
        }
        val resolvedImage = when (safeCategory) {
            "ai_credits" -> aiCreditImageForAmount(safeAmount)
            "sperx" -> sperxGiftImageForAmount(safeAmount)
            else -> PRO_GIFT_CARD_IMAGE_URL
        }
        val cleanMsg = message.trim().take(500)
        val giftId = "gift_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val payload = hashMapOf<String, Any>(
            "senderUid" to uid,
            "senderName" to senderName.trim().ifBlank { "Smilesleep Friend" }.take(100),
            "senderHandle" to senderHandle.trim().take(40),
            "recipientUid" to recipientUid.trim().take(128),
            "recipientName" to recipientName.trim().ifBlank { "Friend" }.take(100),
            "recipientHandle" to recipientHandle.trim().take(40),
            "planType" to normalizedPlan,
            "giftCategory" to safeCategory,
            "giftAmount" to safeAmount,
            "giftName" to resolvedName,
            "giftImageUrl" to resolvedImage,
            "message" to cleanMsg,
            "status" to "sent",
            "openedAtMs" to 0L,
            "redeemedAtMs" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        // Store compressed profile avatar directly alongside live lookup fallback
        val compactAvatar = senderAvatarBase64?.takeIf { it.isNotBlank() && it.length <= 235_000 }
        if (compactAvatar != null) {
            payload["senderAvatarBase64"] = compactAvatar
        }
        db.collection(COLLECTION_PRO_GIFTS).document(giftId).set(payload).await()
        FirestoreQuotaGuard.markWriteSucceeded()
        Result.success(
            ProGift(
                id = giftId,
                senderUid = uid,
                senderName = payload["senderName"] as String,
                senderHandle = payload["senderHandle"] as String,
                senderAvatarBase64 = compactAvatar,
                recipientUid = payload["recipientUid"] as String,
                recipientName = payload["recipientName"] as String,
                recipientHandle = payload["recipientHandle"] as String,
                planType = normalizedPlan,
                giftCategory = safeCategory,
                giftAmount = safeAmount,
                giftName = resolvedName,
                giftImageUrl = resolvedImage,
                message = cleanMsg,
                status = "sent",
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (FirestoreQuotaGuard.isQuotaError(e)) {
            FirestoreQuotaGuard.markQuotaExceeded()
        }
        val friendly = when {
            FirestoreQuotaGuard.isQuotaError(e) ->
                "Cloud write limit reached temporarily. Please wait a minute and try again."
            e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true ->
                "Please sign in again or check recipient details."
            e.message?.contains("UNAVAILABLE", ignoreCase = true) == true ||
                e.message?.contains("DEADLINE_EXCEEDED", ignoreCase = true) == true ->
                "Could not reach server. Please check your internet connection."
            else -> e.message?.takeIf { it.isNotBlank() } ?: "Could not send gift. Please try again."
        }
        Result.failure(IllegalStateException(friendly, e))
    }

    suspend fun markGiftOpened(giftId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_PRO_GIFTS).document(giftId).update(
            mapOf(
                "status" to "opened",
                "openedAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun markGiftRedeemed(giftId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_PRO_GIFTS).document(giftId).update(
            mapOf(
                "status" to "redeemed",
                "redeemedAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
