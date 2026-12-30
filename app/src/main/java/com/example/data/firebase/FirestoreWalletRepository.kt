package com.example.data.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.SavedPaymentCard
import com.example.data.WalletCard
import com.example.data.WalletTransaction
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
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Calendar
import java.util.Locale
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class WalletCardDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val holderName: String = "",
    val cardNumber: String = "",
    val cvv: String = "",
    val expiry: String = "",
    val sperxBalance: Long = 0L,
    val lockType: String = "pin",
    val lockSalt: String = "",
    val lockHash: String = "",
    val faceEnabled: Boolean = false,
    val fingerprintEnabled: Boolean = false,
    val privacyAccepted: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(snapshot: DocumentSnapshot? = null): WalletCard {
        val created = snapshot?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: createdAt
        val updated = snapshot?.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: updatedAt
        return WalletCard(
            userId = userId.ifBlank { id },
            holderName = holderName.ifBlank { "Smilesleep Member" },
            cardNumber = cardNumber,
            cvv = cvv,
            expiry = expiry,
            sperxBalance = sperxBalance.coerceAtLeast(0L),
            lockType = if (lockType == "password") "password" else "pin",
            lockSalt = lockSalt,
            lockHash = lockHash,
            faceEnabled = faceEnabled,
            fingerprintEnabled = fingerprintEnabled,
            privacyAccepted = privacyAccepted,
            createdAt = created?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAt = updated?.toDate()?.time ?: System.currentTimeMillis(),
        )
    }
}

@Keep
@IgnoreExtraProperties
data class WalletTransactionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txCode: String = "",
    val txType: String = "topup",
    val title: String = "",
    val paymentMethodLabel: String = "",
    val previousBalance: Long = 0L,
    val amountDelta: Long = 0L,
    val newBalance: Long = 0L,
    val totalPaidLabel: String = "",
    val currencyCode: String = "USD",
    val relatedGiftId: String? = null,
    val createdAt: Timestamp? = null,
) {
    fun toDomain(snapshot: DocumentSnapshot? = null): WalletTransaction {
        val created = snapshot?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: createdAt
        return WalletTransaction(
            id = id,
            userId = userId,
            txCode = txCode,
            txType = txType,
            title = title,
            paymentMethodLabel = paymentMethodLabel,
            previousBalance = previousBalance.coerceAtLeast(0L),
            amountDelta = amountDelta,
            newBalance = newBalance.coerceAtLeast(0L),
            totalPaidLabel = totalPaidLabel,
            currencyCode = currencyCode,
            relatedGiftId = relatedGiftId,
            createdAt = created?.toDate()?.time ?: System.currentTimeMillis(),
        )
    }
}

@Keep
@IgnoreExtraProperties
data class SavedPaymentCardDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val holderName: String = "",
    val last4: String = "",
    val brand: String = "Card",
    val expiry: String = "",
    val maskedNumber: String = "",
    val createdAt: Timestamp? = null,
) {
    fun toDomain(snapshot: DocumentSnapshot? = null): SavedPaymentCard {
        val created = snapshot?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: createdAt
        return SavedPaymentCard(
            id = id,
            userId = userId,
            holderName = holderName,
            last4 = last4,
            brand = brand,
            expiry = expiry,
            maskedNumber = maskedNumber,
            createdAt = created?.toDate()?.time ?: System.currentTimeMillis(),
        )
    }
}

