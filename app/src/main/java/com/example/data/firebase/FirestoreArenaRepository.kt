package com.example.data.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.ARENA_EVENT_CATEGORIES
import com.example.data.AdminMessageSearchHit
import com.example.data.AdminSecurityConfig
import com.example.data.ArenaAnnouncement
import com.example.data.ArenaChatRoom
import com.example.data.ArenaCloudWallpaper
import com.example.data.ArenaContact
import com.example.data.ArenaCosmeticCategory
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaEventBanner
import com.example.data.ArenaMessage
import com.example.data.ArenaProAnimStyle
import com.example.data.ArenaProRingStyle
import com.example.data.ArenaSafetyReport
import com.example.data.ArenaUserProfile
import com.example.data.DreamGuardStats
import com.example.data.DreamQuizQuestion
import com.example.data.DreamQuizSet
import com.example.data.FriendMemoryDuel
import com.example.data.GLOBAL_SLEEP_ARENA_CHAT_ID
import com.example.data.HomeBanner
import com.example.data.UserSurveySubmission
import com.example.data.dmChatIdFor
import com.example.data.eventChatIdFor
import com.example.data.isEventChatId
import com.example.data.isRegionalLoungeChatId
import com.example.data.normalizeArenaHandle
import com.example.data.normalizeArenaPhone
import com.example.data.normalizeLoungeCountryCode
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class ArenaProfileDoc(
    @DocumentId val id: String = "",
    val handle: String = "",
    val displayName: String = "",
    val phoneNumber: String = "",
    val phoneNormalized: String = "",
    val birthDate: String = "",
    val bio: String? = null,
    val avatarBase64: String? = null,
    val countryCode: String = "",
    val isPro: Boolean = false,
    val proRingStyle: String = ArenaProRingStyle.CLASSIC.id,
    val proAnimStyle: String = ArenaProAnimStyle.NONE.id,
    val bubbleTintId: String = "sky",
    val nameplateId: String? = null,
    val nameplateUrl: String? = null,
    val profileDesignId: String? = null,
    val profileDesignUrl: String? = null,
    val avatarDecorationId: String? = null,
    val avatarDecorationUrl: String? = null,
    val profileEffectId: String? = null,
    val profileEffectUrl: String? = null,
    val autoReplyEnabled: Boolean = false,
    val autoReplyText: String = "",
    val autoReplyImageUrl: String = "",
    val homeServerCode: String = "",
    val homeServerJoinedAtMs: Long = 0L,
    val homeServerSwitchTimestamps: List<Long> = emptyList(),
    val homeServerSwitchAdsWatched: Int = 0,
    val pureSleepMinutes: Int = 0,
    val dreamCoins: Int = 0,
    val bestNightMinutes: Int = 0,
    val guardianLevel: Int = 1,
    val dreamGameUpgrades: Map<String, Int> = emptyMap(),
    val todaySleepMinutes: Int = 0,
    val avgSleepMinutes: Int = 0,
    val dailySleepJson: String = "{}",
    val sleepMoodJson: String = "{}",
    val suspended: Boolean = false,
    val suspendReason: String = "",
    val lastSeenMs: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(): ArenaUserProfile = ArenaUserProfile(
        userId = id,
        handle = handle,
        displayName = displayName.ifBlank { "@$handle" },
        phoneNumber = phoneNumber,
        phoneNormalized = phoneNormalized,
        birthDate = birthDate,
        bio = bio.orEmpty(),
        avatarBase64 = avatarBase64,
        countryCode = countryCode,
        isPro = isPro,
        proRingStyle = proRingStyle,
        proAnimStyle = proAnimStyle,
        bubbleTintId = bubbleTintId,
        nameplateId = nameplateId,
        nameplateUrl = nameplateUrl?.takeIf { it.startsWith("https://") },
        profileDesignId = profileDesignId,
        profileDesignUrl = profileDesignUrl?.takeIf { it.startsWith("https://") },
        avatarDecorationId = avatarDecorationId,
        avatarDecorationUrl = avatarDecorationUrl?.takeIf { it.startsWith("https://") },
        profileEffectId = profileEffectId,
        profileEffectUrl = profileEffectUrl?.takeIf { it.startsWith("https://") },
        autoReplyEnabled = autoReplyEnabled,
        autoReplyText = autoReplyText,
        autoReplyImageUrl = autoReplyImageUrl,
        homeServerCode = homeServerCode,
        homeServerJoinedAtMs = homeServerJoinedAtMs,
        homeServerSwitchTimestamps = homeServerSwitchTimestamps,
        homeServerSwitchAdsWatched = homeServerSwitchAdsWatched.coerceIn(0, 3),
        pureSleepMinutes = pureSleepMinutes.coerceAtLeast(0),
        dreamCoins = dreamCoins.coerceAtLeast(0),
        bestNightMinutes = bestNightMinutes.coerceAtLeast(0),
        guardianLevel = guardianLevel.coerceIn(1, 100),
        dreamGameUpgrades = dreamGameUpgrades,
        todaySleepMinutes = todaySleepMinutes.coerceIn(0, 1440),
        avgSleepMinutes = avgSleepMinutes.coerceIn(0, 1440),
        dailySleepJson = dailySleepJson.ifBlank { "{}" },
        sleepMoodJson = sleepMoodJson.ifBlank { "{}" },
        suspended = suspended,
        suspendReason = suspendReason,
        lastSeenMs = lastSeenMs,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class ArenaContactDoc(
    @DocumentId val id: String = "",
    val handle: String = "",
    val displayName: String = "",
    val phoneNumber: String = "",
    val nickname: String = "",
    val avatarBase64: String? = null,
    val isPro: Boolean = false,
    val proRingStyle: String = ArenaProRingStyle.CLASSIC.id,
    val proAnimStyle: String = ArenaProAnimStyle.NONE.id,
    val avatarDecorationUrl: String? = null,
    val nameplateUrl: String? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(): ArenaContact = ArenaContact(
        contactUid = id,
        handle = handle,
        displayName = displayName,
        phoneNumber = phoneNumber,
        nickname = nickname,
        avatarBase64 = avatarBase64,
        isPro = isPro,
        proRingStyle = proRingStyle,
        proAnimStyle = proAnimStyle,
        avatarDecorationUrl = avatarDecorationUrl?.takeIf { it.startsWith("https://") },
        nameplateUrl = nameplateUrl?.takeIf { it.startsWith("https://") },
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class ArenaCosmeticDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = ArenaCosmeticCategory.AVATAR_DECORATION.id,
    val imageUrl: String = "",
    val isProOnly: Boolean = false,
    val sperxPrice: Int = 0,
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(): ArenaCosmeticItem = ArenaCosmeticItem(
        id = id,
        title = title,
        category = category,
        imageUrl = imageUrl,
        isProOnly = isProOnly,
        sperxPrice = sperxPrice.coerceAtLeast(0),
        createdBy = createdBy,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class ArenaEventDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val category: String = "Sleep Challenge",
    val rewardLabel: String = "+50 XP",
    val coverImageUrl: String? = null,
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(): ArenaEventBanner = ArenaEventBanner(
        id = id,
        title = title,
        subtitle = subtitle,
        category = category,
        rewardLabel = rewardLabel,
        coverImageUrl = coverImageUrl?.takeIf { it.startsWith("https://") },
        createdBy = createdBy,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class ArenaChatRoomDoc(
    @DocumentId val id: String = "",
    val isGlobal: Boolean = false,
    val title: String = "Sleep Arena Lounge",
    val memberUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastMessageSenderUid: String = "",
    val lastMessageSenderName: String = "",
    val lastMessageId: String = "",
    val lastMessageAtMs: Long = 0L,
    val typingByUid: Map<String, Long> = emptyMap(),
    val isEvent: Boolean = false,
    val eventId: String = "",
    val eventImageUrl: String = "",
    val eventAdminUid: String = "",
    val eventEnded: Boolean = false,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(): ArenaChatRoom = ArenaChatRoom(
        id = id,
        isGlobal = isGlobal,
        title = title,
        memberUids = memberUids,
        lastMessageText = lastMessageText,
        lastMessageSenderUid = lastMessageSenderUid,
        lastMessageSenderName = lastMessageSenderName,
        lastMessageId = lastMessageId,
        lastMessageAtMs = lastMessageAtMs,
        typingByUid = typingByUid,
        isEvent = isEvent || isEventChatId(id),
        eventId = eventId,
        eventImageUrl = eventImageUrl,
        eventAdminUid = eventAdminUid,
        eventEnded = eventEnded,
        updatedAt = updatedAt?.toDate()?.time ?: lastMessageAtMs,
    )
}

@Keep
@IgnoreExtraProperties
data class ArenaMessageDoc(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val memberUids: List<String> = emptyList(),
    val senderUid: String = "",
    val senderName: String = "",
    val senderHandle: String = "",
    val senderAvatarBase64: String? = null,
    val senderIsPro: Boolean = false,
    val senderProRingStyle: String? = null,
    val senderProAnimStyle: String? = null,
    val senderAvatarDecorationUrl: String? = null,
    val senderNameplateUrl: String? = null,
    val text: String = "",
    val messageType: String = "TEXT",
    val replyToId: String? = null,
    val replyToText: String? = null,
    val replyToSenderName: String? = null,
    val challengeTitle: String? = null,
    val challengeReward: String? = null,
    val challengeStatus: String? = null,
    val voiceBase64: String? = null,
    val voiceDurationSec: Int = 0,
    val stickerUrl: String? = null,
    val mediaUrl: String? = null,
    val mediaBase64: String? = null,
    val mediaName: String? = null,
    val mediaMime: String? = null,
    val mediaSizeBytes: Long = 0L,
    @get:PropertyName("isAutoReply")
    @field:PropertyName("isAutoReply")
    val isAutoReply: Boolean = false,
    val isEdited: Boolean = false,
    val deletedForEveryone: Boolean = false,
    val deletedForUids: List<String> = emptyList(),
    val reactions: Map<String, String> = emptyMap(),
    val deliveredToUids: List<String> = emptyList(),
    val readByUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(): ArenaMessage = ArenaMessage(
        id = id,
        chatId = chatId,
        memberUids = memberUids,
        senderUid = senderUid,
        senderName = senderName,
        senderHandle = senderHandle,
        senderAvatarBase64 = senderAvatarBase64,
        senderIsPro = senderIsPro,
        senderProRingStyle = senderProRingStyle,
        senderProAnimStyle = senderProAnimStyle,
        senderAvatarDecorationUrl = senderAvatarDecorationUrl?.takeIf { it.startsWith("https://") },
        senderNameplateUrl = senderNameplateUrl?.takeIf { it.startsWith("https://") },
        text = text,
        messageType = messageType,
        replyToId = replyToId,
        replyToText = replyToText,
        replyToSenderName = replyToSenderName,
        challengeTitle = challengeTitle,
        challengeReward = challengeReward,
        challengeStatus = challengeStatus,
        voiceBase64 = voiceBase64,
        voiceDurationSec = voiceDurationSec.coerceIn(0, 35),
        stickerUrl = stickerUrl?.takeIf { it.startsWith("https://") },
        mediaUrl = mediaUrl?.takeIf { it.startsWith("https://") },
        mediaBase64 = mediaBase64,
        mediaName = mediaName,
        mediaMime = mediaMime,
        mediaSizeBytes = mediaSizeBytes.coerceAtLeast(0L),
        isAutoReply = isAutoReply,
        isEdited = isEdited,
        deletedForEveryone = deletedForEveryone,
        deletedForUids = deletedForUids,
        reactions = reactions,
        deliveredToUids = deliveredToUids,
        readByUids = readByUids,
        isPendingLocal = false,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

class FirestoreArenaRepository(context: Context) {
    private val appContext = context.applicationContext
    private val databaseId: String = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }

    companion object {
        const val COLLECTION_PROFILES = "arena_profiles"
        const val COLLECTION_DIRECTORY = "arena_directory"
        const val COLLECTION_HANDLES = "arena_handles"
        const val COLLECTION_PHONES = "arena_phones"
        const val COLLECTION_EVENTS = "arena_events"
        const val COLLECTION_HOME_BANNERS = "home_banners"
        const val COLLECTION_ADVERTISEMENTS = "advertisements"
        const val COLLECTION_COSMETICS = "arena_cosmetics"
        const val COLLECTION_CHATS = "arena_chats"
        const val SUBCOLLECTION_MESSAGES = "messages"
        const val COLLECTION_USERS = "users"
        const val SUBCOLLECTION_CONTACTS = "arena_contacts"
        const val SUBCOLLECTION_BLOCKED = "arena_blocked"
        const val COLLECTION_ANNOUNCEMENTS = "arena_announcements"
        const val COLLECTION_REPORTS = "arena_reports"
        const val COLLECTION_DREAM_QUIZ_SETS = "dream_quiz_sets"
        const val COLLECTION_FRIEND_DUELS = "friend_duels"
        const val COLLECTION_ADMINS = "admins"
        const val COLLECTION_ADMIN_CONFIG = "admin_config"
        const val DOC_SECURITY = "security"
        const val COLLECTION_WALLPAPERS = "arena_wallpapers"
        const val COLLECTION_SURVEYS = "user_surveys"
    }

    private fun DocumentSnapshot.boolAny(vararg keys: String): Boolean {
        for (k in keys) {
            val v = getBoolean(k)
            if (v != null) return v
        }
        return false
    }

    private fun DocumentSnapshot.tsMillis(key: String, fallback: Long = System.currentTimeMillis()): Long =
        getTimestamp(key, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: fallback

    private fun DocumentSnapshot.stringList(key: String): List<String> =
        (get(key) as? List<*>)?.mapNotNull { it as? String }.orEmpty()

    private fun DocumentSnapshot.stringMap(key: String): Map<String, String> =
        (get(key) as? Map<*, *>)?.entries?.mapNotNull { (k, v) ->
            val ks = k as? String
            val vs = v as? String
            if (ks != null && vs != null) ks to vs else null
        }?.toMap().orEmpty()

    private fun DocumentSnapshot.longMap(key: String): Map<String, Long> =
        (get(key) as? Map<*, *>)?.entries?.mapNotNull { (k, v) ->
            val ks = k as? String
            val vl = when (v) {
                is Number -> v.toLong()
                is com.google.firebase.Timestamp -> v.toDate().time
                else -> null
            }
            if (ks != null && vl != null) ks to vl else null
        }?.toMap().orEmpty()

    private fun DocumentSnapshot.intMap(key: String): Map<String, Int> =
        (get(key) as? Map<*, *>)?.entries?.mapNotNull { (k, v) ->
            val ks = k as? String
            val vi = (v as? Number)?.toInt()
            if (ks != null && vi != null) ks to vi else null
        }?.toMap().orEmpty()

    private fun DocumentSnapshot.toArenaProfileOrNull(): ArenaUserProfile? {
        if (!exists()) return null
        val handleVal = getString("handle").orEmpty()
        val displayVal = getString("displayName").orEmpty().ifBlank { "@$handleVal" }
        val now = System.currentTimeMillis()
        return ArenaUserProfile(
            userId = id,
            handle = handleVal,
            displayName = displayVal,
            phoneNumber = getString("phoneNumber").orEmpty(),
            phoneNormalized = getString("phoneNormalized").orEmpty(),
            birthDate = getString("birthDate").orEmpty(),
            bio = getString("bio").orEmpty(),
            avatarBase64 = getString("avatarBase64"),
            countryCode = getString("countryCode").orEmpty(),
            isPro = boolAny("isPro", "pro"),
            proRingStyle = getString("proRingStyle") ?: ArenaProRingStyle.CLASSIC.id,
            proAnimStyle = getString("proAnimStyle") ?: ArenaProAnimStyle.NONE.id,
            bubbleTintId = getString("bubbleTintId") ?: "sky",
            nameplateId = getString("nameplateId"),
            nameplateUrl = getString("nameplateUrl")?.takeIf { it.startsWith("https://") },
            profileDesignId = getString("profileDesignId"),
            profileDesignUrl = getString("profileDesignUrl")?.takeIf { it.startsWith("https://") },
            avatarDecorationId = getString("avatarDecorationId"),
            avatarDecorationUrl = getString("avatarDecorationUrl")?.takeIf { it.startsWith("https://") },
            profileEffectId = getString("profileEffectId"),
            profileEffectUrl = getString("profileEffectUrl")?.takeIf { it.startsWith("https://") },
            statusText = getString("statusText").orEmpty(),
            statusEmoji = getString("statusEmoji").orEmpty(),
            statusExpiresAtMs = getLong("statusExpiresAtMs") ?: 0L,
            statusVisibility = getString("statusVisibility")?.takeIf { it in listOf("everyone", "contacts") } ?: "everyone",
            autoReplyEnabled = getBoolean("autoReplyEnabled") == true,
            autoReplyText = getString("autoReplyText").orEmpty(),
            autoReplyImageUrl = getString("autoReplyImageUrl")?.takeIf { it.startsWith("https://") }.orEmpty(),
            homeServerCode = getString("homeServerCode").orEmpty().uppercase(),
            homeServerJoinedAtMs = getLong("homeServerJoinedAtMs") ?: 0L,
            homeServerSwitchTimestamps = (get("homeServerSwitchTimestamps") as? List<*>)
                ?.mapNotNull { (it as? Number)?.toLong() }
                ?.takeLast(20)
                ?: emptyList(),
            homeServerSwitchAdsWatched = (getLong("homeServerSwitchAdsWatched") ?: 0L).toInt().coerceIn(0, 3),
            pureSleepMinutes = (getLong("pureSleepMinutes") ?: 0L).toInt().coerceAtLeast(0),
            dreamCoins = (getLong("dreamCoins") ?: 0L).toInt().coerceAtLeast(0),
            bestNightMinutes = (getLong("bestNightMinutes") ?: 0L).toInt().coerceAtLeast(0),
            guardianLevel = (getLong("guardianLevel") ?: 1L).toInt().coerceIn(1, 100),
            dreamGameUpgrades = intMap("dreamGameUpgrades"),
            todaySleepMinutes = (getLong("todaySleepMinutes") ?: 0L).toInt().coerceIn(0, 1440),
            avgSleepMinutes = (getLong("avgSleepMinutes") ?: 0L).toInt().coerceIn(0, 1440),
            dailySleepJson = getString("dailySleepJson")?.takeIf { it.isNotBlank() } ?: "{}",
            sleepMoodJson = getString("sleepMoodJson")?.takeIf { it.isNotBlank() } ?: "{}",
            suspended = getBoolean("suspended") == true,
            suspendReason = getString("suspendReason").orEmpty(),
            arenaUnblockApprovedAtMs = getLong("arenaUnblockApprovedAtMs") ?: 0L,
            lastSeenMs = getLong("lastSeenMs") ?: now,
            createdAt = tsMillis("createdAt", now),
            updatedAt = tsMillis("updatedAt", now),
        )
    }

    private fun DocumentSnapshot.toArenaContactOrNull(): ArenaContact? {
        if (!exists()) return null
        val now = System.currentTimeMillis()
        return ArenaContact(
            contactUid = id,
            handle = getString("handle").orEmpty(),
            displayName = getString("displayName").orEmpty(),
            phoneNumber = getString("phoneNumber").orEmpty(),
            nickname = getString("nickname").orEmpty(),
            avatarBase64 = getString("avatarBase64"),
            isPro = boolAny("isPro", "pro"),
            proRingStyle = getString("proRingStyle") ?: ArenaProRingStyle.CLASSIC.id,
            proAnimStyle = getString("proAnimStyle") ?: ArenaProAnimStyle.NONE.id,
            avatarDecorationUrl = getString("avatarDecorationUrl")?.takeIf { it.startsWith("https://") },
            nameplateUrl = getString("nameplateUrl")?.takeIf { it.startsWith("https://") },
            updatedAt = tsMillis("updatedAt", now),
        )
    }

    private fun DocumentSnapshot.toArenaCosmeticOrNull(): ArenaCosmeticItem? {
        if (!exists()) return null
        val now = System.currentTimeMillis()
        return ArenaCosmeticItem(
            id = id,
            title = getString("title").orEmpty(),
            category = getString("category") ?: ArenaCosmeticCategory.AVATAR_DECORATION.id,
            imageUrl = getString("imageUrl").orEmpty(),
            // Fixes Kotlin JavaBean stripping ("proOnly" vs "isProOnly") permanently!
            isProOnly = boolAny("isProOnly", "proOnly"),
            sperxPrice = (getLong("sperxPrice") ?: 0L).toInt().coerceIn(0, 100_000),
            createdBy = getString("createdBy").orEmpty(),
            createdAt = tsMillis("createdAt", now),
        )
    }

    private fun DocumentSnapshot.toArenaChatRoomOrNull(): ArenaChatRoom? {
        if (!exists()) return null
        val lastAt = getLong("lastMessageAtMs") ?: 0L
        return ArenaChatRoom(
            id = id,
            isGlobal = boolAny("isGlobal", "global"),
            title = getString("title") ?: "Sleep Arena Lounge",
            memberUids = stringList("memberUids"),
            lastMessageText = getString("lastMessageText").orEmpty(),
            lastMessageSenderUid = getString("lastMessageSenderUid").orEmpty(),
            lastMessageSenderName = getString("lastMessageSenderName").orEmpty(),
            lastMessageId = getString("lastMessageId").orEmpty(),
            lastMessageAtMs = lastAt,
            lastMessageDeliveredToUids = stringList("lastMessageDeliveredToUids"),
            lastMessageReadByUids = stringList("lastMessageReadByUids"),
            typingByUid = longMap("typingByUid"),
            isEvent = boolAny("isEvent") || isEventChatId(id),
            eventId = getString("eventId").orEmpty(),
            eventImageUrl = getString("eventImageUrl").orEmpty(),
            eventAdminUid = getString("eventAdminUid").orEmpty(),
            eventEnded = boolAny("eventEnded"),
            updatedAt = tsMillis("updatedAt", lastAt),
        )
    }

    private fun DocumentSnapshot.toArenaMessageOrNull(): ArenaMessage? {
        if (!exists()) return null
        val now = System.currentTimeMillis()
        return ArenaMessage(
            id = id,
            chatId = getString("chatId").orEmpty(),
            memberUids = stringList("memberUids"),
            senderUid = getString("senderUid").orEmpty(),
            senderName = getString("senderName").orEmpty(),
            senderHandle = getString("senderHandle").orEmpty(),
            senderAvatarBase64 = getString("senderAvatarBase64"),
            senderIsPro = boolAny("senderIsPro", "isPro"),
            senderProRingStyle = getString("senderProRingStyle"),
            senderProAnimStyle = getString("senderProAnimStyle"),
            senderAvatarDecorationUrl = getString("senderAvatarDecorationUrl")?.takeIf { it.startsWith("https://") },
            senderNameplateUrl = getString("senderNameplateUrl")?.takeIf { it.startsWith("https://") },
            text = getString("text").orEmpty(),
            messageType = getString("messageType") ?: "TEXT",
            replyToId = getString("replyToId"),
            replyToText = getString("replyToText"),
            replyToSenderName = getString("replyToSenderName"),
            challengeTitle = getString("challengeTitle"),
            challengeReward = getString("challengeReward"),
            challengeStatus = getString("challengeStatus"),
            voiceBase64 = getString("voiceBase64"),
            voiceDurationSec = (getLong("voiceDurationSec") ?: 0L).toInt().coerceIn(0, 35),
            stickerUrl = getString("stickerUrl")?.takeIf { it.startsWith("https://") },
            mediaUrl = getString("mediaUrl")?.takeIf { it.startsWith("https://") },
            mediaBase64 = getString("mediaBase64"),
            mediaName = getString("mediaName"),
            mediaMime = getString("mediaMime"),
            mediaSizeBytes = (getLong("mediaSizeBytes") ?: 0L).coerceAtLeast(0L),
            isAutoReply = boolAny("isAutoReply", "autoReply") || id.startsWith("auto_"),
            isEdited = boolAny("isEdited", "edited"),
            deletedForEveryone = boolAny("deletedForEveryone"),
            deletedForUids = stringList("deletedForUids"),
            reactions = stringMap("reactions"),
            deliveredToUids = stringList("deliveredToUids"),
            readByUids = stringList("readByUids"),
            isPendingLocal = metadata.hasPendingWrites(),
            createdAt = tsMillis("createdAt", now),
            updatedAt = tsMillis("updatedAt", now),
        )
    }

    private fun DocumentSnapshot.toHomeBannerOrNull(): HomeBanner? {
        if (!exists()) return null
        val titleVal = getString("title")?.trim().orEmpty()
        val imgVal = getString("imageUrl")?.trim().orEmpty()
        if (titleVal.isEmpty() || !imgVal.startsWith("https://")) return null
        return HomeBanner(
            id = id,
            title = titleVal,
            content = getString("content").orEmpty(),
            imageUrl = imgVal,
            buttonText = getString("buttonText")?.ifBlank { "Explore" } ?: "Explore",
            actionRoute = getString("actionRoute").orEmpty().ifBlank { "explore" },
            createdBy = getString("createdBy").orEmpty(),
            createdAt = tsMillis("createdAt"),
        )
    }

    private fun DocumentSnapshot.toAppAdvertisementOrNull(): com.example.ads.AppAdvertisement? {
        if (!exists()) return null
        val titleVal = getString("title")?.trim().orEmpty()
        val descVal = getString("description")?.trim().orEmpty()
        if (titleVal.isEmpty() || descVal.isEmpty()) return null
        return com.example.ads.AppAdvertisement(
            id = id,
            title = titleVal,
            description = descVal,
            imageUrl = getString("imageUrl")?.trim().orEmpty(),
            sourceLabel = getString("sourceLabel")?.trim().orEmpty(),
            colorHex = com.example.ads.sanitizeAdColorHex(getString("colorHex").orEmpty()),
            active = getBoolean("active") ?: true,
            actionRoute = getString("actionRoute")?.trim().orEmpty(),
            actionLabel = getString("actionLabel")?.trim().orEmpty(),
            createdBy = getString("createdBy").orEmpty(),
            createdAtMs = tsMillis("createdAt"),
            updatedAtMs = tsMillis("updatedAt"),
        )
    }

    private fun DocumentSnapshot.toArenaDirectoryOrNull(): ArenaDirectoryMember? {
        if (!exists()) return null
        val handleVal = getString("handle").orEmpty()
        val displayVal = getString("displayName").orEmpty().ifBlank { "@$handleVal" }
        if (handleVal.isBlank() && displayVal.isBlank()) return null
        return ArenaDirectoryMember(
            userId = id,
            handle = handleVal,
            displayName = displayVal,
            countryCode = getString("countryCode").orEmpty(),
            homeServerCode = getString("homeServerCode").orEmpty().uppercase(),
            homeServerJoinedAtMs = getLong("homeServerJoinedAtMs") ?: 0L,
            bio = getString("bio").orEmpty(),
            avatarBase64 = getString("avatarBase64"),
            isPro = boolAny("isPro", "pro"),
            nameplateId = getString("nameplateId"),
            nameplateUrl = getString("nameplateUrl")?.takeIf { it.startsWith("https://") },
            profileDesignId = getString("profileDesignId"),
            profileDesignUrl = getString("profileDesignUrl")?.takeIf { it.startsWith("https://") },
            avatarDecorationId = getString("avatarDecorationId"),
            avatarDecorationUrl = getString("avatarDecorationUrl")?.takeIf { it.startsWith("https://") },
            profileEffectId = getString("profileEffectId"),
            profileEffectUrl = getString("profileEffectUrl")?.takeIf { it.startsWith("https://") },
            xp = (getLong("xp") ?: 0L).toInt(),
            level = (getLong("level") ?: 1L).toInt().coerceAtLeast(1),
            streakDays = (getLong("streakDays") ?: 0L).toInt(),
            statusText = getString("statusText").orEmpty(),
            statusEmoji = getString("statusEmoji").orEmpty(),
            statusExpiresAtMs = getLong("statusExpiresAtMs") ?: 0L,
            statusVisibility = getString("statusVisibility")?.takeIf { it in listOf("everyone", "contacts") } ?: "everyone",
            pureSleepMinutes = (getLong("pureSleepMinutes") ?: 0L).toInt().coerceAtLeast(0),
            dreamCoins = (getLong("dreamCoins") ?: 0L).toInt().coerceAtLeast(0),
            bestNightMinutes = (getLong("bestNightMinutes") ?: 0L).toInt().coerceAtLeast(0),
            guardianLevel = (getLong("guardianLevel") ?: 1L).toInt().coerceIn(1, 100),
            todaySleepMinutes = (getLong("todaySleepMinutes") ?: 0L).toInt().coerceIn(0, 1440),
            avgSleepMinutes = (getLong("avgSleepMinutes") ?: 0L).toInt().coerceIn(0, 1440),
            lastSeenMs = getLong("lastSeenMs") ?: System.currentTimeMillis(),
        )
    }

    private fun requireUid(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to enter Chat Arena.")

    private fun mapError(error: Throwable, fallback: String): Exception {
        if (FirestoreQuotaGuard.isQuotaError(error)) {
            FirestoreQuotaGuard.markQuotaExceeded()
            return IllegalStateException(
                "Cloud write limit temporarily reached — changes will sync automatically.",
                error,
            )
        }
        val fs = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val msg = when (fs?.code) {
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> {
                FirestoreQuotaGuard.markQuotaExceeded()
                "Cloud write limit temporarily reached — changes will sync automatically."
            }
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "$fallback (permission denied — please sign in again or refresh)."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Offline right now — changes will sync automatically when internet returns."
            else -> error.localizedMessage ?: fallback
        }
        return IllegalStateException(msg, error)
    }

    fun observeMyArenaProfile(userId: String): Flow<Result<ArenaUserProfile?>> =
        db.collection(COLLECTION_PROFILES)
            .document(userId)
            .snapshots()
            .map { snap -> Result.success(snap.toArenaProfileOrNull()) }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load Chat Arena profile.")))
            }

    suspend fun getArenaProfile(userId: String): Result<ArenaUserProfile?> = try {
        val snap = db.collection(COLLECTION_PROFILES).document(userId).get().await()
        Result.success(snap.toArenaProfileOrNull())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not load member profile."))
    }

    fun observeArenaProfile(userId: String): Flow<Result<ArenaUserProfile?>> =
        db.collection(COLLECTION_PROFILES)
            .document(userId)
            .snapshots()
            .map { snap -> Result.success(snap.toArenaProfileOrNull()) }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to observe profile.")))
            }

    fun observeArenaDirectory(): Flow<Result<List<ArenaDirectoryMember>>> =
        db.collection(COLLECTION_DIRECTORY)
            .snapshots()
            .map { snap ->
                val list = snap.documents
                    .mapNotNull { it.toArenaDirectoryOrNull() }
                    .sortedByDescending { it.lastSeenMs }
                Result.success(list)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load Arena directory.")))
            }

    suspend fun upsertArenaDirectory(
        profile: ArenaUserProfile,
        xp: Int = 0,
        level: Int = 1,
        streakDays: Int = 0,
    ): Result<Unit> = try {
        val uid = requireUid()
        if (profile.userId != uid) return Result.success(Unit)
        val payload = mutableMapOf<String, Any>(
            "handle" to profile.handle,
            "displayName" to profile.displayName.take(60).ifBlank { "@${profile.handle}" },
            "countryCode" to normalizeLoungeCountryCode(profile.countryCode).uppercase(),
            "isPro" to profile.isPro,
            "xp" to xp.coerceIn(0, 1_000_000),
            "level" to level.coerceIn(1, 100),
            "streakDays" to streakDays.coerceIn(0, 3650),
            "lastSeenMs" to System.currentTimeMillis(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        profile.bio.trim().take(240).takeIf { it.isNotEmpty() }?.let { payload["bio"] = it }
        profile.avatarBase64?.takeIf { it.length <= 235_000 }?.let { payload["avatarBase64"] = it }
        profile.nameplateId?.takeIf { it.isNotBlank() }?.let { payload["nameplateId"] = it.take(128) }
        profile.nameplateUrl?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }?.let { payload["nameplateUrl"] = it }
        profile.profileDesignId?.takeIf { it.isNotBlank() }?.let { payload["profileDesignId"] = it.take(128) }
        profile.profileDesignUrl?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }?.let { payload["profileDesignUrl"] = it }
        profile.avatarDecorationId?.takeIf { it.isNotBlank() }?.let { payload["avatarDecorationId"] = it.take(128) }
        profile.avatarDecorationUrl?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }?.let { payload["avatarDecorationUrl"] = it }
        profile.profileEffectId?.takeIf { it.isNotBlank() }?.let { payload["profileEffectId"] = it.take(128) }
        profile.profileEffectUrl?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }?.let { payload["profileEffectUrl"] = it }
        payload["statusText"] = profile.statusText.trim().take(120)
        payload["statusEmoji"] = profile.statusEmoji.trim().take(16)
        payload["statusExpiresAtMs"] = profile.statusExpiresAtMs.coerceAtLeast(0L)
        payload["statusVisibility"] = if (profile.statusVisibility == "contacts") "contacts" else "everyone"
        payload["pureSleepMinutes"] = profile.pureSleepMinutes.coerceAtLeast(0)
        payload["dreamCoins"] = profile.dreamCoins.coerceAtLeast(0)
        payload["bestNightMinutes"] = profile.bestNightMinutes.coerceAtLeast(0)
        payload["guardianLevel"] = profile.guardianLevel.coerceIn(1, 100)
        payload["todaySleepMinutes"] = profile.todaySleepMinutes.coerceIn(0, 1440)
        payload["avgSleepMinutes"] = profile.avgSleepMinutes.coerceIn(0, 1440)
        val normalizedHomeServer = profile.homeServerCode.ifBlank { profile.countryCode }
            .trim().uppercase().take(8)
        if (normalizedHomeServer.isNotBlank()) {
            payload["homeServerCode"] = normalizedHomeServer
        }
        if (profile.homeServerJoinedAtMs > 0L) {
            payload["homeServerJoinedAtMs"] = profile.homeServerJoinedAtMs
        }

        db.collection(COLLECTION_DIRECTORY).document(uid).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to update directory."))
    }

    suspend fun updateMyArenaStatus(
        statusEmoji: String,
        statusText: String,
        statusExpiresAtMs: Long,
        statusVisibility: String,
    ): Result<Unit> = try {
        val uid = requireUid()
        val cleanText = statusText.trim().take(120)
        val cleanEmoji = statusEmoji.trim().take(16)
        val cleanVis = if (statusVisibility == "contacts") "contacts" else "everyone"
        val cleanExp = if (cleanText.isEmpty()) 0L else statusExpiresAtMs.coerceAtLeast(0L)
        val fields = mapOf(
            "statusText" to cleanText,
            "statusEmoji" to if (cleanText.isEmpty()) "" else cleanEmoji,
            "statusExpiresAtMs" to cleanExp,
            "statusVisibility" to cleanVis,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val batch = db.batch()
        batch.update(db.collection(COLLECTION_PROFILES).document(uid), fields)
        batch.set(
            db.collection(COLLECTION_DIRECTORY).document(uid),
            fields,
            SetOptions.merge(),
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not update your status."))
    }

    suspend fun updateMyArenaCosmetics(
        nameplateId: String?,
        nameplateUrl: String?,
        profileDesignId: String?,
        profileDesignUrl: String?,
        avatarDecorationId: String?,
        avatarDecorationUrl: String?,
        profileEffectId: String?,
        profileEffectUrl: String?,
    ): Result<Unit> = try {
        val uid = requireUid()
        val safeNameplateId = nameplateId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
        val safeNameplateUrl = nameplateUrl?.trim()?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }
        val safeDesignId = profileDesignId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
        val safeDesignUrl = profileDesignUrl?.trim()?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }
        val safeDecoId = avatarDecorationId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
        val safeDecoUrl = avatarDecorationUrl?.trim()?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }
        val safeEffectId = profileEffectId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
        val safeEffectUrl = profileEffectUrl?.trim()?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }

        val profileRef = db.collection(COLLECTION_PROFILES).document(uid)
        val dirRef = db.collection(COLLECTION_DIRECTORY).document(uid)
        val dirSnap = runCatching { dirRef.get().await() }.getOrNull()

        val fields = mutableMapOf<String, Any>(
            "nameplateId" to (safeNameplateId ?: FieldValue.delete()),
            "nameplateUrl" to (safeNameplateUrl ?: FieldValue.delete()),
            "profileDesignId" to (safeDesignId ?: FieldValue.delete()),
            "profileDesignUrl" to (safeDesignUrl ?: FieldValue.delete()),
            "avatarDecorationId" to (safeDecoId ?: FieldValue.delete()),
            "avatarDecorationUrl" to (safeDecoUrl ?: FieldValue.delete()),
            "profileEffectId" to (safeEffectId ?: FieldValue.delete()),
            "profileEffectUrl" to (safeEffectUrl ?: FieldValue.delete()),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val batch = db.batch()
        batch.update(profileRef, fields)
        if (dirSnap?.exists() == true) {
            batch.update(dirRef, fields)
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not save your profile style."))
    }

    suspend fun updateDreamGuardStats(stats: DreamGuardStats): Result<Unit> = try {
        val uid = requireUid()
        val cleanSleep = stats.pureSleepMinutes.coerceAtLeast(0)
        val cleanCoins = stats.dreamCoins.coerceAtLeast(0)
        val cleanBest = stats.bestNightMinutes.coerceAtLeast(0)
        val cleanLevel = stats.guardianLevel.coerceIn(1, 100)
        val cleanUpgrades = stats.toUpgradesMap()
        val profileFields = mapOf<String, Any>(
            "pureSleepMinutes" to cleanSleep,
            "dreamCoins" to cleanCoins,
            "bestNightMinutes" to cleanBest,
            "guardianLevel" to cleanLevel,
            "dreamGameUpgrades" to cleanUpgrades,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val dirFields = mapOf<String, Any>(
            "pureSleepMinutes" to cleanSleep,
            "dreamCoins" to cleanCoins,
            "bestNightMinutes" to cleanBest,
            "guardianLevel" to cleanLevel,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val batch = db.batch()
        batch.set(db.collection(COLLECTION_PROFILES).document(uid), profileFields, SetOptions.merge())
        batch.set(db.collection(COLLECTION_DIRECTORY).document(uid), dirFields, SetOptions.merge())
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not sync Dream Guard stats."))
    }

    suspend fun updateSleepActivityStats(
        todaySleepMinutes: Int,
        avgSleepMinutes: Int,
        dailySleepJson: String? = null,
        sleepMoodJson: String? = null,
    ): Result<Unit> = try {
        val uid = Firebase.auth.currentUser?.uid ?: return Result.success(Unit)
        val cleanToday = todaySleepMinutes.coerceIn(0, 1440)
        val cleanAvg = avgSleepMinutes.coerceIn(0, 1440)
        val dirFields = mapOf<String, Any>(
            "todaySleepMinutes" to cleanToday,
            "avgSleepMinutes" to cleanAvg,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val profileFields = mutableMapOf<String, Any>(
            "todaySleepMinutes" to cleanToday,
            "avgSleepMinutes" to cleanAvg,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        dailySleepJson?.trim()?.take(1950)?.takeIf { it.isNotEmpty() }?.let {
            profileFields["dailySleepJson"] = it
        }
        sleepMoodJson?.trim()?.take(2450)?.takeIf { it.isNotEmpty() }?.let {
            profileFields["sleepMoodJson"] = it
        }
        val profileSnap = db.collection(COLLECTION_PROFILES).document(uid).get().await()
        if (!profileSnap.exists()) return Result.success(Unit)
        val batch = db.batch()
        batch.set(db.collection(COLLECTION_PROFILES).document(uid), profileFields, SetOptions.merge())
        batch.set(db.collection(COLLECTION_DIRECTORY).document(uid), dirFields, SetOptions.merge())
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not sync sleep stats."))
    }

    suspend fun isHandleAvailableForMe(rawHandle: String, myUid: String): Boolean {
        val clean = normalizeArenaHandle(rawHandle)
        if (clean.length < 3) return false
        return runCatching {
            val snap = db.collection(COLLECTION_HANDLES).document(clean).get().await()
            !snap.exists() || snap.getString("userId") == myUid
        }.getOrDefault(false)
    }

    suspend fun saveMyArenaProfile(
        handleRaw: String,
        displayName: String,
        phoneRaw: String,
        birthDate: String,
        bio: String,
        avatarBase64: String?,
        countryCode: String = "",
        isPro: Boolean,
        proRingStyle: String,
        proAnimStyle: String,
        bubbleTintId: String = "sky",
        nameplateId: String? = null,
        nameplateUrl: String? = null,
        profileDesignId: String? = null,
        profileDesignUrl: String? = null,
        avatarDecorationId: String? = null,
        avatarDecorationUrl: String? = null,
        profileEffectId: String? = null,
        profileEffectUrl: String? = null,
    ): Result<ArenaUserProfile> = try {
        val uid = requireUid()
        val cleanHandle = normalizeArenaHandle(handleRaw)
        require(cleanHandle.length in 3..24) { "@username must be 3–24 letters, numbers, or _" }
        val cleanName = displayName.trim().take(60)
        require(cleanName.isNotEmpty()) { "Display name is required." }
        val cleanPhone = phoneRaw.trim().take(24)
        val phoneNorm = normalizeArenaPhone(cleanPhone)
        require(phoneNorm.length in 6..18) { "Enter a valid phone number (6–18 digits)." }
        val cleanBirthDate = birthDate.trim().take(30)
        require(cleanBirthDate.length >= 4) { "Select your birth date." }

        val safeRing = ArenaProRingStyle.byId(proRingStyle).id
        val safeAnim = if (isPro) ArenaProAnimStyle.byId(proAnimStyle).id else ArenaProAnimStyle.NONE.id
        val safeAvatar = avatarBase64?.takeIf { it.isNotBlank() && it.length <= 235_000 }
        val safeBio = bio.trim().take(240).takeIf { it.isNotEmpty() }
        val safeCountry = normalizeLoungeCountryCode(countryCode).uppercase()

        val safeNameplateId = nameplateId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
        val safeNameplateUrl = nameplateUrl?.trim()?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }
        val safeDesignId = profileDesignId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
        val safeDesignUrl = profileDesignUrl?.trim()?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }
        val safeDecoId = avatarDecorationId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
        val safeDecoUrl = avatarDecorationUrl?.trim()?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }
        val safeEffectId = profileEffectId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
        val safeEffectUrl = profileEffectUrl?.trim()?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }

        // Check handle & phone ownership before batch write
        val handleRef = db.collection(COLLECTION_HANDLES).document(cleanHandle)
        val handleSnap = handleRef.get().await()
        if (handleSnap.exists() && handleSnap.getString("userId") != uid) {
            throw IllegalArgumentException("@$cleanHandle is already claimed by another sleeper. Pick another @username.")
        }

        val phoneRef = db.collection(COLLECTION_PHONES).document(phoneNorm)
        val phoneSnap = phoneRef.get().await()
        if (phoneSnap.exists() && phoneSnap.getString("userId") != uid) {
            throw IllegalArgumentException("This phone number is already linked to another Arena account.")
        }

        // Preserve existing createdAt & clean old handle/phone indexes if owned by this user
        val profileRef = db.collection(COLLECTION_PROFILES).document(uid)
        val existingSnap = profileRef.get().await()
        val oldHandle = existingSnap.getString("handle")
        val oldPhone = existingSnap.getString("phoneNormalized")
        val existingCreatedAt = existingSnap.getTimestamp("createdAt")
        val existingStatusText = existingSnap.getString("statusText").orEmpty()
        val existingStatusEmoji = existingSnap.getString("statusEmoji").orEmpty()
        val existingStatusExpiresAtMs = existingSnap.getLong("statusExpiresAtMs") ?: 0L
        val existingStatusVisibility = existingSnap.getString("statusVisibility")?.takeIf { it in listOf("everyone", "contacts") } ?: "everyone"
        val existingPureSleep = (existingSnap.getLong("pureSleepMinutes") ?: 0L).toInt().coerceAtLeast(0)
        val existingDreamCoins = (existingSnap.getLong("dreamCoins") ?: 0L).toInt().coerceAtLeast(0)
        val existingBestNight = (existingSnap.getLong("bestNightMinutes") ?: 0L).toInt().coerceAtLeast(0)
        val existingGuardianLevel = (existingSnap.getLong("guardianLevel") ?: 1L).toInt().coerceIn(1, 100)
        val existingUpgrades = existingSnap.intMap("dreamGameUpgrades")
        val existingTodaySleep = (existingSnap.getLong("todaySleepMinutes") ?: 0L).toInt().coerceIn(0, 1440)
        val existingAvgSleep = (existingSnap.getLong("avgSleepMinutes") ?: 0L).toInt().coerceIn(0, 1440)
        val existingDailySleepJson = existingSnap.getString("dailySleepJson")?.takeIf { it.isNotBlank() }?.take(1950) ?: "{}"
        val existingSleepMoodJson = existingSnap.getString("sleepMoodJson")?.takeIf { it.isNotBlank() }?.take(2450) ?: "{}"
        val existingAutoReplyEnabled = existingSnap.getBoolean("autoReplyEnabled") == true
        val existingAutoReplyText = existingSnap.getString("autoReplyText").orEmpty()
        val existingAutoReplyImageUrl = existingSnap.getString("autoReplyImageUrl")?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }.orEmpty()
        val existingHomeServerCode = existingSnap.getString("homeServerCode").orEmpty().uppercase().take(8)
        val existingHomeServerJoinedAtMs = (existingSnap.getLong("homeServerJoinedAtMs") ?: 0L).coerceAtLeast(0L)
        val existingHomeServerSwitchTs = (existingSnap.get("homeServerSwitchTimestamps") as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong() }
            ?.takeLast(20)
            ?: emptyList()
        val existingHomeServerAds = (existingSnap.getLong("homeServerSwitchAdsWatched") ?: 0L).toInt().coerceIn(0, 3)

        val oldHandleRef = oldHandle?.takeIf { it.isNotBlank() && it != cleanHandle }?.let {
            val r = db.collection(COLLECTION_HANDLES).document(it)
            val s = r.get().await()
            if (s.exists() && s.getString("userId") == uid) r else null
        }
        val oldPhoneRef = oldPhone?.takeIf { it.isNotBlank() && it != phoneNorm }?.let {
            val r = db.collection(COLLECTION_PHONES).document(it)
            val s = r.get().await()
            if (s.exists() && s.getString("userId") == uid) r else null
        }

        val nowMs = System.currentTimeMillis()
        val batch = db.batch()

        oldHandleRef?.let { batch.delete(it) }
        oldPhoneRef?.let { batch.delete(it) }

        batch.set(
            handleRef,
            mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.set(
            db.collection(COLLECTION_PHONES).document(phoneNorm),
            mapOf(
                "userId" to uid,
                "handle" to cleanHandle,
                "displayName" to cleanName,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )

        val profileData = mutableMapOf<String, Any>(
            "handle" to cleanHandle,
            "displayName" to cleanName,
            "phoneNumber" to cleanPhone,
            "phoneNormalized" to phoneNorm,
            "birthDate" to cleanBirthDate,
            "countryCode" to safeCountry,
            "isPro" to isPro,
            "proRingStyle" to safeRing,
            "proAnimStyle" to safeAnim,
            "bubbleTintId" to bubbleTintId.take(24).ifBlank { "sky" },
            "statusText" to existingStatusText,
            "statusEmoji" to existingStatusEmoji,
            "statusExpiresAtMs" to existingStatusExpiresAtMs,
            "statusVisibility" to existingStatusVisibility,
            "pureSleepMinutes" to existingPureSleep,
            "dreamCoins" to existingDreamCoins,
            "bestNightMinutes" to existingBestNight,
            "guardianLevel" to existingGuardianLevel,
            "dreamGameUpgrades" to existingUpgrades,
            "todaySleepMinutes" to existingTodaySleep,
            "avgSleepMinutes" to existingAvgSleep,
            "dailySleepJson" to existingDailySleepJson,
            "sleepMoodJson" to existingSleepMoodJson,
            "autoReplyEnabled" to existingAutoReplyEnabled,
            "autoReplyText" to existingAutoReplyText.take(500),
            "autoReplyImageUrl" to existingAutoReplyImageUrl,
            "homeServerCode" to existingHomeServerCode,
            "homeServerJoinedAtMs" to existingHomeServerJoinedAtMs,
            "homeServerSwitchTimestamps" to existingHomeServerSwitchTs,
            "homeServerSwitchAdsWatched" to existingHomeServerAds,
            "lastSeenMs" to nowMs,
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (safeBio != null) profileData["bio"] = safeBio
        if (safeAvatar != null) profileData["avatarBase64"] = safeAvatar
        if (safeNameplateId != null) profileData["nameplateId"] = safeNameplateId
        if (safeNameplateUrl != null) profileData["nameplateUrl"] = safeNameplateUrl
        if (safeDesignId != null) profileData["profileDesignId"] = safeDesignId
        if (safeDesignUrl != null) profileData["profileDesignUrl"] = safeDesignUrl
        if (safeDecoId != null) profileData["avatarDecorationId"] = safeDecoId
        if (safeDecoUrl != null) profileData["avatarDecorationUrl"] = safeDecoUrl
        if (safeEffectId != null) profileData["profileEffectId"] = safeEffectId
        if (safeEffectUrl != null) profileData["profileEffectUrl"] = safeEffectUrl

        val dirPayload = mutableMapOf<String, Any>(
            "handle" to cleanHandle,
            "displayName" to cleanName,
            "countryCode" to safeCountry,
            "isPro" to isPro,
            "statusText" to existingStatusText,
            "statusEmoji" to existingStatusEmoji,
            "statusExpiresAtMs" to existingStatusExpiresAtMs,
            "statusVisibility" to existingStatusVisibility,
            "pureSleepMinutes" to existingPureSleep,
            "dreamCoins" to existingDreamCoins,
            "bestNightMinutes" to existingBestNight,
            "guardianLevel" to existingGuardianLevel,
            "todaySleepMinutes" to existingTodaySleep,
            "avgSleepMinutes" to existingAvgSleep,
            "homeServerCode" to existingHomeServerCode,
            "homeServerJoinedAtMs" to existingHomeServerJoinedAtMs,
            "lastSeenMs" to nowMs,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (safeBio != null) dirPayload["bio"] = safeBio
        if (safeAvatar != null) dirPayload["avatarBase64"] = safeAvatar
        if (safeNameplateId != null) dirPayload["nameplateId"] = safeNameplateId
        if (safeNameplateUrl != null) dirPayload["nameplateUrl"] = safeNameplateUrl
        if (safeDesignId != null) dirPayload["profileDesignId"] = safeDesignId
        if (safeDesignUrl != null) dirPayload["profileDesignUrl"] = safeDesignUrl
        if (safeDecoId != null) dirPayload["avatarDecorationId"] = safeDecoId
        if (safeDecoUrl != null) dirPayload["avatarDecorationUrl"] = safeDecoUrl
        if (safeEffectId != null) dirPayload["profileEffectId"] = safeEffectId
        if (safeEffectUrl != null) dirPayload["profileEffectUrl"] = safeEffectUrl

        batch.set(profileRef, profileData)
        batch.set(db.collection(COLLECTION_DIRECTORY).document(uid), dirPayload)
        batch.commit().await()

        Result.success(
            ArenaUserProfile(
                userId = uid,
                handle = cleanHandle,
                displayName = cleanName,
                phoneNumber = cleanPhone,
                phoneNormalized = phoneNorm,
                birthDate = cleanBirthDate,
                bio = safeBio.orEmpty(),
                avatarBase64 = safeAvatar,
                countryCode = safeCountry,
                isPro = isPro,
                proRingStyle = safeRing,
                proAnimStyle = safeAnim,
                bubbleTintId = bubbleTintId,
                nameplateId = safeNameplateId,
                nameplateUrl = safeNameplateUrl,
                profileDesignId = safeDesignId,
                profileDesignUrl = safeDesignUrl,
                avatarDecorationId = safeDecoId,
                avatarDecorationUrl = safeDecoUrl,
                profileEffectId = safeEffectId,
                profileEffectUrl = safeEffectUrl,
                statusText = existingStatusText,
                statusEmoji = existingStatusEmoji,
                statusExpiresAtMs = existingStatusExpiresAtMs,
                statusVisibility = existingStatusVisibility,
                pureSleepMinutes = existingPureSleep,
                dreamCoins = existingDreamCoins,
                bestNightMinutes = existingBestNight,
                guardianLevel = existingGuardianLevel,
                dreamGameUpgrades = existingUpgrades,
                todaySleepMinutes = existingTodaySleep,
                avgSleepMinutes = existingAvgSleep,
                dailySleepJson = existingDailySleepJson,
                sleepMoodJson = existingSleepMoodJson,
                autoReplyEnabled = existingAutoReplyEnabled,
                autoReplyText = existingAutoReplyText,
                autoReplyImageUrl = existingAutoReplyImageUrl,
                homeServerCode = existingHomeServerCode,
                homeServerJoinedAtMs = existingHomeServerJoinedAtMs,
                homeServerSwitchTimestamps = existingHomeServerSwitchTs,
                homeServerSwitchAdsWatched = existingHomeServerAds,
                lastSeenMs = nowMs,
                createdAt = existingCreatedAt?.toDate()?.time ?: nowMs,
                updatedAt = nowMs,
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to save Chat Arena profile."))
    }

    /**
     * Searches by phone number or @handle without bulk-listing all phone numbers.
     */
    suspend fun findMemberByPhoneOrHandle(query: String): Result<ArenaUserProfile?> = try {
        requireUid()
        val trimmed = query.trim()
        require(trimmed.isNotEmpty()) { "Enter a phone number or @username." }

        var matchedUid: String? = null
        if (trimmed.startsWith("@") || trimmed.any { it.isLetter() }) {
            val handle = normalizeArenaHandle(trimmed)
            if (handle.length >= 3) {
                val snap = db.collection(COLLECTION_HANDLES).document(handle).get().await()
                if (snap.exists()) matchedUid = snap.getString("userId")
            }
        } else {
            val digits = normalizeArenaPhone(trimmed)
            val candidates = linkedSetOf<String>()
            if (digits.length in 6..18) candidates += digits
            // Helpful regional prefix normalizations when user pastes local format
            if (digits.length == 11 && digits.startsWith("0")) {
                candidates += "880" + digits.drop(1) // Bangladesh +880
                candidates += "44" + digits.drop(1)
            }
            if (digits.length == 10) {
                candidates += "880$digits"
                candidates += "1$digits"
                candidates += "91$digits"
                candidates += "44$digits"
                candidates += "0$digits"
            }
            if (digits.startsWith("880") && digits.length > 10) {
                candidates += "0" + digits.drop(3)
            }
            for (key in candidates) {
                val snap = db.collection(COLLECTION_PHONES).document(key).get().await()
                if (snap.exists()) {
                    matchedUid = snap.getString("userId")
                    if (!matchedUid.isNullOrBlank()) break
                }
            }
        }

        if (matchedUid.isNullOrBlank()) {
            Result.success(null)
        } else {
            getArenaProfile(matchedUid)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Lookup failed."))
    }

    fun observeMyContacts(userId: String): Flow<Result<List<ArenaContact>>> =
        db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(SUBCOLLECTION_CONTACTS)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { doc ->
                    doc.toArenaContactOrNull()
                }.sortedBy { it.preferredName.lowercase() }
                Result.success(list)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to sync contacts.")))
            }

    suspend fun saveContactWithNickname(
        targetProfile: ArenaUserProfile,
        nickname: String,
    ): Result<Unit> = try {
        val uid = requireUid()
        val cleanNick = nickname.trim().take(60)
        val safeHandle = targetProfile.handle.lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .trim('_')
            .take(24)
            .let { if (it.length < 3) (it + "___").take(3) else it }
        val cleanPhone = targetProfile.phoneNumber.trim().take(24)
            .let { if (it.length in 6..24) it else "" }
        val payload = mutableMapOf<String, Any>(
            "handle" to safeHandle,
            "displayName" to targetProfile.displayName.trim().take(60).ifBlank { "@$safeHandle" },
            "phoneNumber" to cleanPhone,
            "nickname" to cleanNick,
            "isPro" to targetProfile.isPro,
            "proRingStyle" to ArenaProRingStyle.byId(targetProfile.proRingStyle).id,
            "proAnimStyle" to ArenaProAnimStyle.byId(targetProfile.proAnimStyle).id,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        targetProfile.avatarBase64?.takeIf { it.isNotBlank() && it.length <= 235_000 }?.let {
            payload["avatarBase64"] = it
        }
        targetProfile.avatarDecorationUrl?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }?.let {
            payload["avatarDecorationUrl"] = it
        }
        targetProfile.nameplateUrl?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }?.let {
            payload["nameplateUrl"] = it
        }
        db.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_CONTACTS)
            .document(targetProfile.userId)
            .set(payload)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not save contact nickname."))
    }

    suspend fun deleteContact(contactUid: String): Result<Unit> = try {
        val uid = requireUid()
        db.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_CONTACTS)
            .document(contactUid)
            .delete()
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not remove contact."))
    }

    // --- Admin Arena Events ---

    fun observeArenaEvents(): Flow<Result<List<ArenaEventBanner>>> =
        db.collection(COLLECTION_EVENTS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        ArenaEventDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )?.toDomain()
                }
                Result.success(list)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load arena events.")))
            }

    suspend fun publishArenaEvent(
        title: String,
        subtitle: String,
        category: String,
        rewardLabel: String,
        coverImageUrl: String?,
    ): Result<ArenaEventBanner> = try {
        val uid = requireUid()
        val cleanTitle = title.trim().take(140)
        val cleanSub = subtitle.trim().take(280)
        val cleanCat = if (category in ARENA_EVENT_CATEGORIES) category else ARENA_EVENT_CATEGORIES.first()
        val cleanReward = rewardLabel.trim().take(60).ifBlank { "+50 XP" }
        val cleanCover = coverImageUrl?.trim()?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }
        require(cleanTitle.isNotEmpty() && cleanSub.isNotEmpty()) {
            "Event title and subtitle are required."
        }
        val docId = "ev_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val payload = mutableMapOf<String, Any>(
            "title" to cleanTitle,
            "subtitle" to cleanSub,
            "category" to cleanCat,
            "rewardLabel" to cleanReward,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (cleanCover != null) payload["coverImageUrl"] = cleanCover
        db.collection(COLLECTION_EVENTS).document(docId).set(payload).await()
        Result.success(
            ArenaEventBanner(
                id = docId,
                title = cleanTitle,
                subtitle = cleanSub,
                category = cleanCat,
                rewardLabel = cleanReward,
                coverImageUrl = cleanCover,
                createdBy = uid,
                createdAt = System.currentTimeMillis(),
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to publish Arena event."))
    }

    suspend fun deleteArenaEvent(eventId: String): Result<Unit> = try {
        db.collection(COLLECTION_EVENTS).document(eventId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to delete Arena event."))
    }

    suspend fun deleteArenaEventAndRoom(eventId: String, chatId: String): Result<Unit> = try {
        val uid = requireUid()
        if (eventId.isNotBlank()) {
            runCatching { db.collection(COLLECTION_EVENTS).document(eventId).delete().await() }
        }
        val targetChatId = chatId.ifBlank { if (eventId.isNotBlank()) eventChatIdFor(eventId) else "" }
        if (targetChatId.isNotBlank()) {
            deleteChatMessagesAndRoom(targetChatId, uid)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to delete event and chat room."))
    }

    suspend fun deleteArenaConversation(chatId: String): Result<Unit> = try {
        val uid = requireUid()
        deleteChatMessagesAndRoom(chatId, uid)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to delete conversation."))
    }

    private suspend fun deleteChatMessagesAndRoom(chatId: String, currentUid: String) {
        val roomRef = db.collection(COLLECTION_CHATS).document(chatId)
        val isPublicRoom = isRegionalLoungeChatId(chatId) || isEventChatId(chatId)
        while (true) {
            val baseCol = roomRef.collection(SUBCOLLECTION_MESSAGES)
            val query = if (isPublicRoom) {
                baseCol.limit(200)
            } else {
                // Required by Firestore list rules: DM messages allow list only when
                // the query proves membership via memberUids array-contains.
                baseCol.whereArrayContains("memberUids", currentUid).limit(200)
            }
            val msgsSnap = query.get().await()
            if (msgsSnap.isEmpty) break
            val batch = db.batch()
            msgsSnap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            if (msgsSnap.size() < 200) break
        }
        val roomSnap = roomRef.get().await()
        if (roomSnap.exists()) {
            roomRef.delete().await()
        }
    }

    // --- Admin Home Page Dynamic Banners ---

    fun observeHomeBanners(): Flow<Result<List<HomeBanner>>> =
        db.collection(COLLECTION_HOME_BANNERS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { it.toHomeBannerOrNull() }
                Result.success(list)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load Home banners.")))
            }

    suspend fun publishHomeBanner(
        title: String,
        content: String,
        imageUrl: String,
        buttonText: String,
        actionRoute: String,
    ): Result<HomeBanner> = try {
        val uid = requireUid()
        val cleanTitle = title.trim().take(100)
        val cleanContent = content.trim().take(240)
        val cleanImg = imageUrl.trim()
        val cleanBtn = buttonText.trim().take(32).ifBlank { "Explore" }
        val cleanRoute = actionRoute.trim().take(40).ifBlank { "explore" }
        require(cleanTitle.isNotEmpty() && cleanContent.isNotEmpty()) {
            "Banner title and content are required."
        }
        require(FirestoreExploreRepository.isValidHttpsUrl(cleanImg)) {
            "Banner image URL must start with https://"
        }
        val docId = "hb_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val payload = mapOf(
            "title" to cleanTitle,
            "content" to cleanContent,
            "imageUrl" to cleanImg,
            "buttonText" to cleanBtn,
            "actionRoute" to cleanRoute,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_HOME_BANNERS).document(docId).set(payload).await()
        Result.success(
            HomeBanner(
                id = docId,
                title = cleanTitle,
                content = cleanContent,
                imageUrl = cleanImg,
                buttonText = cleanBtn,
                actionRoute = cleanRoute,
                createdBy = uid,
                createdAt = System.currentTimeMillis(),
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to publish Home banner."))
    }

    suspend fun updateHomeBanner(
        bannerId: String,
        title: String,
        content: String,
        imageUrl: String,
        buttonText: String,
        actionRoute: String,
    ): Result<Unit> = try {
        val cleanTitle = title.trim().take(100)
        val cleanContent = content.trim().take(240)
        val cleanImg = imageUrl.trim()
        val cleanBtn = buttonText.trim().take(32).ifBlank { "Explore" }
        val cleanRoute = actionRoute.trim().take(40).ifBlank { "explore" }
        require(cleanTitle.isNotEmpty() && cleanContent.isNotEmpty()) { "Title and content are required." }
        require(FirestoreExploreRepository.isValidHttpsUrl(cleanImg)) { "Image URL must start with https://" }
        db.collection(COLLECTION_HOME_BANNERS).document(bannerId).update(
            mapOf(
                "title" to cleanTitle,
                "content" to cleanContent,
                "imageUrl" to cleanImg,
                "buttonText" to cleanBtn,
                "actionRoute" to cleanRoute,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to update Home banner."))
    }

    suspend fun deleteHomeBanner(bannerId: String): Result<Unit> = try {
        db.collection(COLLECTION_HOME_BANNERS).document(bannerId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to delete Home banner."))
    }

    // --- Admin Top Ticker Advertisements ---

    fun observeAllAdvertisements(): Flow<Result<List<com.example.ads.AppAdvertisement>>> =
        db.collection(COLLECTION_ADVERTISEMENTS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                Result.success(snap.documents.mapNotNull { it.toAppAdvertisementOrNull() })
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load advertisements.")))
            }

    suspend fun publishAdvertisement(
        title: String,
        description: String,
        imageUrl: String,
        sourceLabel: String,
        colorHex: String,
        active: Boolean,
        actionRoute: String = "",
        actionLabel: String = "",
    ): Result<com.example.ads.AppAdvertisement> = try {
        val uid = requireUid()
        val cleanTitle = title.trim().take(160)
        val cleanDesc = description.trim().take(800)
        val cleanImg = imageUrl.trim().take(500)
        val cleanSource = sourceLabel.trim().take(60)
        val cleanHex = com.example.ads.sanitizeAdColorHex(colorHex)
        val cleanRoute = actionRoute.trim().take(300)
        val cleanActionLabel = actionLabel.trim().take(40)
        require(cleanTitle.isNotEmpty() && cleanDesc.isNotEmpty()) {
            "Title and description are required."
        }
        require(cleanImg.isEmpty() || FirestoreExploreRepository.isValidHttpsUrl(cleanImg)) {
            "Image URL must be blank or start with https://"
        }
        val docId = "ad_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val payload = hashMapOf<String, Any>(
            "title" to cleanTitle,
            "description" to cleanDesc,
            "imageUrl" to cleanImg,
            "sourceLabel" to cleanSource,
            "colorHex" to cleanHex,
            "active" to active,
            "actionRoute" to cleanRoute,
            "actionLabel" to cleanActionLabel,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_ADVERTISEMENTS).document(docId).set(payload).await()
        val now = System.currentTimeMillis()
        Result.success(
            com.example.ads.AppAdvertisement(
                id = docId,
                title = cleanTitle,
                description = cleanDesc,
                imageUrl = cleanImg,
                sourceLabel = cleanSource,
                colorHex = cleanHex,
                active = active,
                actionRoute = cleanRoute,
                actionLabel = cleanActionLabel,
                createdBy = uid,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to publish advertisement."))
    }

    suspend fun updateAdvertisement(
        adId: String,
        title: String,
        description: String,
        imageUrl: String,
        sourceLabel: String,
        colorHex: String,
        active: Boolean,
        actionRoute: String = "",
        actionLabel: String = "",
    ): Result<Unit> = try {
        val cleanTitle = title.trim().take(160)
        val cleanDesc = description.trim().take(800)
        val cleanImg = imageUrl.trim().take(500)
        val cleanSource = sourceLabel.trim().take(60)
        val cleanHex = com.example.ads.sanitizeAdColorHex(colorHex)
        val cleanRoute = actionRoute.trim().take(300)
        val cleanActionLabel = actionLabel.trim().take(40)
        require(cleanTitle.isNotEmpty() && cleanDesc.isNotEmpty()) {
            "Title and description are required."
        }
        require(cleanImg.isEmpty() || FirestoreExploreRepository.isValidHttpsUrl(cleanImg)) {
            "Image URL must be blank or start with https://"
        }
        db.collection(COLLECTION_ADVERTISEMENTS).document(adId).update(
            mapOf(
                "title" to cleanTitle,
                "description" to cleanDesc,
                "imageUrl" to cleanImg,
                "sourceLabel" to cleanSource,
                "colorHex" to cleanHex,
                "active" to active,
                "actionRoute" to cleanRoute,
                "actionLabel" to cleanActionLabel,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to update advertisement."))
    }

    suspend fun deleteAdvertisement(adId: String): Result<Unit> = try {
        db.collection(COLLECTION_ADVERTISEMENTS).document(adId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to delete advertisement."))
    }

    // --- Admin Discord-Style Profile Cosmetics ---

    fun observeArenaCosmetics(): Flow<Result<List<ArenaCosmeticItem>>> =
        db.collection(COLLECTION_COSMETICS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { doc ->
                    doc.toArenaCosmeticOrNull()
                }
                Result.success(list)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load profile cosmetics.")))
            }

    suspend fun publishArenaCosmetic(
        title: String,
        categoryId: String,
        imageUrl: String,
        isProOnly: Boolean,
        sperxPrice: Int = 0,
    ): Result<ArenaCosmeticItem> = try {
        val uid = requireUid()
        val cleanTitle = title.trim().take(80)
        val cleanUrl = imageUrl.trim()
        val validCat = ArenaCosmeticCategory.byId(categoryId).id
        val safePrice = sperxPrice.coerceIn(0, 100_000)
        require(cleanTitle.isNotEmpty()) { "Enter a collectible title." }
        require(com.example.ui.components.CosmeticMediaSupport.isValidCosmeticSource(cleanUrl)) {
            "Enter a valid https:// animation URL or upload an image from your phone."
        }
        val docId = "cos_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val payload = mapOf(
            "title" to cleanTitle,
            "category" to validCat,
            "imageUrl" to cleanUrl,
            "isProOnly" to isProOnly,
            "sperxPrice" to safePrice,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_COSMETICS).document(docId).set(payload).await()
        Result.success(
            ArenaCosmeticItem(
                id = docId,
                title = cleanTitle,
                category = validCat,
                imageUrl = cleanUrl,
                isProOnly = isProOnly,
                sperxPrice = safePrice,
                createdBy = uid,
                createdAt = System.currentTimeMillis(),
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to publish collectible."))
    }

    suspend fun updateArenaCosmetic(
        itemId: String,
        title: String,
        categoryId: String,
        imageUrl: String,
        isProOnly: Boolean,
        sperxPrice: Int = 0,
    ): Result<Unit> = try {
        requireUid()
        val cleanTitle = title.trim().take(80)
        val cleanUrl = imageUrl.trim()
        val validCat = ArenaCosmeticCategory.byId(categoryId).id
        val safePrice = sperxPrice.coerceIn(0, 100_000)
        require(cleanTitle.isNotEmpty()) { "Enter a collectible title." }
        require(com.example.ui.components.CosmeticMediaSupport.isValidCosmeticSource(cleanUrl)) {
            "Enter a valid https:// animation URL or upload an image from your phone."
        }
        db.collection(COLLECTION_COSMETICS).document(itemId).update(
            mapOf(
                "title" to cleanTitle,
                "category" to validCat,
                "imageUrl" to cleanUrl,
                "isProOnly" to isProOnly,
                "sperxPrice" to safePrice,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to update collectible."))
    }

    suspend fun deleteArenaCosmetic(itemId: String): Result<Unit> = try {
        db.collection(COLLECTION_COSMETICS).document(itemId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to delete collectible."))
    }

    fun observeOwnedCosmeticIds(userId: String): Flow<Result<Set<String>>> =
        db.collection("users").document(userId).collection("owned_cosmetics")
            .snapshots()
            .map { snap ->
                Result.success(snap.documents.map { it.id }.toSet())
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load owned collectibles.")))
            }

    suspend fun markCosmeticOwned(
        userId: String,
        itemId: String,
        title: String,
        sperxPrice: Int,
    ): Result<Unit> = try {
        val payload = mapOf(
            "itemId" to itemId,
            "title" to title.trim().take(100),
            "sperxPrice" to sperxPrice.coerceIn(0, 100_000),
            "purchasedAtMs" to System.currentTimeMillis(),
        )
        db.collection("users").document(userId).collection("owned_cosmetics")
            .document(itemId)
            .set(payload)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to record collectible ownership."))
    }

    // --- Chat Rooms & Messages ---

    fun observeMyDmRooms(userId: String): Flow<Result<List<ArenaChatRoom>>> =
        db.collection(COLLECTION_CHATS)
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { doc ->
                    doc.toArenaChatRoomOrNull()
                }.sortedByDescending { it.lastMessageAtMs }
                Result.success(list)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to sync DM conversations.")))
            }

    fun observeGlobalRoom(
        loungeChatId: String = GLOBAL_SLEEP_ARENA_CHAT_ID,
        defaultTitle: String = "Sleep Arena Lounge",
    ): Flow<Result<ArenaChatRoom?>> =
        db.collection(COLLECTION_CHATS)
            .document(loungeChatId)
            .snapshots()
            .map { snap ->
                val room = if (snap.exists()) {
                    snap.toArenaChatRoomOrNull()
                } else {
                    ArenaChatRoom(
                        id = loungeChatId,
                        isGlobal = true,
                        title = defaultTitle,
                    )
                }
                Result.success(room)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to sync $defaultTitle.")))
            }

    fun observeChatRoom(chatId: String): Flow<Result<ArenaChatRoom?>> =
        db.collection(COLLECTION_CHATS)
            .document(chatId)
            .snapshots()
            .map { snap -> Result.success(snap.toArenaChatRoomOrNull()) }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to sync conversation.")))
            }

    fun observeChatMessages(chatId: String, currentUid: String): Flow<Result<List<ArenaMessage>>> {
        val baseRef = db.collection(COLLECTION_CHATS)
            .document(chatId)
            .collection(SUBCOLLECTION_MESSAGES)
        val query = if (isRegionalLoungeChatId(chatId) || isEventChatId(chatId)) {
            baseRef.orderBy("createdAt", Query.Direction.ASCENDING).limitToLast(200)
        } else {
            // Single whereArrayContains aligns 100% with security rule without requiring composite index
            baseRef.whereArrayContains("memberUids", currentUid)
        }
        return query.snapshots(MetadataChanges.INCLUDE)
            .map { snap ->
                val list = snap.documents.mapNotNull { doc ->
                    doc.toArenaMessageOrNull()
                }.sortedBy { it.createdAt }
                Result.success(list)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load messages.")))
            }
    }

    suspend fun sendMessage(
        messageId: String,
        chatId: String,
        memberUids: List<String>,
        roomTitle: String,
        senderProfile: ArenaUserProfile,
        text: String,
        messageType: String = "TEXT",
        replyToId: String? = null,
        replyToText: String? = null,
        replyToSenderName: String? = null,
        challengeTitle: String? = null,
        challengeReward: String? = null,
        challengeStatus: String? = null,
        voiceBase64: String? = null,
        voiceDurationSec: Int = 0,
        stickerUrl: String? = null,
        mediaUrl: String? = null,
        mediaBase64: String? = null,
        mediaName: String? = null,
        mediaMime: String? = null,
        mediaSizeBytes: Long = 0L,
        clearActiveTyping: Boolean = false,
    ): Result<Unit> = try {
        val uid = requireUid()
        val isGlobal = isRegionalLoungeChatId(chatId)
        val isEvent = isEventChatId(chatId)
        val finalMembers = if (isGlobal || isEvent) emptyList() else memberUids.distinct().take(2)
        if (!isGlobal && !isEvent) {
            require(uid in finalMembers && finalMembers.size == 2) {
                "Direct chats require both members."
            }
        }
        val safeType = when (messageType) {
            "CHALLENGE", "VOICE", "STICKER", "IMAGE", "FILE" -> messageType
            else -> "TEXT"
        }
        val cleanText = text.trim().take(2000)
        require(
            cleanText.isNotEmpty() ||
                safeType == "CHALLENGE" ||
                (safeType == "VOICE" && !voiceBase64.isNullOrBlank()) ||
                (safeType == "STICKER" && !stickerUrl.isNullOrBlank()) ||
                (safeType == "IMAGE" && (!mediaBase64.isNullOrBlank() || !mediaUrl.isNullOrBlank())) ||
                (safeType == "FILE" && (!mediaBase64.isNullOrBlank() || !mediaUrl.isNullOrBlank())),
        ) { "Message cannot be empty." }

        val safeHandle = senderProfile.handle.lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .trim('_')
            .take(24)
            .let { if (it.length < 3) (it + "___").take(3) else it }

        val msgPayload = mutableMapOf<String, Any>(
            "chatId" to chatId,
            "memberUids" to finalMembers,
            "senderUid" to uid,
            "senderName" to senderProfile.displayName.take(80).ifBlank { "@$safeHandle" },
            "senderHandle" to safeHandle,
            "senderIsPro" to senderProfile.isPro,
            "senderProRingStyle" to ArenaProRingStyle.byId(senderProfile.proRingStyle).id,
            "senderProAnimStyle" to (if (senderProfile.isPro) ArenaProAnimStyle.byId(senderProfile.proAnimStyle).id else ArenaProAnimStyle.NONE.id),
            "text" to cleanText,
            "messageType" to safeType,
            "isEdited" to false,
            "deletedForEveryone" to false,
            "deletedForUids" to emptyList<String>(),
            "reactions" to emptyMap<String, String>(),
            "deliveredToUids" to listOf(uid),
            "readByUids" to listOf(uid),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        // NOTE: Do NOT duplicate senderAvatarBase64 (up to 235 KB) inside every message document;
        // sender avatars & cosmetics are hydrated once from arena_profiles/arena_directory for instant sends.
        senderProfile.avatarDecorationUrl?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }?.let {
            msgPayload["senderAvatarDecorationUrl"] = it
        }
        senderProfile.nameplateUrl?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }?.let {
            msgPayload["senderNameplateUrl"] = it
        }
        replyToId?.takeIf { it.isNotBlank() }?.let { msgPayload["replyToId"] = it.take(128) }
        replyToText?.takeIf { it.isNotBlank() }?.let { msgPayload["replyToText"] = it.take(300) }
        replyToSenderName?.takeIf { it.isNotBlank() }?.let { msgPayload["replyToSenderName"] = it.take(80) }
        challengeTitle?.takeIf { it.isNotBlank() }?.let { msgPayload["challengeTitle"] = it.take(140) }
        challengeReward?.takeIf { it.isNotBlank() }?.let { msgPayload["challengeReward"] = it.take(60) }
        challengeStatus?.takeIf { it in listOf("INVITED", "ACCEPTED", "COMPLETED") }?.let {
            msgPayload["challengeStatus"] = it
        }
        voiceBase64?.takeIf { it.isNotBlank() && it.length <= 280_000 }?.let {
            msgPayload["voiceBase64"] = it
            msgPayload["voiceDurationSec"] = voiceDurationSec.coerceIn(1, 35)
        }
        stickerUrl?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }?.let {
            msgPayload["stickerUrl"] = it
        }
        mediaUrl?.takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }?.let {
            msgPayload["mediaUrl"] = it
        }
        mediaBase64?.takeIf { it.isNotBlank() && it.length <= 680_000 }?.let {
            msgPayload["mediaBase64"] = it
        }
        mediaName?.takeIf { it.isNotBlank() }?.let { msgPayload["mediaName"] = it.take(120) }
        mediaMime?.takeIf { it.isNotBlank() }?.let { msgPayload["mediaMime"] = it.take(80) }
        if (mediaSizeBytes > 0L) msgPayload["mediaSizeBytes"] = mediaSizeBytes

        val nowMs = System.currentTimeMillis()
        val roomPreview = when (safeType) {
            "CHALLENGE" -> "Challenge: ${challengeTitle ?: cleanText}".take(400)
            "VOICE" -> "🎤 Voice note (${voiceDurationSec.coerceAtLeast(1)}s)"
            "STICKER" -> "${cleanText.ifBlank { "✨" }} Sticker".take(400)
            "IMAGE" -> if (cleanText.isNotBlank()) "📷 $cleanText".take(400) else "📷 Photo"
            "FILE" -> "📄 ${(mediaName ?: cleanText).ifBlank { "Document" }}".take(400)
            else -> cleanText.take(400)
        }
        val roomPayload: Map<String, Any> = if (isEvent) {
            mapOf(
                "isGlobal" to false,
                "isEvent" to true,
                "title" to roomTitle.trim().take(100).ifBlank { "Event Room" },
                "lastMessageText" to roomPreview,
                "lastMessageSenderUid" to uid,
                "lastMessageSenderName" to senderProfile.displayName.take(80).ifBlank { "@${senderProfile.handle}" },
                "lastMessageId" to messageId.take(128),
                "lastMessageAtMs" to nowMs,
                "lastMessageDeliveredToUids" to listOf(uid),
                "lastMessageReadByUids" to listOf(uid),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        } else {
            mapOf(
                "isGlobal" to isGlobal,
                "title" to roomTitle.trim().take(100).ifBlank { "Sleep Arena" },
                "memberUids" to finalMembers,
                "lastMessageText" to roomPreview,
                "lastMessageSenderUid" to uid,
                "lastMessageSenderName" to senderProfile.displayName.take(80).ifBlank { "@${senderProfile.handle}" },
                "lastMessageId" to messageId.take(128),
                "lastMessageAtMs" to nowMs,
                "lastMessageDeliveredToUids" to listOf(uid),
                "lastMessageReadByUids" to listOf(uid),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        }

        val batch = db.batch()
        val roomRef = db.collection(COLLECTION_CHATS).document(chatId)
        val msgRef = roomRef.collection(SUBCOLLECTION_MESSAGES).document(messageId)
        batch.set(roomRef, roomPayload, SetOptions.merge())
        batch.set(msgRef, msgPayload)
        batch.commit().await()
        FirestoreQuotaGuard.markWriteSucceeded()
        if (!isGlobal && clearActiveTyping) {
            runCatching {
                roomRef.update(
                    mapOf(
                        "typingByUid.$uid" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to send message."))
    }

    suspend fun markMessagesDelivered(chatId: String, messageIds: List<String>, uid: String) {
        if (messageIds.isEmpty() || FirestoreQuotaGuard.isBackedOff()) return
        if (isRegionalLoungeChatId(chatId) || isEventChatId(chatId)) return
        runCatching {
            val roomRef = db.collection(COLLECTION_CHATS).document(chatId)
            val msgsRef = roomRef.collection(SUBCOLLECTION_MESSAGES)
            val targetIds = messageIds.distinct().take(25)
            val batch = db.batch()
            targetIds.forEach { msgId ->
                batch.update(
                    msgsRef.document(msgId),
                    mapOf(
                        "deliveredToUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.update(
                roomRef,
                mapOf(
                    "lastMessageDeliveredToUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
        }.onFailure { err ->
            if (FirestoreQuotaGuard.isQuotaError(err)) FirestoreQuotaGuard.markQuotaExceeded()
        }
    }

    suspend fun markMessagesRead(chatId: String, messageIds: List<String>, uid: String): Result<Unit> {
        if (messageIds.isEmpty() || FirestoreQuotaGuard.isBackedOff()) return Result.success(Unit)
        if (isRegionalLoungeChatId(chatId) || isEventChatId(chatId)) return Result.success(Unit)
        return try {
            val roomRef = db.collection(COLLECTION_CHATS).document(chatId)
            val msgsRef = roomRef.collection(SUBCOLLECTION_MESSAGES)
            val targetIds = messageIds.distinct().take(30)
            val batch = db.batch()
            targetIds.forEach { msgId ->
                batch.update(
                    msgsRef.document(msgId),
                    mapOf(
                        "deliveredToUids" to FieldValue.arrayUnion(uid),
                        "readByUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.update(
                roomRef,
                mapOf(
                    "lastMessageDeliveredToUids" to FieldValue.arrayUnion(uid),
                    "lastMessageReadByUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapError(e, "Failed to mark read."))
        }
    }

    suspend fun markAllUnreadInChatAsRead(chatId: String, uid: String): Result<Unit> = try {
        val baseRef = db.collection(COLLECTION_CHATS).document(chatId).collection(SUBCOLLECTION_MESSAGES)
        val snap = if (isRegionalLoungeChatId(chatId) || isEventChatId(chatId)) {
            baseRef.orderBy("createdAt", Query.Direction.DESCENDING).limit(40).get().await()
        } else {
            baseRef.whereArrayContains("memberUids", uid).get().await()
        }
        val unreadIds = snap.documents.mapNotNull { doc ->
            val msg = doc.toObject(ArenaMessageDoc::class.java) ?: return@mapNotNull null
            if (msg.senderUid != uid && uid !in msg.readByUids) doc.id else null
        }
        markMessagesRead(chatId, unreadIds, uid)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to mark chat read."))
    }

    suspend fun editOwnMessage(
        chatId: String,
        messageId: String,
        newText: String,
        allowEmpty: Boolean = false,
    ): Result<Unit> = try {
        requireUid()
        val clean = newText.trim().take(2000)
        if (!allowEmpty) {
            require(clean.isNotEmpty()) { "Edited message cannot be empty." }
        }
        db.collection(COLLECTION_CHATS)
            .document(chatId)
            .collection(SUBCOLLECTION_MESSAGES)
            .document(messageId)
            .update(
                mapOf(
                    "text" to clean,
                    "isEdited" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not edit message."))
    }

    suspend fun toggleMessageReaction(chatId: String, message: ArenaMessage, emoji: String): Result<Unit> = try {
        val uid = requireUid()
        val nextReactions = message.reactions.toMutableMap()
        if (nextReactions[uid] == emoji) {
            nextReactions.remove(uid)
        } else {
            nextReactions[uid] = emoji
        }
        db.collection(COLLECTION_CHATS)
            .document(chatId)
            .collection(SUBCOLLECTION_MESSAGES)
            .document(message.id)
            .update(
                mapOf(
                    "reactions" to nextReactions,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not update reaction."))
    }

    suspend fun deleteMessageForMe(chatId: String, messageId: String): Result<Unit> = try {
        val uid = requireUid()
        db.collection(COLLECTION_CHATS)
            .document(chatId)
            .collection(SUBCOLLECTION_MESSAGES)
            .document(messageId)
            .update(
                mapOf(
                    "deletedForUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not delete message for you."))
    }

    suspend fun deleteMessageForEveryone(chatId: String, messageId: String): Result<Unit> = try {
        val uid = requireUid()
        val messagesCol = db.collection(COLLECTION_CHATS)
            .document(chatId)
            .collection(SUBCOLLECTION_MESSAGES)
        val msgRef = messagesCol.document(messageId)
        val msgSnap = msgRef.get().await()
        if (!msgSnap.exists()) {
            throw IllegalStateException("Message not found.")
        }
        val senderUid = msgSnap.getString("senderUid").orEmpty()
        if (senderUid != uid) {
            throw IllegalStateException("You can only delete your own messages for everyone.")
        }
        if (msgSnap.getBoolean("deletedForEveryone") == true) {
            return Result.success(Unit)
        }
        val createdAtMs = msgSnap.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
        if (System.currentTimeMillis() - createdAtMs >= 86_400_000L) {
            throw IllegalStateException("Messages older than 24 hours can only be deleted for you.")
        }
        val latestTenSnap = messagesCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(10)
            .get()
            .await()
        val inLatestTen = latestTenSnap.documents.any { it.id == messageId }
        if (!inLatestTen) {
            throw IllegalStateException("Delete for everyone is only available for the latest 10 messages.")
        }
        msgRef.update(
            mapOf(
                "text" to "",
                "deletedForEveryone" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not delete message for everyone."))
    }

    suspend fun updateChallengeStatus(chatId: String, messageId: String, nextStatus: String): Result<Unit> = try {
        val uid = requireUid()
        require(nextStatus in listOf("INVITED", "ACCEPTED", "COMPLETED")) { "Invalid challenge state." }
        db.collection(COLLECTION_CHATS)
            .document(chatId)
            .collection(SUBCOLLECTION_MESSAGES)
            .document(messageId)
            .update(
                mapOf(
                    "challengeStatus" to nextStatus,
                    "deliveredToUids" to FieldValue.arrayUnion(uid),
                    "readByUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not update challenge."))
    }

    /**
     * Used cleanly from Notification Inline Reply BroadcastReceiver.
     */
    suspend fun sendQuickReplyFromNotification(
        chatId: String,
        replyText: String,
    ): Result<Unit> = try {
        val uid = requireUid()
        val myProfile = getArenaProfile(uid).getOrNull()
            ?: throw IllegalStateException("Complete your Chat Arena profile first.")
        val isGlobal = isRegionalLoungeChatId(chatId)
        val members = if (isGlobal) {
            emptyList()
        } else if (chatId.startsWith("dm_")) {
            val roomSnap = db.collection(COLLECTION_CHATS).document(chatId).get().await()
            val existingMembers = (roomSnap.get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            if (existingMembers.size == 2 && uid in existingMembers) {
                existingMembers
            } else {
                // Reconstruct dm_{uidA}_{uidB}
                val body = chatId.removePrefix("dm_")
                val idx = body.indexOf("_")
                if (idx > 0 && idx < body.lastIndex) {
                    dmChatIdFor(body.substring(0, idx), body.substring(idx + 1))
                    listOf(body.substring(0, idx), body.substring(idx + 1))
                } else {
                    emptyList()
                }
            }
        } else {
            emptyList()
        }
        val msgId = "msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        sendMessage(
            messageId = msgId,
            chatId = chatId,
            memberUids = members,
            roomTitle = if (isGlobal) "Sleep Arena Lounge" else myProfile.displayName,
            senderProfile = myProfile,
            text = replyText,
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not send reply."))
    }

    // --- Presence Heartbeat, Typing Indicators, Pinned Lounge Announcements, Blocks & Reports ---

    suspend fun touchPresence() {
        if (FirestoreQuotaGuard.isBackedOff()) return
        val uid = Firebase.auth.currentUser?.uid ?: return
        val now = System.currentTimeMillis()
        runCatching {
            val batch = db.batch()
            val payload = mapOf(
                "lastSeenMs" to now,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.update(db.collection(COLLECTION_PROFILES).document(uid), payload)
            batch.update(db.collection(COLLECTION_DIRECTORY).document(uid), payload)
            batch.commit().await()
        }.onFailure { err ->
            if (FirestoreQuotaGuard.isQuotaError(err)) FirestoreQuotaGuard.markQuotaExceeded()
        }
    }

    suspend fun setOfflinePresence() {
        if (FirestoreQuotaGuard.isBackedOff()) return
        val uid = Firebase.auth.currentUser?.uid ?: return
        // Stamp 60s behind so peers immediately see Offline / Last seen 1m ago on background or exit.
        val offlineTs = (System.currentTimeMillis() - 60_000L).coerceAtLeast(1L)
        runCatching {
            val batch = db.batch()
            val payload = mapOf(
                "lastSeenMs" to offlineTs,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.update(db.collection(COLLECTION_PROFILES).document(uid), payload)
            batch.update(db.collection(COLLECTION_DIRECTORY).document(uid), payload)
            batch.commit().await()
        }.onFailure { err ->
            if (FirestoreQuotaGuard.isQuotaError(err)) FirestoreQuotaGuard.markQuotaExceeded()
        }
    }

    suspend fun setTypingState(
        chatId: String,
        isTyping: Boolean,
        memberUids: List<String> = emptyList(),
        roomTitle: String = "Direct Chat",
    ) {
        if (FirestoreQuotaGuard.isBackedOff()) return
        val uid = Firebase.auth.currentUser?.uid ?: return
        if (isRegionalLoungeChatId(chatId) || isEventChatId(chatId)) return
        val roomRef = db.collection(COLLECTION_CHATS).document(chatId)
        val now = System.currentTimeMillis()
        val value: Any = if (isTyping) now else FieldValue.delete()
        val updated = runCatching {
            roomRef.update(
                mapOf(
                    "typingByUid.$uid" to value,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
        updated.exceptionOrNull()?.let { err ->
            if (FirestoreQuotaGuard.isQuotaError(err)) {
                FirestoreQuotaGuard.markQuotaExceeded()
                return
            }
        }
        val err = updated.exceptionOrNull()
        val isNotFound = err is FirebaseFirestoreException && err.code == FirebaseFirestoreException.Code.NOT_FOUND
        if (isNotFound && isTyping && !isEventChatId(chatId)) {
            val finalMembers = memberUids.filter { it.isNotBlank() }.distinct().take(2)
            if (uid in finalMembers && finalMembers.size == 2) {
                runCatching {
                    roomRef.set(
                        mapOf(
                            "isGlobal" to false,
                            "title" to roomTitle.trim().take(100).ifBlank { "Direct Chat" },
                            "memberUids" to finalMembers,
                            "lastMessageText" to "",
                            "lastMessageSenderUid" to "",
                            "lastMessageSenderName" to "",
                            "lastMessageId" to "",
                            "lastMessageAtMs" to 0L,
                            "typingByUid" to mapOf(uid to now),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                        SetOptions.merge(),
                    ).await()
                }
            }
        }
    }

    fun observeAnnouncements(): Flow<Result<Map<String, ArenaAnnouncement>>> =
        db.collection(COLLECTION_ANNOUNCEMENTS)
            .snapshots()
            .map { snap ->
                val map = snap.documents.mapNotNull { doc ->
                    val title = doc.getString("title")?.trim().orEmpty()
                    val body = doc.getString("body")?.trim().orEmpty()
                    if (title.isEmpty() || body.isEmpty()) return@mapNotNull null
                    doc.id to ArenaAnnouncement(
                        chatId = doc.id,
                        title = title,
                        body = body,
                        updatedByName = doc.getString("updatedByName").orEmpty().ifBlank { "Smilesleep Admin" },
                        updatedAtMs = doc.getLong("updatedAtMs") ?: System.currentTimeMillis(),
                    )
                }.toMap()
                Result.success(map)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load announcements.")))
            }

    suspend fun setLoungeAnnouncement(
        chatId: String,
        title: String,
        body: String,
        updatedByName: String,
    ): Result<Unit> = try {
        requireUid()
        require(isRegionalLoungeChatId(chatId)) { "Announcements are only for Lounge rooms." }
        val cleanTitle = title.trim().take(100)
        val cleanBody = body.trim().take(400)
        require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) { "Title and announcement message are required." }
        db.collection(COLLECTION_ANNOUNCEMENTS).document(chatId).set(
            mapOf(
                "title" to cleanTitle,
                "body" to cleanBody,
                "updatedByName" to updatedByName.trim().take(80).ifBlank { "Smilesleep Admin" },
                "updatedAtMs" to System.currentTimeMillis(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to pin announcement."))
    }

    suspend fun deleteLoungeAnnouncement(chatId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_ANNOUNCEMENTS).document(chatId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to remove announcement."))
    }

    fun observeBlockedUsers(userId: String): Flow<Result<Map<String, String>>> =
        db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(SUBCOLLECTION_BLOCKED)
            .snapshots()
            .map { snap ->
                val map = snap.documents.associate { doc ->
                    doc.id to (doc.getString("targetName")?.ifBlank { "Member" } ?: "Member")
                }
                Result.success(map)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to sync blocked users.")))
            }

    suspend fun blockUser(targetUid: String, targetName: String): Result<Unit> = try {
        val uid = requireUid()
        require(targetUid != uid) { "You cannot block yourself." }
        db.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_BLOCKED)
            .document(targetUid)
            .set(
                mapOf(
                    "blockedAt" to System.currentTimeMillis(),
                    "targetName" to targetName.trim().take(80).ifBlank { "Member" },
                ),
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not block member."))
    }

    suspend fun unblockUser(targetUid: String): Result<Unit> = try {
        val uid = requireUid()
        db.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_BLOCKED)
            .document(targetUid)
            .delete()
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not unblock member."))
    }

    suspend fun submitSafetyReport(
        reporterName: String,
        targetUid: String,
        targetName: String,
        chatId: String,
        messageId: String,
        messageExcerpt: String,
        reason: String,
        details: String,
    ): Result<Unit> = try {
        val uid = requireUid()
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val payload = mutableMapOf<String, Any>(
            "reporterUid" to uid,
            "reporterName" to reporterName.trim().take(80).ifBlank { "Member" },
            "targetUid" to targetUid.trim().take(128),
            "targetName" to targetName.trim().take(80).ifBlank { "Member" },
            "reason" to reason.trim().take(120).ifBlank { "Safety concern" },
            "createdAtMs" to System.currentTimeMillis(),
        )
        if (chatId.isNotBlank()) payload["chatId"] = chatId.take(128)
        if (messageId.isNotBlank()) payload["messageId"] = messageId.take(128)
        if (messageExcerpt.isNotBlank()) payload["messageExcerpt"] = messageExcerpt.trim().take(240)
        if (details.isNotBlank()) payload["details"] = details.trim().take(500)
        db.collection(COLLECTION_REPORTS).document(reportId).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not send report."))
    }

    fun observeSafetyReports(): Flow<Result<List<ArenaSafetyReport>>> =
        db.collection(COLLECTION_REPORTS)
            .orderBy("createdAtMs", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { doc ->
                    val reason = doc.getString("reason")?.trim().orEmpty()
                    if (reason.isEmpty()) return@mapNotNull null
                    ArenaSafetyReport(
                        id = doc.id,
                        reporterUid = doc.getString("reporterUid").orEmpty(),
                        reporterName = doc.getString("reporterName").orEmpty().ifBlank { "Member" },
                        targetUid = doc.getString("targetUid").orEmpty(),
                        targetName = doc.getString("targetName").orEmpty().ifBlank { "Member" },
                        chatId = doc.getString("chatId").orEmpty(),
                        messageId = doc.getString("messageId").orEmpty(),
                        messageExcerpt = doc.getString("messageExcerpt").orEmpty(),
                        reason = reason,
                        details = doc.getString("details").orEmpty(),
                        createdAtMs = doc.getLong("createdAtMs") ?: System.currentTimeMillis(),
                    )
                }
                Result.success(list)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load safety reports.")))
            }

    suspend fun deleteSafetyReport(reportId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_REPORTS).document(reportId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to dismiss report."))
    }

    suspend fun suspendArenaUser(targetUid: String, reason: String): Result<Unit> = try {
        requireUid()
        val cleanReason = reason.trim().take(280).ifBlank { "Community guideline violation." }
        db.collection(COLLECTION_PROFILES).document(targetUid).update(
            mapOf(
                "suspended" to true,
                "suspendReason" to cleanReason,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        runCatching { db.collection(COLLECTION_DIRECTORY).document(targetUid).delete().await() }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to suspend account."))
    }

    suspend fun unsuspendAndUnblockArenaUser(targetUid: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_PROFILES).document(targetUid).update(
            mapOf(
                "suspended" to false,
                "suspendReason" to "",
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        // Restore revived user back into the public Arena directory so they reappear immediately
        runCatching {
            val snap = db.collection(COLLECTION_PROFILES).document(targetUid).get().await()
            if (snap.exists()) {
                val handle = snap.getString("handle").orEmpty().ifBlank { "member" }
                val displayName = snap.getString("displayName").orEmpty().ifBlank { handle }
                val countryCode = snap.getString("countryCode").orEmpty()
                val homeServerCode = snap.getString("homeServerCode").orEmpty().ifBlank { countryCode }
                val dirMap = mutableMapOf<String, Any>(
                    "handle" to handle,
                    "displayName" to displayName,
                    "countryCode" to countryCode,
                    "homeServerCode" to homeServerCode,
                    "homeServerJoinedAtMs" to (snap.getLong("homeServerJoinedAtMs") ?: 0L),
                    "isPro" to (snap.getBoolean("isPro") == true),
                    "lastSeenMs" to (snap.getLong("lastSeenMs") ?: System.currentTimeMillis()),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                snap.getString("bio")?.let { dirMap["bio"] = it }
                snap.getString("avatarBase64")?.let { dirMap["avatarBase64"] = it }
                db.collection(COLLECTION_DIRECTORY).document(targetUid)
                    .set(dirMap, SetOptions.merge())
                    .await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to revive account."))
    }

    fun observeSuspendedProfiles(): Flow<Result<List<ArenaUserProfile>>> = callbackFlow {
        val reg = db.collection(COLLECTION_PROFILES)
            .whereEqualTo("suspended", true)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(Result.failure(mapError(err, "Could not load suspended accounts.")))
                    return@addSnapshotListener
                }
                val items = snap?.documents.orEmpty().mapNotNull { doc ->
                    doc.toArenaProfileOrNull()
                }
                trySend(Result.success(items))
            }
        awaitClose { reg.remove() }
    }

    // --- Event Group Chats ---

    suspend fun joinOrCreateEventChatRoom(event: ArenaEventBanner): Result<ArenaChatRoom> = try {
        val uid = requireUid()
        val chatId = eventChatIdFor(event.id)
        val roomRef = db.collection(COLLECTION_CHATS).document(chatId)
        val snap = roomRef.get().await()
        val nowMs = System.currentTimeMillis()
        val safeImageUrl = event.coverImageUrl.orEmpty().trim().takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }.orEmpty()
        val safeTitle = event.title.trim().take(100).ifBlank { "Event Room" }

        val updatedRoom = if (!snap.exists()) {
            val adminUid = event.createdBy.ifBlank { uid }
            val initialMembers = listOf(adminUid, uid).distinct()
            val payload = mutableMapOf<String, Any>(
                "isGlobal" to false,
                "isEvent" to true,
                "eventId" to event.id.take(100),
                "eventImageUrl" to safeImageUrl,
                "eventAdminUid" to adminUid,
                "eventEnded" to false,
                "title" to safeTitle,
                "memberUids" to initialMembers,
                "lastMessageText" to "Event room created — say hello and prepare together!",
                "lastMessageSenderUid" to adminUid,
                "lastMessageSenderName" to "Event Host",
                "lastMessageId" to "init_${event.id.take(12)}",
                "lastMessageAtMs" to nowMs,
                "typingByUid" to emptyMap<String, Long>(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            roomRef.set(payload).await()
            ArenaChatRoom(
                id = chatId,
                isGlobal = false,
                isEvent = true,
                eventId = event.id,
                eventImageUrl = safeImageUrl,
                eventAdminUid = adminUid,
                eventEnded = false,
                title = safeTitle,
                memberUids = initialMembers,
                lastMessageText = "Event room created — say hello and prepare together!",
                lastMessageSenderUid = adminUid,
                lastMessageSenderName = "Event Host",
                lastMessageAtMs = nowMs,
                updatedAt = nowMs,
            )
        } else {
            val existing = snap.toArenaChatRoomOrNull() ?: ArenaChatRoom(id = chatId, isEvent = true, title = safeTitle)
            val updates = mutableMapOf<String, Any>(
                "memberUids" to FieldValue.arrayUnion(uid),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (safeImageUrl.isNotBlank() && existing.eventImageUrl.orEmpty().isBlank()) {
                updates["eventImageUrl"] = safeImageUrl
            }
            if (existing.eventAdminUid.isBlank()) {
                updates["eventAdminUid"] = event.createdBy.ifBlank { uid }
            }
            roomRef.update(updates).await()
            existing.copy(
                isEvent = true,
                eventId = existing.eventId.ifBlank { event.id },
                eventImageUrl = existing.eventImageUrl.orEmpty().ifBlank { safeImageUrl },
                memberUids = (existing.memberUids + uid).distinct(),
            )
        }
        Result.success(updatedRoom)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Unable to join event room."))
    }

    suspend fun endEventChatRoom(chatId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_CHATS).document(chatId).update(
            mapOf(
                "eventEnded" to true,
                "lastMessageText" to "This event has ended.",
                "lastMessageAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Unable to end event."))
    }

    fun observeEventChatRoom(chatId: String): Flow<Result<ArenaChatRoom?>> =
        db.collection(COLLECTION_CHATS)
            .document(chatId)
            .snapshots()
            .map { snap -> Result.success(snap.toArenaChatRoomOrNull()) }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to sync event room.")))
            }

    // --- Shared AI-Generated Dream Quiz Sets (20 unique questions per batch) ---

    suspend fun fetchLatestUnplayedQuizSet(uid: String): Result<DreamQuizSet?> = try {
        val snap = db.collection(COLLECTION_DREAM_QUIZ_SETS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(10)
            .get()
            .await()
        val candidate = snap.documents.firstNotNullOfOrNull { doc ->
            val played = (doc.get("playedByUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            if (uid in played) return@firstNotNullOfOrNull null
            val rawJson = doc.getString("questionsJson").orEmpty()
            val questions = parseQuizQuestionsJson(rawJson)
            if (questions.size < 5) return@firstNotNullOfOrNull null
            DreamQuizSet(
                id = doc.id,
                title = doc.getString("title").orEmpty().ifBlank { "Calm Mind Quiz" },
                questions = questions,
                playedByUids = played,
                createdAt = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
            )
        }
        Result.success(candidate)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not load quiz questions."))
    }

    suspend fun saveDreamQuizSet(
        title: String,
        questions: List<DreamQuizQuestion>,
    ): Result<DreamQuizSet> = try {
        val uid = requireUid()
        val setId = "quiz_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
        val arr = org.json.JSONArray()
        questions.take(20).forEach { q ->
            arr.put(
                org.json.JSONObject().apply {
                    put("q", q.question)
                    put("o", org.json.JSONArray(q.options))
                    put("a", q.correctIndex)
                    put("e", q.explanation)
                },
            )
        }
        val payload = mapOf(
            "title" to title.trim().take(80).ifBlank { "Calm Mind Quiz" },
            "questionsJson" to arr.toString(),
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "playedByUids" to emptyList<String>(),
        )
        db.collection(COLLECTION_DREAM_QUIZ_SETS).document(setId).set(payload).await()
        Result.success(
            DreamQuizSet(
                id = setId,
                title = title.ifBlank { "Calm Mind Quiz" },
                questions = questions.take(20),
                playedByUids = emptyList(),
                createdAt = System.currentTimeMillis(),
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not save quiz batch."))
    }

    suspend fun markQuizSetPlayed(setId: String, uid: String): Result<Unit> = try {
        db.collection(COLLECTION_DREAM_QUIZ_SETS).document(setId).update(
            mapOf("playedByUids" to FieldValue.arrayUnion(uid)),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not mark quiz completed."))
    }

    private fun parseQuizQuestionsJson(raw: String): List<DreamQuizQuestion> = runCatching {
        val arr = org.json.JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val q = obj.optString("q").trim()
                val optsArr = obj.optJSONArray("o") ?: continue
                val opts = buildList {
                    for (j in 0 until optsArr.length()) {
                        val s = optsArr.optString(j).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
                val ans = obj.optInt("a", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0))
                val exp = obj.optString("e").trim()
                if (q.isNotEmpty() && opts.size >= 4) {
                    add(DreamQuizQuestion(question = q, options = opts.take(4), correctIndex = ans, explanation = exp))
                }
            }
        }
    }.getOrDefault(emptyList())

    // --- Live Multiplayer Friend Memory Duels ---

    suspend fun createFriendMemoryDuel(
        chatId: String,
        hostName: String,
        guestUid: String,
        guestName: String,
    ): Result<FriendMemoryDuel> = try {
        val uid = requireUid()
        val duelId = "duel_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
        val shuffledShapes = (0 until 8).flatMap { listOf(it, it) }.shuffled()
        val emptyMatched = List(16) { "" }
        val nowMs = System.currentTimeMillis()
        val payload = mapOf(
            "id" to duelId,
            "chatId" to chatId.take(128),
            "hostUid" to uid,
            "hostName" to hostName.trim().take(60).ifBlank { "Player" },
            "guestUid" to guestUid.take(128),
            "guestName" to guestName.trim().take(60).ifBlank { "Friend" },
            "memberUids" to listOf(uid, guestUid),
            "status" to "invited",
            "turnUid" to uid,
            "shapes" to shuffledShapes,
            "matchedByUid" to emptyMatched,
            "flippedIndices" to emptyList<Int>(),
            "hostScore" to 0,
            "guestScore" to 0,
            "winnerUid" to "",
            "hostActiveAtMs" to nowMs,
            "guestActiveAtMs" to 0L,
            "remindedUid" to "",
            "remindedAtMs" to 0L,
            "updatedAtMs" to nowMs,
            "createdAtMs" to nowMs,
        )
        db.collection(COLLECTION_FRIEND_DUELS).document(duelId).set(payload).await()
        Result.success(
            FriendMemoryDuel(
                id = duelId,
                chatId = chatId,
                hostUid = uid,
                hostName = hostName.trim().take(60).ifBlank { "Player" },
                guestUid = guestUid,
                guestName = guestName.trim().take(60).ifBlank { "Friend" },
                memberUids = listOf(uid, guestUid),
                status = "invited",
                turnUid = uid,
                shapes = shuffledShapes,
                matchedByUid = emptyMatched,
                flippedIndices = emptyList(),
                hostScore = 0,
                guestScore = 0,
                winnerUid = "",
                hostActiveAtMs = nowMs,
                guestActiveAtMs = 0L,
                remindedUid = "",
                remindedAtMs = 0L,
                updatedAtMs = nowMs,
                createdAtMs = nowMs,
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Unable to create duel invite."))
    }

    fun observeMyFriendDuels(uid: String): Flow<Result<List<FriendMemoryDuel>>> =
        db.collection(COLLECTION_FRIEND_DUELS)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { doc -> doc.toFriendMemoryDuelOrNull() }
                    .sortedByDescending { it.updatedAtMs }
                Result.success(list)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to sync friend duels.")))
            }

    suspend fun acceptFriendMemoryDuel(duelId: String, startingUid: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_FRIEND_DUELS).document(duelId).update(
            mapOf(
                "status" to "playing",
                "turnUid" to startingUid,
                "updatedAtMs" to System.currentTimeMillis(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Unable to start duel."))
    }

    suspend fun declineFriendMemoryDuel(duelId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_FRIEND_DUELS).document(duelId).update(
            mapOf(
                "status" to "declined",
                "updatedAtMs" to System.currentTimeMillis(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Unable to decline duel."))
    }

    suspend fun cancelFriendMemoryDuel(duelId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_FRIEND_DUELS).document(duelId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Unable to cancel duel."))
    }

    suspend fun setFriendDuelPresence(duel: FriendMemoryDuel, active: Boolean): Result<Unit> = try {
        val uid = requireUid()
        val field = when (uid) {
            duel.hostUid -> "hostActiveAtMs"
            duel.guestUid -> "guestActiveAtMs"
            else -> return Result.success(Unit)
        }
        val value = if (active) System.currentTimeMillis() else 0L
        db.collection(COLLECTION_FRIEND_DUELS).document(duel.id).update(field, value).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Unable to update duel status."))
    }

    suspend fun remindFriendDuelOpponent(duel: FriendMemoryDuel): Result<Unit> = try {
        val uid = requireUid()
        val targetUid = if (uid == duel.hostUid) duel.guestUid else duel.hostUid
        if (targetUid.isBlank()) return Result.success(Unit)
        val nowMs = System.currentTimeMillis()
        db.collection(COLLECTION_FRIEND_DUELS).document(duel.id).update(
            mapOf(
                "remindedUid" to targetUid,
                "remindedAtMs" to nowMs,
                "updatedAtMs" to nowMs,
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Unable to remind opponent."))
    }

    suspend fun endFriendDuelAsDraw(duel: FriendMemoryDuel): Result<Unit> = try {
        requireUid()
        val nowMs = System.currentTimeMillis()
        db.collection(COLLECTION_FRIEND_DUELS).document(duel.id).update(
            mapOf(
                "status" to "finished",
                "winnerUid" to "draw",
                "flippedIndices" to emptyList<Int>(),
                "updatedAtMs" to nowMs,
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Unable to end duel."))
    }

    suspend fun flipFriendDuelCard(duel: FriendMemoryDuel, index: Int): Result<Unit> = try {
        val uid = requireUid()
        if (duel.status != "playing" || duel.turnUid != uid) return Result.success(Unit)
        if (index !in 0..15) return Result.success(Unit)
        if (duel.matchedByUid.getOrElse(index) { "" }.isNotBlank()) return Result.success(Unit)
        if (index in duel.flippedIndices || duel.flippedIndices.size >= 2) return Result.success(Unit)
        val nextFlipped = duel.flippedIndices + index
        db.collection(COLLECTION_FRIEND_DUELS).document(duel.id).update(
            mapOf(
                "flippedIndices" to nextFlipped,
                "updatedAtMs" to System.currentTimeMillis(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not flip card."))
    }

    suspend fun resolveFriendDuelPair(duel: FriendMemoryDuel): Result<String?> = try {
        val uid = requireUid()
        if (duel.status != "playing" || duel.turnUid != uid || duel.flippedIndices.size != 2) {
            return Result.success(null)
        }
        val i1 = duel.flippedIndices[0]
        val i2 = duel.flippedIndices[1]
        val isMatch = duel.shapes.getOrNull(i1) == duel.shapes.getOrNull(i2)
        val otherUid = duel.memberUids.firstOrNull { it != uid } ?: uid
        val nextMatched = duel.matchedByUid.toMutableList().apply {
            while (size < 16) add("")
        }
        var hostScore = duel.hostScore
        var guestScore = duel.guestScore
        val nextTurnUid: String
        if (isMatch) {
            nextMatched[i1] = uid
            nextMatched[i2] = uid
            if (uid == duel.hostUid) hostScore += 1 else guestScore += 1
            nextTurnUid = uid // Keep turn on match!
        } else {
            nextTurnUid = otherUid
        }
        val allMatched = nextMatched.all { it.isNotBlank() }
        val nextStatus = if (allMatched) "finished" else "playing"
        val winnerUid = if (!allMatched) "" else when {
            hostScore > guestScore -> duel.hostUid
            guestScore > hostScore -> duel.guestUid
            else -> "draw"
        }
        db.collection(COLLECTION_FRIEND_DUELS).document(duel.id).update(
            mapOf(
                "matchedByUid" to nextMatched,
                "flippedIndices" to emptyList<Int>(),
                "hostScore" to hostScore,
                "guestScore" to guestScore,
                "turnUid" to nextTurnUid,
                "status" to nextStatus,
                "winnerUid" to winnerUid,
                "updatedAtMs" to System.currentTimeMillis(),
            ),
        ).await()
        Result.success(if (allMatched) winnerUid else null)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not sync duel turn."))
    }

    private fun DocumentSnapshot.toFriendMemoryDuelOrNull(): FriendMemoryDuel? {
        if (!exists()) return null
        val hostUid = getString("hostUid").orEmpty()
        val guestUid = getString("guestUid").orEmpty()
        if (hostUid.isBlank() || guestUid.isBlank()) return null
        val shapes = (get("shapes") as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }.orEmpty()
        if (shapes.size != 16) return null
        val matched = (get("matchedByUid") as? List<*>)?.map { it?.toString().orEmpty() }.orEmpty()
            .let { if (it.size == 16) it else List(16) { "" } }
        val flipped = (get("flippedIndices") as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }.orEmpty()
        val members = (get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        return FriendMemoryDuel(
            id = id,
            chatId = getString("chatId").orEmpty(),
            hostUid = hostUid,
            hostName = getString("hostName").orEmpty().ifBlank { "Player" },
            guestUid = guestUid,
            guestName = getString("guestName").orEmpty().ifBlank { "Friend" },
            memberUids = members,
            status = getString("status").orEmpty().ifBlank { "invited" },
            turnUid = getString("turnUid").orEmpty().ifBlank { hostUid },
            shapes = shapes,
            matchedByUid = matched,
            flippedIndices = flipped,
            hostScore = (getLong("hostScore") ?: 0L).toInt(),
            guestScore = (getLong("guestScore") ?: 0L).toInt(),
            winnerUid = getString("winnerUid").orEmpty(),
            hostActiveAtMs = getLong("hostActiveAtMs") ?: 0L,
            guestActiveAtMs = getLong("guestActiveAtMs") ?: 0L,
            remindedUid = getString("remindedUid").orEmpty(),
            remindedAtMs = getLong("remindedAtMs") ?: 0L,
            updatedAtMs = getLong("updatedAtMs") ?: 0L,
            createdAtMs = getLong("createdAtMs") ?: 0L,
        )
    }

    // --- Cloud Arena Wallpapers (Admin Studio + Wallpaper Store) ---

    private fun DocumentSnapshot.toArenaWallpaperOrNull(): ArenaCloudWallpaper? {
        if (!exists()) return null
        val url = getString("imageUrl")?.trim().orEmpty()
        if (url.isEmpty()) return null
        return ArenaCloudWallpaper(
            id = id,
            title = getString("title").orEmpty().trim(),
            imageUrl = url,
            isProOnly = getBoolean("isProOnly") ?: false,
            createdBy = getString("createdBy").orEmpty(),
            createdAt = tsMillis("createdAt"),
        )
    }

    fun observeArenaWallpapers(): Flow<Result<List<ArenaCloudWallpaper>>> =
        db.collection(COLLECTION_WALLPAPERS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                Result.success(snap.documents.mapNotNull { it.toArenaWallpaperOrNull() })
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load cloud wallpapers.")))
            }

    suspend fun publishArenaWallpaper(
        title: String,
        imageUrl: String,
        isProOnly: Boolean,
    ): Result<ArenaCloudWallpaper> = try {
        val uid = requireUid()
        val cleanTitle = title.trim().take(80)
        val cleanUrl = imageUrl.trim()
        require(com.example.ui.components.CosmeticMediaSupport.isValidCosmeticSource(cleanUrl)) {
            "Enter a valid https:// portrait image URL."
        }
        val docId = "wp_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val payload = mapOf(
            "title" to cleanTitle,
            "imageUrl" to cleanUrl,
            "isProOnly" to isProOnly,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_WALLPAPERS).document(docId).set(payload).await()
        Result.success(
            ArenaCloudWallpaper(
                id = docId,
                title = cleanTitle,
                imageUrl = cleanUrl,
                isProOnly = isProOnly,
                createdBy = uid,
                createdAt = System.currentTimeMillis(),
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to publish wallpaper."))
    }

    suspend fun updateArenaWallpaper(
        wallpaperId: String,
        title: String,
        imageUrl: String,
        isProOnly: Boolean,
    ): Result<Unit> = try {
        requireUid()
        val cleanTitle = title.trim().take(80)
        val cleanUrl = imageUrl.trim()
        require(com.example.ui.components.CosmeticMediaSupport.isValidCosmeticSource(cleanUrl)) {
            "Enter a valid https:// portrait image URL."
        }
        db.collection(COLLECTION_WALLPAPERS).document(wallpaperId).update(
            mapOf(
                "title" to cleanTitle,
                "imageUrl" to cleanUrl,
                "isProOnly" to isProOnly,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to update wallpaper."))
    }

    suspend fun deleteArenaWallpaper(wallpaperId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_WALLPAPERS).document(wallpaperId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to delete wallpaper."))
    }

    // --- Salted Cross-Account Admin Access Password ---

    private fun generateHexSalt(byteLen: Int = 16): String {
        val bytes = ByteArray(byteLen)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sha256Salted(salt: String, rawPassword: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$rawPassword".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun observeAdminSecurityConfig(): Flow<Result<AdminSecurityConfig>> =
        db.collection(COLLECTION_ADMIN_CONFIG)
            .document(DOC_SECURITY)
            .snapshots()
            .map { snap ->
                val hasHash = snap.exists() &&
                    !snap.getString("passwordSalt").isNullOrBlank() &&
                    (snap.getString("passwordHash")?.length == 64)
                Result.success(
                    AdminSecurityConfig(
                        hasPassword = hasHash,
                        updatedBy = snap.getString("updatedBy").orEmpty(),
                        updatedAt = snap.tsMillis("updatedAt", 0L),
                    ),
                )
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to read Admin security status.")))
            }

    suspend fun saveAdminAccessPassword(rawPassword: String): Result<Unit> = try {
        val uid = requireUid()
        val clean = rawPassword.trim()
        require(clean.length >= 6) { "Admin password must be at least 6 characters." }
        require(clean.length <= 128) { "Admin password is too long." }
        val salt = generateHexSalt(16)
        val hash = sha256Salted(salt, clean)
        db.collection(COLLECTION_ADMIN_CONFIG).document(DOC_SECURITY).set(
            mapOf(
                "passwordSalt" to salt,
                "passwordHash" to hash,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to save Admin access password."))
    }

    suspend fun clearAdminAccessPassword(): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_ADMIN_CONFIG).document(DOC_SECURITY).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Failed to clear Admin access password."))
    }

    suspend fun unlockAdminWithPassword(rawPassword: String): Result<Unit> = try {
        val uid = requireUid()
        val clean = rawPassword.trim()
        require(clean.isNotEmpty()) { "Enter the Admin access password." }
        val secSnap = db.collection(COLLECTION_ADMIN_CONFIG).document(DOC_SECURITY).get().await()
        if (!secSnap.exists()) {
            return Result.failure(
                IllegalStateException("No Admin access password has been configured by the primary admin yet."),
            )
        }
        val salt = secSnap.getString("passwordSalt").orEmpty()
        val storedHash = secSnap.getString("passwordHash").orEmpty()
        if (salt.length < 8 || storedHash.length != 64) {
            return Result.failure(IllegalStateException("Admin password configuration is invalid."))
        }
        val computedHash = sha256Salted(salt, clean)
        if (!MessageDigest.isEqual(computedHash.toByteArray(Charsets.UTF_8), storedHash.toByteArray(Charsets.UTF_8))) {
            return Result.failure(IllegalStateException("Incorrect Admin password."))
        }
        db.collection(COLLECTION_ADMINS).document(uid).set(
            mapOf(
                "passwordHash" to computedHash,
                "unlockedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not unlock Admin Studio."))
    }

    // --- Admin Global Message Search & Hard Delete ---

    suspend fun adminSearchAllMessages(query: String): Result<List<AdminMessageSearchHit>> = try {
        requireUid()
        val cleanQuery = query.trim().lowercase()
        val roomsSnap = db.collection(COLLECTION_CHATS)
            .orderBy("lastMessageAtMs", Query.Direction.DESCENDING)
            .limit(40)
            .get()
            .await()
        val hits = mutableListOf<AdminMessageSearchHit>()
        for (roomDoc in roomsSnap.documents) {
            val room = roomDoc.toArenaChatRoomOrNull() ?: continue
            val msgsSnap = runCatching {
                roomDoc.reference.collection(SUBCOLLECTION_MESSAGES)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(50)
                    .get()
                    .await()
            }.getOrNull() ?: continue
            for (msgDoc in msgsSnap.documents) {
                val msg = msgDoc.toArenaMessageOrNull() ?: continue
                if (msg.deletedForEveryone) continue
                val matches = if (cleanQuery.isEmpty()) {
                    true
                } else {
                    msg.text.lowercase().contains(cleanQuery) ||
                        msg.senderName.lowercase().contains(cleanQuery) ||
                        msg.senderHandle.lowercase().contains(cleanQuery) ||
                        room.title.lowercase().contains(cleanQuery) ||
                        room.id.lowercase().contains(cleanQuery)
                }
                if (matches) {
                    hits += AdminMessageSearchHit(
                        chatId = room.id,
                        roomTitle = room.title.ifBlank { room.id },
                        isGlobal = room.isGlobal,
                        isEvent = room.isEvent,
                        message = msg,
                    )
                }
            }
        }
        Result.success(hits.sortedByDescending { it.message.createdAt }.take(120))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not search messages."))
    }

    suspend fun adminDeleteAnyMessage(chatId: String, messageId: String): Result<Unit> = try {
        requireUid()
        val roomRef = db.collection(COLLECTION_CHATS).document(chatId)
        val msgRef = roomRef.collection(SUBCOLLECTION_MESSAGES).document(messageId)
        msgRef.delete().await()
        // Clear stale preview if the deleted message was the room's lastMessageId
        runCatching {
            val roomSnap = roomRef.get().await()
            if (roomSnap.exists() && roomSnap.getString("lastMessageId") == messageId) {
                roomRef.update(
                    mapOf(
                        "lastMessageText" to "Message removed by Admin",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not delete message."))
    }

    suspend fun updateMyAutoResponder(
        enabled: Boolean,
        message: String,
        imageUrl: String,
    ): Result<Unit> = try {
        val uid = requireUid()
        val cleanImg = imageUrl.trim().let {
            if (it.isBlank()) "" else if (FirestoreExploreRepository.isValidHttpsUrl(it)) it else throw IllegalArgumentException("Auto-reply image URL must start with https://")
        }
        db.collection(COLLECTION_PROFILES).document(uid).update(
            mapOf(
                "autoReplyEnabled" to enabled,
                "autoReplyText" to message.trim().take(500),
                "autoReplyImageUrl" to cleanImg,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not save auto-responder settings."))
    }

    suspend fun sendPeerAutoReply(
        chatId: String,
        memberUids: List<String>,
        roomTitle: String,
        peerProfile: ArenaUserProfile,
    ): Result<Unit> = try {
        val myUid = requireUid()
        val peerUid = peerProfile.userId
        val finalMembers = memberUids.distinct().take(2)
        require(myUid in finalMembers && peerUid in finalMembers && myUid != peerUid && finalMembers.size == 2) {
            "Auto-reply requires a 2-member direct chat."
        }
        val cleanImg = peerProfile.autoReplyImageUrl.trim().takeIf { FirestoreExploreRepository.isValidHttpsUrl(it) }.orEmpty()
        val hasImg = cleanImg.isNotEmpty()
        val cleanText = peerProfile.autoReplyText.trim().take(500).let {
            if (hasImg && it.isEmpty()) "Auto-reply" else it
        }
        require(cleanText.isNotEmpty() || hasImg) { "Auto-reply has no content." }

        val safeHandle = peerProfile.handle.lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .trim('_')
            .take(24)
            .let { if (it.length < 3) (it + "___").take(3) else it }
        val nowMs = System.currentTimeMillis()
        val msgId = "auto_${nowMs}_${UUID.randomUUID().toString().take(6)}"

        val msgPayload = mutableMapOf<String, Any>(
            "chatId" to chatId,
            "memberUids" to finalMembers,
            "senderUid" to peerUid,
            "senderName" to peerProfile.displayName.take(80).ifBlank { "@$safeHandle" },
            "senderHandle" to safeHandle,
            "senderIsPro" to peerProfile.isPro,
            "senderProRingStyle" to ArenaProRingStyle.byId(peerProfile.proRingStyle).id,
            "senderProAnimStyle" to (if (peerProfile.isPro) ArenaProAnimStyle.byId(peerProfile.proAnimStyle).id else ArenaProAnimStyle.NONE.id),
            "text" to cleanText,
            "messageType" to if (hasImg) "IMAGE" else "TEXT",
            "isAutoReply" to true,
            "isEdited" to false,
            "deletedForEveryone" to false,
            "deletedForUids" to emptyList<String>(),
            "reactions" to emptyMap<String, String>(),
            "deliveredToUids" to listOf(peerUid, myUid),
            "readByUids" to listOf(peerUid, myUid),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (hasImg) {
            msgPayload["mediaUrl"] = cleanImg
            msgPayload["mediaName"] = "auto_reply.jpg"
        }
        val roomPreview = if (hasImg) "📷 $cleanText".take(400) else cleanText.take(400)
        val roomRef = db.collection(COLLECTION_CHATS).document(chatId)
        val msgRef = roomRef.collection(SUBCOLLECTION_MESSAGES).document(msgId)
        val batch = db.batch()
        batch.set(msgRef, msgPayload)
        batch.set(
            roomRef,
            mapOf(
                "isGlobal" to false,
                "title" to roomTitle.trim().take(100).ifBlank { "Sleep Arena" },
                "memberUids" to finalMembers,
                "lastMessageText" to roomPreview,
                "lastMessageSenderUid" to peerUid,
                "lastMessageSenderName" to peerProfile.displayName.take(80).ifBlank { "@$safeHandle" },
                "lastMessageId" to msgId,
                "lastMessageAtMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not send offline auto-reply."))
    }

    suspend fun updateMyHomeServer(
        countryCode: String,
        joinedAtMs: Long,
        switchTimestamps: List<Long>? = null,
        adsWatched: Int? = null,
    ): Result<Unit> = try {
        val uid = requireUid()
        val code = normalizeLoungeCountryCode(countryCode).uppercase().take(8)
        val batch = db.batch()
        val profileRef = db.collection(COLLECTION_PROFILES).document(uid)
        val profileSnap = profileRef.get().await()
        if (profileSnap.exists()) {
            val updates = mutableMapOf<String, Any>(
                "homeServerCode" to code,
                "countryCode" to code,
                "homeServerJoinedAtMs" to joinedAtMs,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (switchTimestamps != null) {
                updates["homeServerSwitchTimestamps"] = switchTimestamps.takeLast(20)
            }
            if (adsWatched != null) {
                updates["homeServerSwitchAdsWatched"] = adsWatched.coerceIn(0, 10)
            }
            batch.update(profileRef, updates)
        }
        val dirRef = db.collection(COLLECTION_DIRECTORY).document(uid)
        val dirSnap = dirRef.get().await()
        if (dirSnap.exists()) {
            batch.update(
                dirRef,
                mapOf(
                    "homeServerCode" to code,
                    "countryCode" to code,
                    "homeServerJoinedAtMs" to joinedAtMs,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not update home server."))
    }

    suspend fun updateMyServerSwitchAdsWatched(adsWatched: Int): Result<Unit> = try {
        val uid = requireUid()
        val ref = db.collection(COLLECTION_PROFILES).document(uid)
        if (ref.get().await().exists()) {
            ref.update(
                mapOf(
                    "homeServerSwitchAdsWatched" to adsWatched.coerceIn(0, 10),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not save ad progress."))
    }

    suspend fun hasUserSubmittedSurvey(uid: String): Boolean = try {
        if (uid.isBlank()) false
        else {
            db.collection(COLLECTION_SURVEYS)
                .whereEqualTo("userId", uid)
                .limit(1)
                .get()
                .await()
                .isEmpty
                .not()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    suspend fun submitUserSurvey(
        userName: String,
        userEmail: String,
        countryCode: String,
        rating: String,
        note: String,
        triggerContext: String,
    ): Result<Unit> = try {
        val uid = requireUid()
        val id = "srv_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "userName" to userName.trim().take(80).ifBlank { "Sleeper" },
            "userEmail" to userEmail.trim().take(160),
            "countryCode" to countryCode.trim().uppercase().take(8),
            "rating" to rating.trim(),
            "note" to note.trim().take(600),
            "triggerContext" to triggerContext.trim().take(120),
            "reviewed" to false,
            "createdAtMs" to System.currentTimeMillis(),
            "createdAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_SURVEYS).document(id).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not submit feedback."))
    }

    fun observeUserSurveys(): Flow<Result<List<UserSurveySubmission>>> =
        db.collection(COLLECTION_SURVEYS)
            .orderBy("createdAtMs", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { doc ->
                    val rating = doc.getString("rating").orEmpty()
                    if (rating.isBlank()) return@mapNotNull null
                    UserSurveySubmission(
                        id = doc.id,
                        userId = doc.getString("userId").orEmpty(),
                        userName = doc.getString("userName").orEmpty().ifBlank { "Sleeper" },
                        userEmail = doc.getString("userEmail").orEmpty(),
                        countryCode = doc.getString("countryCode").orEmpty(),
                        rating = rating,
                        note = doc.getString("note").orEmpty(),
                        triggerContext = doc.getString("triggerContext").orEmpty(),
                        reviewed = doc.getBoolean("reviewed") == true,
                        createdAtMs = doc.getLong("createdAtMs") ?: 0L,
                    )
                }
                Result.success(list)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(Result.failure(mapError(err, "Unable to load surveys.")))
            }

    suspend fun markSurveyReviewed(surveyId: String, reviewed: Boolean): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_SURVEYS).document(surveyId)
            .update("reviewed", reviewed)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not update survey status."))
    }

    suspend fun deleteUserSurvey(surveyId: String): Result<Unit> = try {
        requireUid()
        db.collection(COLLECTION_SURVEYS).document(surveyId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapError(e, "Could not delete survey."))
    }
}
