package com.example.smartcontrols

import android.app.NotificationManager
import android.content.Context
import com.example.data.UserPreferences
import com.example.util.AsrSchool
import com.example.util.PrayerCalcMethod
import com.example.util.PrayerEntry
import com.example.util.DailyPrayerSchedule
import com.example.util.PrayerTimeCalculator
import com.example.widget.WidgetSyncHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Calendar

data class PhoneRestrictionConfig(
    val scheduleEnabled: Boolean = false,
    val scheduleStartMinutes: Int = 22 * 60, // 10:00 PM
    val scheduleEndMinutes: Int = 6 * 60, // 6:00 AM
    val prayerAutoLockEnabled: Boolean = false,
    val manualActiveUntilMs: Long = 0L,
    val emergencySalt: String = "",
    val emergencyHash: String = "",
    val snoozedUntilMs: Long = 0L, // brief grace period after emergency exit
) {
    val hasCustomCode: Boolean get() = emergencyHash.isNotBlank() && emergencySalt.isNotBlank()

    fun isManualActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        manualActiveUntilMs > nowMs && nowMs >= snoozedUntilMs
}

object PhoneRestrictionPrefs {
    private const val PREFS_NAME = "smilesleep_phone_restriction"
    private const val KEY_SCHED_ENABLED = "sched_enabled"
    private const val KEY_SCHED_START = "sched_start"
    private const val KEY_SCHED_END = "sched_end"
    private const val KEY_PRAYER_ENABLED = "prayer_enabled"
    private const val KEY_MANUAL_UNTIL = "manual_until"
    private const val KEY_CODE_SALT = "code_salt"
    private const val KEY_CODE_HASH = "code_hash"
    private const val KEY_SNOOZED_UNTIL = "snoozed_until"

    private const val DEFAULT_EMERGENCY_CODE = "7645"
    const val PRAYER_LOCK_DURATION_MS = 15L * 60_000L

    private val _config = MutableStateFlow(PhoneRestrictionConfig())
    val config: StateFlow<PhoneRestrictionConfig> = _config.asStateFlow()

    @Volatile
    private var loaded = false