class FirestoreWalletRepository(context: Context) {
    private val appContext = context.applicationContext
    private val databaseId: String = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }
    private val random = SecureRandom()

    companion object {
        const val COLLECTION_WALLET_CARDS = "wallet_cards"
        const val COLLECTION_WALLET_TRANSACTIONS = "wallet_transactions"
        const val COLLECTION_SAVED_PAYMENT_CARDS = "saved_payment_cards"

        fun generateSalt(): String {
            val bytes = ByteArray(16)
            SecureRandom().nextBytes(bytes)
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun hashSecret(salt: String, secret: String): String {
            val payload = "$salt:${secret.trim()}".toByteArray(Charsets.UTF_8)
            val digest = MessageDigest.getInstance("SHA-256").digest(payload)
            return digest.joinToString("") { "%02x".format(it) }
        }

        fun verifySecret(card: WalletCard, candidate: String): Boolean {
            if (card.lockSalt.isBlank() || card.lockHash.isBlank()) return false
            val expected = hashSecret(card.lockSalt, candidate)
            return expected.equals(card.lockHash, ignoreCase = true)
        }
    }

    private fun requireUid(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to use Smilesleep Card.")

    private fun generateCardNumber(): String {
        // Branded Smilesleep card BIN prefix 5490 (looks realistic, non-issued test range)
        val sb = StringBuilder("5490")
        repeat(12) { sb.append(random.nextInt(10)) }
        return sb.toString()
    }

    private fun generateCvv(): String {
        return "%03d".format(Locale.US, random.nextInt(1000))
    }

    private fun generateExpiry(): String {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1
        val year = (cal.get(Calendar.YEAR) + 4) % 100
        return "%02d/%02d".format(Locale.US, month, year)
    }

    private fun generateTxCode(): String {
        val num = 100_000_000L + (Math.abs(random.nextLong()) % 900_000_000L)
        return "SPX-$num"
    }

    fun observeWalletCard(userId: String): Flow<Result<WalletCard?>> =
        db.collection(COLLECTION_WALLET_CARDS).document(userId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) {
                    Result.success(null)
                } else {
                    val card = snap.toObject(WalletCardDoc::class.java)?.copy(id = snap.id)?.toDomain(snap)
                    Result.success(card)
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(Result.failure(e))
            }

    fun observeTransactions(userId: String): Flow<Result<List<WalletTransaction>>> =
        db.collection(COLLECTION_WALLET_TRANSACTIONS)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { doc ->
                    doc.toObject(WalletTransactionDoc::class.java)?.copy(id = doc.id)?.toDomain(doc)
                }.sortedByDescending { it.createdAt }
                Result.success(list)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(Result.failure(e))
            }

    fun observeSavedCards(userId: String): Flow<Result<List<SavedPaymentCard>>> =
        db.collection(COLLECTION_SAVED_PAYMENT_CARDS)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { doc ->
                    doc.toObject(SavedPaymentCardDoc::class.java)?.copy(id = doc.id)?.toDomain(doc)
                }.sortedByDescending { it.createdAt }
                Result.success(list)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(Result.failure(e))
            }

    suspend fun createWalletCard(
        holderName: String,
        lockType: String,
        secret: String,
        faceEnabled: Boolean,
        fingerprintEnabled: Boolean,
    ): Result<WalletCard> = try {
        val uid = requireUid()
        val ref = db.collection(COLLECTION_WALLET_CARDS).document(uid)
        val existingSnap = ref.get().await()
        if (existingSnap.exists()) {
            val existing = existingSnap.toObject(WalletCardDoc::class.java)?.copy(id = existingSnap.id)?.toDomain(existingSnap)
            if (existing != null) return Result.success(existing)
        }
        val cleanName = holderName.trim().ifBlank { "Smilesleep Member" }.take(80)
        val cleanLockType = if (lockType == "password") "password" else "pin"
        val salt = generateSalt()
        val hash = hashSecret(salt, secret)
        val cardNumber = generateCardNumber()
        val cvv = generateCvv()
        val expiry = generateExpiry()

        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "holderName" to cleanName,
            "cardNumber" to cardNumber,
            "cvv" to cvv,
            "expiry" to expiry,
            "sperxBalance" to 0L,
            "lockType" to cleanLockType,
            "lockSalt" to salt,
            "lockHash" to hash,
            "faceEnabled" to faceEnabled,
            "fingerprintEnabled" to fingerprintEnabled,
            "privacyAccepted" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        Result.success(
            WalletCard(
                userId = uid,
                holderName = cleanName,
                cardNumber = cardNumber,
                cvv = cvv,
                expiry = expiry,
                sperxBalance = 0L,
                lockType = cleanLockType,
                lockSalt = salt,
                lockHash = hash,
                faceEnabled = faceEnabled,
                fingerprintEnabled = fingerprintEnabled,
                privacyAccepted = true,
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun performTopUp(
        sperxAmount: Long,
        paymentMethodLabel: String,
        totalPaidLabel: String,
        currencyCode: String,
    ): Result<WalletTransaction> = try {
        val uid = requireUid()
        require(sperxAmount > 0L && sperxAmount <= 100_000L) { "Enter a valid Sperx amount." }
        val cardRef = db.collection(COLLECTION_WALLET_CARDS).document(uid)
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val txRef = db.collection(COLLECTION_WALLET_TRANSACTIONS).document(txId)
        val txCode = generateTxCode()
        val cleanMethod = paymentMethodLabel.trim().ifBlank { "Payment" }.take(60)
        val cleanTotal = totalPaidLabel.trim().take(32)
        val cleanCurrency = currencyCode.trim().uppercase(Locale.US).ifBlank { "USD" }.take(8)

        val resultTx = db.runTransaction { transaction ->
            val snap = transaction.get(cardRef)
            if (!snap.exists()) {
                throw IllegalStateException("Create your Smilesleep Credit Card first.")
            }
            val prevBalance = (snap.getLong("sperxBalance") ?: 0L).coerceAtLeast(0L)
            val newBalance = prevBalance + sperxAmount
            transaction.update(
                cardRef,
                mapOf(
                    "sperxBalance" to newBalance,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            transaction.set(
                txRef,
                hashMapOf(
                    "userId" to uid,
                    "txCode" to txCode,
                    "txType" to "topup",
                    "title" to "Sperx Top Up",
                    "paymentMethodLabel" to cleanMethod,
                    "previousBalance" to prevBalance,
                    "amountDelta" to sperxAmount,
                    "newBalance" to newBalance,
                    "totalPaidLabel" to cleanTotal,
                    "currencyCode" to cleanCurrency,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            WalletTransaction(
                id = txId,
                userId = uid,
                txCode = txCode,
                txType = "topup",
                title = "Sperx Top Up",
                paymentMethodLabel = cleanMethod,
                previousBalance = prevBalance,
                amountDelta = sperxAmount,
                newBalance = newBalance,
                totalPaidLabel = cleanTotal,
                currencyCode = cleanCurrency,
                createdAt = System.currentTimeMillis(),
            )
        }.await()

        Result.success(resultTx)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun spendForGift(
        sperxCost: Long,
        giftTitle: String,
        recipientName: String,
        relatedGiftId: String?,
        currencyCode: String,
        paidLabel: String,
    ): Result<WalletTransaction> = try {
        val uid = requireUid()
        require(sperxCost > 0L) { "Invalid gift amount." }
        val cardRef = db.collection(COLLECTION_WALLET_CARDS).document(uid)
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val txRef = db.collection(COLLECTION_WALLET_TRANSACTIONS).document(txId)
        val txCode = generateTxCode()
        val cleanTitle = "$giftTitle for ${recipientName.ifBlank { "Friend" }}".take(80)
        val cleanCurrency = currencyCode.trim().uppercase(Locale.US).ifBlank { "USD" }.take(8)
        val cleanPaid = paidLabel.trim().take(32)

        val tx = db.runTransaction { transaction ->
            val snap = transaction.get(cardRef)
            if (!snap.exists()) {
                throw IllegalStateException("Create your Smilesleep Credit Card first.")
            }
            val prevBalance = (snap.getLong("sperxBalance") ?: 0L).coerceAtLeast(0L)
            if (prevBalance < sperxCost) {
                throw IllegalStateException("Insufficient Sperx balance. You have $prevBalance Sperx, need $sperxCost Sperx.")
            }
            val newBalance = prevBalance - sperxCost
            val last4 = snap.getString("cardNumber").orEmpty().filter { it.isDigit() }.takeLast(4).ifBlank { "0000" }
            val method = "Smilesleep Card •••• $last4"
            transaction.update(
                cardRef,
                mapOf(
                    "sperxBalance" to newBalance,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "txCode" to txCode,
                "txType" to "gift_purchase",
                "title" to cleanTitle,
                "paymentMethodLabel" to method,
                "previousBalance" to prevBalance,
                "amountDelta" to -sperxCost,
                "newBalance" to newBalance,
                "totalPaidLabel" to cleanPaid,
                "currencyCode" to cleanCurrency,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (!relatedGiftId.isNullOrBlank()) {
                payload["relatedGiftId"] = relatedGiftId.take(64)
            }
            transaction.set(txRef, payload)
            WalletTransaction(
                id = txId,
                userId = uid,
                txCode = txCode,
                txType = "gift_purchase",
                title = cleanTitle,
                paymentMethodLabel = method,
                previousBalance = prevBalance,
                amountDelta = -sperxCost,
                newBalance = newBalance,
                totalPaidLabel = cleanPaid,
                currencyCode = cleanCurrency,
                relatedGiftId = relatedGiftId,
                createdAt = System.currentTimeMillis(),
            )
        }.await()

        Result.success(tx)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun spendForTravelPurchase(
        sperxCost: Long,
        purchaseTitle: String,
        currencyCode: String = "SPX",
        paidLabel: String = "",
    ): Result<WalletTransaction> = try {
        val uid = requireUid()
        require(sperxCost > 0L) { "Invalid purchase amount." }
        val cardRef = db.collection(COLLECTION_WALLET_CARDS).document(uid)
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val txRef = db.collection(COLLECTION_WALLET_TRANSACTIONS).document(txId)
        val txCode = generateTxCode()
        val cleanTitle = purchaseTitle.trim().ifBlank { "City Travel Purchase" }.take(80)
        val cleanCurrency = currencyCode.trim().uppercase(Locale.US).ifBlank { "SPX" }.take(8)
        val cleanPaid = paidLabel.trim().ifBlank { "$sperxCost Sperx" }.take(32)

        val tx = db.runTransaction { transaction ->
            val snap = transaction.get(cardRef)
            if (!snap.exists()) {
                throw IllegalStateException("Create your Smilesleep Credit Card first.")
            }
            val prevBalance = (snap.getLong("sperxBalance") ?: 0L).coerceAtLeast(0L)
            if (prevBalance < sperxCost) {
                throw IllegalStateException("Insufficient Sperx balance. You have $prevBalance Sperx, need $sperxCost Sperx.")
            }
            val newBalance = prevBalance - sperxCost
            val last4 = snap.getString("cardNumber").orEmpty().filter { it.isDigit() }.takeLast(4).ifBlank { "0000" }
            val method = "Smilesleep Card •••• $last4"
            transaction.update(
                cardRef,
                mapOf(
                    "sperxBalance" to newBalance,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "txCode" to txCode,
                "txType" to "gift_purchase",
                "title" to cleanTitle,
                "paymentMethodLabel" to method,
                "previousBalance" to prevBalance,
                "amountDelta" to -sperxCost,
                "newBalance" to newBalance,
                "totalPaidLabel" to cleanPaid,
                "currencyCode" to cleanCurrency,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            transaction.set(txRef, payload)
            WalletTransaction(
                id = txId,
                userId = uid,
                txCode = txCode,
                txType = "gift_purchase",
                title = cleanTitle,
                paymentMethodLabel = method,
                previousBalance = prevBalance,
                amountDelta = -sperxCost,
                newBalance = newBalance,
                totalPaidLabel = cleanPaid,
                currencyCode = cleanCurrency,
                relatedGiftId = null,
                createdAt = System.currentTimeMillis(),
            )
        }.await()

        Result.success(tx)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun creditRewardToCard(
        sperxAmount: Long,
        title: String,
        paymentMethodLabel: String,
        totalPaidLabel: String,
    ): Result<WalletTransaction> = try {
        val uid = requireUid()
        require(sperxAmount in 1L..50_000L) { "Enter a valid Sperx reward amount." }
        val cardRef = db.collection(COLLECTION_WALLET_CARDS).document(uid)
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val txRef = db.collection(COLLECTION_WALLET_TRANSACTIONS).document(txId)
        val txCode = generateTxCode()
        val cleanTitle = title.trim().ifBlank { "Dream Guard Reward" }.take(80)
        val cleanMethod = paymentMethodLabel.trim().ifBlank { "Dream Guard" }.take(60)
        val cleanPaid = totalPaidLabel.trim().ifBlank { "$sperxAmount SPX" }.take(32)

        val resultTx = db.runTransaction { transaction ->
            val snap = transaction.get(cardRef)
            if (!snap.exists()) {
                throw IllegalStateException("Create your Smilesleep Credit Card in Payment Methods first.")
            }
            val prevBalance = (snap.getLong("sperxBalance") ?: 0L).coerceAtLeast(0L)
            val newBalance = prevBalance + sperxAmount
            transaction.update(
                cardRef,
                mapOf(
                    "sperxBalance" to newBalance,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            transaction.set(
                txRef,
                hashMapOf(
                    "userId" to uid,
                    "txCode" to txCode,
                    "txType" to "reward_withdraw",
                    "title" to cleanTitle,
                    "paymentMethodLabel" to cleanMethod,
                    "previousBalance" to prevBalance,
                    "amountDelta" to sperxAmount,
                    "newBalance" to newBalance,
                    "totalPaidLabel" to cleanPaid,
                    "currencyCode" to "SPX",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            WalletTransaction(
                id = txId,
                userId = uid,
                txCode = txCode,
                txType = "reward_withdraw",
                title = cleanTitle,
                paymentMethodLabel = cleanMethod,
                previousBalance = prevBalance,
                amountDelta = sperxAmount,
                newBalance = newBalance,
                totalPaidLabel = cleanPaid,
                currencyCode = "SPX",
                createdAt = System.currentTimeMillis(),
            )
        }.await()

        Result.success(resultTx)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveExternalCard(
        holderName: String,
        cardNumberDigits: String,
        expiry: String,
        brand: String,
    ): Result<SavedPaymentCard> = try {
        val uid = requireUid()
        val digits = cardNumberDigits.filter { it.isDigit() }
        require(digits.length in 12..19) { "Enter a valid card number." }
        val last4 = digits.takeLast(4)
        val masked = "•••• •••• •••• $last4"
        val cleanName = holderName.trim().ifBlank { "Cardholder" }.take(80)
        val cleanBrand = brand.trim().ifBlank { "Card" }.take(24)
        val cleanExpiry = expiry.trim().take(7)
        val cardId = "card_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "holderName" to cleanName,
            "last4" to last4,
            "brand" to cleanBrand,
            "expiry" to cleanExpiry,
            "maskedNumber" to masked,
            "createdAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_SAVED_PAYMENT_CARDS).document(cardId).set(payload).await()
        Result.success(
            SavedPaymentCard(
                id = cardId,
                userId = uid,
                holderName = cleanName,
                last4 = last4,
                brand = cleanBrand,
                expiry = cleanExpiry,
                maskedNumber = masked,
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteSavedCard(cardId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_SAVED_PAYMENT_CARDS).document(cardId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
