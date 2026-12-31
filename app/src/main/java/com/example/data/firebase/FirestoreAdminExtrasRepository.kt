package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.AdminTargetedNotification
import com.example.data.PaymentControlFlags
import com.example.data.RoboActionButton
import com.example.data.RoboBroadcast
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository for Admin Studio extensions:
 * - `robo_broadcasts`: Cross-device official Robo channel broadcasts with interactive buttons.
 * - `admin_notifications`: Cross-device targeted notifications (Everyone / User / Country).
 * - `app_config/payment_controls`: Global Online & Local payment kill-switches (Card always on).
 */
class FirestoreAdminExtrasRepository(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val databaseId: String = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }

    private fun requireAdminUid(): String {
        return Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in as an Admin first.")
    }

    // -------------------------------------------------------------------------
    // ROBO BROADCASTS
    // -------------------------------------------------------------------------

    fun observeRoboBroadcasts(): Flow<List<RoboBroadcast>> = callbackFlow {
        val reg = db.collection(COLLECTION_ROBO_BROADCASTS)
            .orderBy("createdAtMs", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty().mapNotNull { it.toRoboBroadcast() }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun fetchLatestRoboBroadcasts(limit: Long = 30): Result<List<RoboBroadcast>> = try {
        val snap = db.collection(COLLECTION_ROBO_BROADCASTS)
            .orderBy("createdAtMs", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()
        Result.success(snap.documents.mapNotNull { it.toRoboBroadcast() })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun publishRoboBroadcast(
        message: String,
        imageUrl: String,
        tag: String,
        buttons: List<RoboActionButton>,
        audienceType: String,
        targetCountryCode: String,
    ): Result<RoboBroadcast> = try {
        val uid = requireAdminUid()
        val cleanMessage = message.trim().take(1500)
        require(cleanMessage.isNotEmpty()) { "Broadcast message cannot be empty." }
        val cleanImage = imageUrl.trim()
        require(cleanImage.isEmpty() || FirestoreExploreRepository.isValidHttpsUrl(cleanImage)) {
            "Image URL must start with https://"
        }
        val cleanTag = tag.trim().take(28)
        val cleanAudience = if (audienceType == RoboBroadcast.AUDIENCE_COUNTRY) {
            RoboBroadcast.AUDIENCE_COUNTRY
        } else {
            RoboBroadcast.AUDIENCE_ALL
        }
        val cleanCountry = if (cleanAudience == RoboBroadcast.AUDIENCE_COUNTRY) {
            targetCountryCode.trim().uppercase().take(8)
        } else {
            ""
        }
        require(cleanAudience != RoboBroadcast.AUDIENCE_COUNTRY || cleanCountry.length in 2..8) {
            "Select a valid target country."
        }
        val cleanButtons = buttons.mapNotNull { it.normalized() }.take(RoboBroadcast.MAX_BUTTONS)
        val buttonMaps = cleanButtons.map { btn ->
            mapOf(
                "label" to btn.label,
                "target" to btn.target,
                "isExternal" to btn.isExternal,
            )
        }
        val nowMs = System.currentTimeMillis()
        val ref = db.collection(COLLECTION_ROBO_BROADCASTS).document()
        val payload = mapOf(
            "message" to cleanMessage,
            "imageUrl" to cleanImage,
            "tag" to cleanTag,
            "buttons" to buttonMaps,
            "audienceType" to cleanAudience,
            "targetCountryCode" to cleanCountry,
            "createdBy" to uid,
            "createdAtMs" to nowMs,
            "createdAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        Result.success(
            RoboBroadcast(
                id = ref.id,
                message = cleanMessage,
                imageUrl = cleanImage,
                tag = cleanTag,
                buttons = cleanButtons,
                audienceType = cleanAudience,
                targetCountryCode = cleanCountry,
                createdBy = uid,
                createdAtMs = nowMs,
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteRoboBroadcast(broadcastId: String): Result<Unit> = try {
        requireAdminUid()
        db.collection(COLLECTION_ROBO_BROADCASTS).document(broadcastId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // ADMIN TARGETED NOTIFICATIONS
    // -------------------------------------------------------------------------

    fun observeAdminNotificationsForAdmin(): Flow<List<AdminTargetedNotification>> = callbackFlow {
        val reg = db.collection(COLLECTION_ADMIN_NOTIFICATIONS)
            .orderBy("createdAtMs", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty().mapNotNull { it.toAdminNotification() }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAdminNotificationsForUser(uid: String, isAdmin: Boolean): Flow<List<AdminTargetedNotification>> {
        if (isAdmin) return observeAdminNotificationsForAdmin()
        return callbackFlow {
            var globalList: List<AdminTargetedNotification> = emptyList()
            var countryList: List<AdminTargetedNotification> = emptyList()
            var userList: List<AdminTargetedNotification> = emptyList()

            fun emitMerged() {
                val merged = (globalList + countryList + userList)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAtMs }
                trySend(merged)
            }

            val rAll = db.collection(COLLECTION_ADMIN_NOTIFICATIONS)
                .whereEqualTo("audienceType", AdminTargetedNotification.AUDIENCE_ALL)
                .limit(30)
                .addSnapshotListener { snap, _ ->
                    globalList = snap?.documents.orEmpty().mapNotNull { it.toAdminNotification() }
                    emitMerged()
                }
            val rCountry = db.collection(COLLECTION_ADMIN_NOTIFICATIONS)
                .whereEqualTo("audienceType", AdminTargetedNotification.AUDIENCE_COUNTRY)
                .limit(30)
                .addSnapshotListener { snap, _ ->
                    countryList = snap?.documents.orEmpty().mapNotNull { it.toAdminNotification() }
                    emitMerged()
                }
            val rUser = db.collection(COLLECTION_ADMIN_NOTIFICATIONS)
                .whereEqualTo("targetUid", uid)
                .limit(30)
                .addSnapshotListener { snap, _ ->
                    userList = snap?.documents.orEmpty().mapNotNull { it.toAdminNotification() }
                    emitMerged()
                }
            awaitClose {
                rAll.remove()
                rCountry.remove()
                rUser.remove()
            }
        }
    }

    suspend fun fetchMatchingAdminNotifications(
        uid: String?,
        countryCode: String,
    ): Result<List<AdminTargetedNotification>> = try {
        val merged = linkedMapOf<String, AdminTargetedNotification>()
        val allSnap = db.collection(COLLECTION_ADMIN_NOTIFICATIONS)
            .whereEqualTo("audienceType", AdminTargetedNotification.AUDIENCE_ALL)
            .limit(25)
            .get()
            .await()
        allSnap.documents.mapNotNull { it.toAdminNotification() }.forEach { merged[it.id] = it }

        if (countryCode.isNotBlank()) {
            val countrySnap = db.collection(COLLECTION_ADMIN_NOTIFICATIONS)
                .whereEqualTo("audienceType", AdminTargetedNotification.AUDIENCE_COUNTRY)
                .whereEqualTo("targetCountryCode", countryCode.trim().uppercase())
                .limit(25)
                .get()
                .await()
            countrySnap.documents.mapNotNull { it.toAdminNotification() }.forEach { merged[it.id] = it }
        }

        if (!uid.isNullOrBlank()) {
            val userSnap = db.collection(COLLECTION_ADMIN_NOTIFICATIONS)
                .whereEqualTo("targetUid", uid)
                .limit(25)
                .get()
                .await()
            userSnap.documents.mapNotNull { it.toAdminNotification() }.forEach { merged[it.id] = it }
        }

        Result.success(merged.values.sortedByDescending { it.createdAtMs })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun publishAdminNotification(
        title: String,
        message: String,
        imageUrl: String,
        audienceType: String,
        targetUid: String,
        targetDisplayName: String,
        targetCountryCode: String,
    ): Result<AdminTargetedNotification> = try {
        val uid = requireAdminUid()
        val cleanTitle = title.trim().take(100)
        val cleanMessage = message.trim().take(600)
        require(cleanTitle.isNotEmpty()) { "Notification title is required." }
        require(cleanMessage.isNotEmpty()) { "Notification message is required." }
        val cleanImage = imageUrl.trim()
        require(cleanImage.isEmpty() || FirestoreExploreRepository.isValidHttpsUrl(cleanImage)) {
            "Image URL must start with https://"
        }
        val cleanAudience = when (audienceType) {
            AdminTargetedNotification.AUDIENCE_USER -> AdminTargetedNotification.AUDIENCE_USER
            AdminTargetedNotification.AUDIENCE_COUNTRY -> AdminTargetedNotification.AUDIENCE_COUNTRY
            else -> AdminTargetedNotification.AUDIENCE_ALL
        }
        val cleanTargetUid = if (cleanAudience == AdminTargetedNotification.AUDIENCE_USER) targetUid.trim().take(128) else ""
        val cleanTargetName = if (cleanAudience == AdminTargetedNotification.AUDIENCE_USER) targetDisplayName.trim().take(80) else ""
        val cleanCountry = if (cleanAudience == AdminTargetedNotification.AUDIENCE_COUNTRY) targetCountryCode.trim().uppercase().take(8) else ""
        require(cleanAudience != AdminTargetedNotification.AUDIENCE_USER || cleanTargetUid.isNotEmpty()) {
            "Pick a specific user from the directory."
        }
        require(cleanAudience != AdminTargetedNotification.AUDIENCE_COUNTRY || cleanCountry.length in 2..8) {
            "Select a valid target country."
        }

        val nowMs = System.currentTimeMillis()
        val ref = db.collection(COLLECTION_ADMIN_NOTIFICATIONS).document()
        val payload = mapOf(
            "title" to cleanTitle,
            "message" to cleanMessage,
            "imageUrl" to cleanImage,
            "audienceType" to cleanAudience,
            "targetUid" to cleanTargetUid,
            "targetDisplayName" to cleanTargetName,
            "targetCountryCode" to cleanCountry,
            "createdBy" to uid,
            "createdAtMs" to nowMs,
            "createdAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        Result.success(
            AdminTargetedNotification(
                id = ref.id,
                title = cleanTitle,
                message = cleanMessage,
                imageUrl = cleanImage,
                audienceType = cleanAudience,
                targetUid = cleanTargetUid,
                targetDisplayName = cleanTargetName,
                targetCountryCode = cleanCountry,
                createdBy = uid,
                createdAtMs = nowMs,
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteAdminNotification(notificationId: String): Result<Unit> = try {
        requireAdminUid()
        db.collection(COLLECTION_ADMIN_NOTIFICATIONS).document(notificationId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // PAYMENT CONTROLS (`app_config/payment_controls`)
    // -------------------------------------------------------------------------

    fun observePaymentControls(): Flow<PaymentControlFlags> = callbackFlow {
        val reg = db.collection(COLLECTION_APP_CONFIG)
            .document(DOC_PAYMENT_CONTROLS)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                if (snap != null && snap.exists()) {
                    trySend(snap.toPaymentControlFlags())
                } else {
                    trySend(PaymentControlFlags())
                }
            }
        awaitClose { reg.remove() }
    }

    suspend fun updatePaymentControls(
        onlinePaymentEnabled: Boolean,
        localPaymentEnabled: Boolean,
    ): Result<PaymentControlFlags> = try {
        val uid = requireAdminUid()
        val nowMs = System.currentTimeMillis()
        val payload = mapOf(
            "onlinePaymentEnabled" to onlinePaymentEnabled,
            "localPaymentEnabled" to localPaymentEnabled,
            "updatedAtMs" to nowMs,
            "updatedBy" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_APP_CONFIG)
            .document(DOC_PAYMENT_CONTROLS)
            .set(payload)
            .await()
        Result.success(
            PaymentControlFlags(
                onlinePaymentEnabled = onlinePaymentEnabled,
                localPaymentEnabled = localPaymentEnabled,
                updatedAtMs = nowMs,
                updatedBy = uid,
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun DocumentSnapshot.toRoboBroadcast(): RoboBroadcast? {
        val msg = getString("message")?.trim().orEmpty()
        if (msg.isEmpty()) return null
        val rawButtons = get("buttons") as? List<*>
        val parsedButtons = rawButtons.orEmpty().mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            RoboActionButton(
                label = (m["label"] as? String).orEmpty(),
                target = (m["target"] as? String).orEmpty(),
                isExternal = (m["isExternal"] as? Boolean) ?: false,
            ).normalized()
        }.take(RoboBroadcast.MAX_BUTTONS)
        val tsMs = getLong("createdAtMs")
            ?: getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: 0L
        return RoboBroadcast(
            id = id,
            message = msg,
            imageUrl = getString("imageUrl")?.trim().orEmpty(),
            tag = getString("tag")?.trim().orEmpty(),
            buttons = parsedButtons,
            audienceType = getString("audienceType")?.trim().orEmpty().ifBlank { RoboBroadcast.AUDIENCE_ALL },
            targetCountryCode = getString("targetCountryCode")?.trim().orEmpty().uppercase(),
            createdBy = getString("createdBy").orEmpty(),
            createdAtMs = tsMs,
        )
    }

    private fun DocumentSnapshot.toAdminNotification(): AdminTargetedNotification? {
        val title = getString("title")?.trim().orEmpty()
        val msg = getString("message")?.trim().orEmpty()
        if (title.isEmpty() || msg.isEmpty()) return null
        val tsMs = getLong("createdAtMs")
            ?: getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: 0L
        return AdminTargetedNotification(
            id = id,
            title = title,
            message = msg,
            imageUrl = getString("imageUrl")?.trim().orEmpty(),
            audienceType = getString("audienceType")?.trim().orEmpty().ifBlank { AdminTargetedNotification.AUDIENCE_ALL },
            targetUid = getString("targetUid")?.trim().orEmpty(),
            targetDisplayName = getString("targetDisplayName")?.trim().orEmpty(),
            targetCountryCode = getString("targetCountryCode")?.trim().orEmpty().uppercase(),
            createdBy = getString("createdBy").orEmpty(),
            createdAtMs = tsMs,
        )
    }

    private fun DocumentSnapshot.toPaymentControlFlags(): PaymentControlFlags {
        val tsMs = getLong("updatedAtMs")
            ?: getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: 0L
        return PaymentControlFlags(
            onlinePaymentEnabled = getBoolean("onlinePaymentEnabled") ?: true,
            localPaymentEnabled = getBoolean("localPaymentEnabled") ?: true,
            updatedAtMs = tsMs,
            updatedBy = getString("updatedBy").orEmpty(),
        )
    }

    companion object {
        const val COLLECTION_ROBO_BROADCASTS = "robo_broadcasts"
        const val COLLECTION_ADMIN_NOTIFICATIONS = "admin_notifications"
        const val COLLECTION_APP_CONFIG = "app_config"
        const val DOC_PAYMENT_CONTROLS = "payment_controls"
    }
}