    fun load(context: Context): PhoneRestrictionConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cfg = PhoneRestrictionConfig(
            scheduleEnabled = prefs.getBoolean(KEY_SCHED_ENABLED, false),
            scheduleStartMinutes = prefs.getInt(KEY_SCHED_START, 22 * 60).coerceIn(0, 1439),
            scheduleEndMinutes = prefs.getInt(KEY_SCHED_END, 6 * 60).coerceIn(0, 1439),
            prayerAutoLockEnabled = prefs.getBoolean(KEY_PRAYER_ENABLED, false),
            manualActiveUntilMs = prefs.getLong(KEY_MANUAL_UNTIL, 0L),
            emergencySalt = prefs.getString(KEY_CODE_SALT, "").orEmpty(),
            emergencyHash = prefs.getString(KEY_CODE_HASH, "").orEmpty(),
            snoozedUntilMs = prefs.getLong(KEY_SNOOZED_UNTIL, 0L),
        )
        _config.value = cfg
        loaded = true
        return cfg
    }

    fun get(context: Context): PhoneRestrictionConfig {
        if (!loaded) return load(context)
        return _config.value
    }

    fun update(context: Context, transform: (PhoneRestrictionConfig) -> PhoneRestrictionConfig): PhoneRestrictionConfig {
        val next = transform(get(context))
        persist(context, next)
        return next
    }

    fun startManualRestriction(context: Context, endMs: Long) {
        update(context) { it.copy(manualActiveUntilMs = endMs, snoozedUntilMs = 0L) }
    }

    fun stopManualRestriction(context: Context) {
        update(context) { it.copy(manualActiveUntilMs = 0L) }
    }

    fun setEmergencyCode(context: Context, rawCode: String) {
        val clean = rawCode.filter { it.isDigit() }
        if (clean.length !in 4..6) return
        val salt = generateSalt()
        val hash = hashCode(salt, clean)
        update(context) { it.copy(emergencySalt = salt, emergencyHash = hash) }
    }

    fun verifyEmergencyCode(context: Context, rawCode: String): Boolean {
        val clean = rawCode.filter { it.isDigit() }
        if (clean.isEmpty()) return false
        val cfg = get(context)
        return if (cfg.hasCustomCode) {
            hashCode(cfg.emergencySalt, clean) == cfg.emergencyHash
        } else {
            clean == DEFAULT_EMERGENCY_CODE
        }
    }

    /** Called when user enters the secret emergency exit code inside PhoneRestrictionActivity. */
    fun emergencyExitNow(context: Context) {
        val now = System.currentTimeMillis()
        update(context) {
            it.copy(
                manualActiveUntilMs = 0L,
                // Allow a 20-minute grace window so prayer/schedule guards don't immediately re-lock
                snoozedUntilMs = now + 20L * 60_000L,
            )
        }
    }

    /**
     * Returns pair(isActive, activeEndTimestampMs) + short label describing why restriction is active.
     */
    fun activeWindow(context: Context, nowMs: Long = System.currentTimeMillis()): Triple<Boolean, Long, String> {
        val cfg = get(context)
        if (nowMs < cfg.snoozedUntilMs) return Triple(false, 0L, "")

        // 1) Manual session
        if (cfg.manualActiveUntilMs > nowMs) {
            return Triple(true, cfg.manualActiveUntilMs, "Restriction Session")
        }

        // 2) Prayer Auto-Restriction (15 min from arrival of any fard prayer)
        if (cfg.prayerAutoLockEnabled) {
            val schedule = computeLocalPrayerSchedule(context, nowMs)
            val hit = schedule?.entries?.firstOrNull { entry ->
                entry.prayer.isFard &&
                    nowMs >= entry.triggerMillis &&
                    nowMs < (entry.triggerMillis + PRAYER_LOCK_DURATION_MS)
            }
            if (hit != null) {
                return Triple(true, hit.triggerMillis + PRAYER_LOCK_DURATION_MS, "${hit.prayer.englishName} Prayer Time")
            }
        }

        // 3) Daily Schedule (supports overnight wrap e.g. 22:00 -> 06:00)
        if (cfg.scheduleEnabled) {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
            val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val start = cfg.scheduleStartMinutes
            val end = cfg.scheduleEndMinutes
            val inWindow = if (start == end) {
                false
            } else if (start < end) {
                nowMins in start until end
            } else {
                nowMins >= start || nowMins < end
            }
            if (inWindow) {
                val endCal = (cal.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, end / 60)
                    set(Calendar.MINUTE, end % 60)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= nowMs) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                return Triple(true, endCal.timeInMillis, "Scheduled Restriction")
            }
        }

        return Triple(false, 0L, "")
    }

    fun isRestrictionActiveNow(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean =
        activeWindow(context, nowMs).first

    fun hasAnyTriggerConfigured(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        val cfg = get(context)
        return cfg.scheduleEnabled || cfg.prayerAutoLockEnabled || cfg.isManualActive(nowMs)
    }

    fun computeLocalPrayerSchedule(
        context: Context,
        nowMs: Long = System.currentTimeMillis(),
        livePrefs: UserPreferences? = null,
    ): DailyPrayerSchedule? {
        val snap = runCatching { WidgetSyncHelper.readSnapshot(context) }.getOrNull()
        val lat = livePrefs?.prayerLatitude ?: snap?.latitude
        val lon = livePrefs?.prayerLongitude ?: snap?.longitude
        val city = livePrefs?.prayerCityName?.takeIf { it.isNotBlank() } ?: snap?.cityName
        val methodId = livePrefs?.prayerCalcMethodId ?: snap?.calcMethodId
        val asrId = livePrefs?.prayerAsrSchoolId ?: snap?.asrSchoolId
        return runCatching {
            PrayerTimeCalculator.computeSchedule(
                nowMs = nowMs,
                latitude = lat,
                longitude = lon,
                cityName = city,
                method = PrayerCalcMethod.fromId(methodId),
                asrSchool = AsrSchool.fromId(asrId),
            )
        }.getOrNull()
    }

    fun todayFardPrayerEntries(
        context: Context,
        nowMs: Long = System.currentTimeMillis(),
        livePrefs: UserPreferences? = null,
    ): Pair<String, List<PrayerEntry>> {
        val schedule = computeLocalPrayerSchedule(context, nowMs, livePrefs)
        val location = schedule?.locationLabel?.takeIf { it.isNotBlank() } ?: "Local Time"
        val entries = schedule?.entries?.filter { it.prayer.isFard }.orEmpty()
        return location to entries
    }

    private fun persist(context: Context, cfg: PhoneRestrictionConfig) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SCHED_ENABLED, cfg.scheduleEnabled)
            .putInt(KEY_SCHED_START, cfg.scheduleStartMinutes)
            .putInt(KEY_SCHED_END, cfg.scheduleEndMinutes)
            .putBoolean(KEY_PRAYER_ENABLED, cfg.prayerAutoLockEnabled)
            .putLong(KEY_MANUAL_UNTIL, cfg.manualActiveUntilMs)
            .putString(KEY_CODE_SALT, cfg.emergencySalt)
            .putString(KEY_CODE_HASH, cfg.emergencyHash)
            .putLong(KEY_SNOOZED_UNTIL, cfg.snoozedUntilMs)
            .apply()
        _config.value = cfg
        loaded = true
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashCode(salt: String, code: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$code".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

/**
 * Automatically silences all notifications EXCEPT incoming Calls & SMS/Messages while
 * Phone Restriction Mode is active, restoring the user's prior DND settings when it ends.
 */
object PhoneRestrictionDndHelper {
    private const val DND_PREFS = "smilesleep_restriction_dnd"
    private const val KEY_OWNS_DND = "owns_dnd"
    private const val KEY_PREV_FILTER = "prev_filter"
    private const val KEY_PREV_CATS = "prev_cats"
    private const val KEY_PREV_CALLERS = "prev_callers"
    private const val KEY_PREV_MSG_SENDERS = "prev_msg_senders"

    fun enableRestrictionDnd(context: Context) {
        val appCtx = context.applicationContext
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!nm.isNotificationPolicyAccessGranted) return
        val sp = appCtx.getSharedPreferences(DND_PREFS, Context.MODE_PRIVATE)
        if (!sp.getBoolean(KEY_OWNS_DND, false)) {
            val prevFilter = runCatching { nm.currentInterruptionFilter }
                .getOrDefault(NotificationManager.INTERRUPTION_FILTER_ALL)
            val prevPolicy = runCatching { nm.notificationPolicy }.getOrNull()
            sp.edit()
                .putBoolean(KEY_OWNS_DND, true)
                .putInt(KEY_PREV_FILTER, prevFilter)
                .putInt(KEY_PREV_CATS, prevPolicy?.priorityCategories ?: 0)
                .putInt(KEY_PREV_CALLERS, prevPolicy?.priorityCallSenders ?: NotificationManager.Policy.PRIORITY_SENDERS_ANY)
                .putInt(KEY_PREV_MSG_SENDERS, prevPolicy?.priorityMessageSenders ?: NotificationManager.Policy.PRIORITY_SENDERS_ANY)
                .apply()
        }
        val desiredCats = NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
            NotificationManager.Policy.PRIORITY_CATEGORY_MESSAGES
        val currentPolicy = runCatching { nm.notificationPolicy }.getOrNull()
        val currentFilter = runCatching { nm.currentInterruptionFilter }
            .getOrDefault(NotificationManager.INTERRUPTION_FILTER_ALL)
        if (currentPolicy == null ||
            currentPolicy.priorityCategories != desiredCats ||
            currentPolicy.priorityCallSenders != NotificationManager.Policy.PRIORITY_SENDERS_ANY ||
            currentPolicy.priorityMessageSenders != NotificationManager.Policy.PRIORITY_SENDERS_ANY
        ) {
            runCatching {
                nm.setNotificationPolicy(
                    NotificationManager.Policy(
                        desiredCats,
                        NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                        NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                    ),
                )
            }
        }
        if (currentFilter != NotificationManager.INTERRUPTION_FILTER_PRIORITY) {
            runCatching { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY) }
        }
    }

    fun restoreDndIfOwned(context: Context) {
        val appCtx = context.applicationContext
        val sp = appCtx.getSharedPreferences(DND_PREFS, Context.MODE_PRIVATE)
        if (!sp.getBoolean(KEY_OWNS_DND, false)) return
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (nm != null && nm.isNotificationPolicyAccessGranted) {
            val prevFilter = sp.getInt(KEY_PREV_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
            val prevCats = sp.getInt(KEY_PREV_CATS, 0)
            val prevCallers = sp.getInt(KEY_PREV_CALLERS, NotificationManager.Policy.PRIORITY_SENDERS_ANY)
            val prevMsgSenders = sp.getInt(KEY_PREV_MSG_SENDERS, NotificationManager.Policy.PRIORITY_SENDERS_ANY)
            runCatching {
                nm.setNotificationPolicy(NotificationManager.Policy(prevCats, prevCallers, prevMsgSenders))
            }
            runCatching { nm.setInterruptionFilter(prevFilter) }
        }
        sp.edit().putBoolean(KEY_OWNS_DND, false).apply()
    }
}
