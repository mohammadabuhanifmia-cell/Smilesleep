package com.example.smartcontrols

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import android.telecom.TelecomManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.Locale

data class FocusModeConfig(
    val active: Boolean = false,
    val loopUntilTurnedOff: Boolean = false,
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 11,
    val endMinute: Int = 0,
    val startedAtEpochMs: Long = 0L,
    val endEpochMs: Long = 0L,
    val blockAllApps: Boolean = false,
    val blockedPackages: Set<String> = emptySet(),
    val allowSimCalls: Boolean = true,
    val allowSimSms: Boolean = true,
    val blockNotifications: Boolean = true,
    val showWarningOverlay: Boolean = true,
    val sessionTitle: String = "Deep Focus",
) {
    fun isEffectivelyActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!active) return false
        if (loopUntilTurnedOff) return true
        return endEpochMs == 0L || nowMs < endEpochMs
    }

    fun remainingMillis(nowMs: Long = System.currentTimeMillis()): Long {
        if (!active || loopUntilTurnedOff || endEpochMs <= 0L) return -1L
        return (endEpochMs - nowMs).coerceAtLeast(0L)
    }

    fun shouldBlockPackage(context: Context, packageName: String): Boolean {
        if (!isEffectivelyActive()) return false
        val pkg = packageName.trim()
        if (pkg.isBlank()) return false
        if (pkg == context.packageName) return false
        if (FocusModePrefs.isAlwaysAllowedSystemPackage(context, pkg, allowSimCalls, allowSimSms)) return false
        return if (blockAllApps) true else pkg in blockedPackages
    }
}

object FocusModePrefs {
    private const val PREFS_NAME = "smart_controls_focus_prefs"
    private const val KEY_ACTIVE = "focus_active"
    private const val KEY_LOOP = "focus_loop"
    private const val KEY_START_HOUR = "focus_start_hour"
    private const val KEY_START_MIN = "focus_start_min"
    private const val KEY_END_HOUR = "focus_end_hour"
    private const val KEY_END_MIN = "focus_end_min"
    private const val KEY_STARTED_AT = "focus_started_at"
    private const val KEY_END_EPOCH = "focus_end_epoch"
    private const val KEY_BLOCK_ALL = "focus_block_all"
    private const val KEY_BLOCKED_PKGS = "focus_blocked_pkgs"
    private const val KEY_ALLOW_CALLS = "focus_allow_calls"
    private const val KEY_ALLOW_SMS = "focus_allow_sms"
    private const val KEY_BLOCK_NOTIFS = "focus_block_notifs"
    private const val KEY_SHOW_WARNING = "focus_show_warning"
    private const val KEY_TITLE = "focus_title"
    private const val KEY_DND_APPLIED_BY_US = "focus_dnd_applied_by_us"
    private const val KEY_PREV_DND_FILTER = "focus_prev_dnd_filter"

    private const val REQUEST_CODE_END_ALARM = 9411

    private val _config = MutableStateFlow(FocusModeConfig())
    val config: StateFlow<FocusModeConfig> = _config.asStateFlow()

    @Volatile
    private var loaded = false

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context): FocusModeConfig {
        val p = prefs(context)
        val raw = FocusModeConfig(
            active = p.getBoolean(KEY_ACTIVE, false),
            loopUntilTurnedOff = p.getBoolean(KEY_LOOP, false),
            startHour = p.getInt(KEY_START_HOUR, 9).coerceIn(0, 23),
            startMinute = p.getInt(KEY_START_MIN, 0).coerceIn(0, 59),
            endHour = p.getInt(KEY_END_HOUR, 11).coerceIn(0, 23),
            endMinute = p.getInt(KEY_END_MIN, 0).coerceIn(0, 59),
            startedAtEpochMs = p.getLong(KEY_STARTED_AT, 0L),
            endEpochMs = p.getLong(KEY_END_EPOCH, 0L),
            blockAllApps = p.getBoolean(KEY_BLOCK_ALL, false),
            blockedPackages = p.getStringSet(KEY_BLOCKED_PKGS, emptySet())?.toSet().orEmpty(),
            allowSimCalls = p.getBoolean(KEY_ALLOW_CALLS, true),
            allowSimSms = p.getBoolean(KEY_ALLOW_SMS, true),
            blockNotifications = p.getBoolean(KEY_BLOCK_NOTIFS, true),
            showWarningOverlay = p.getBoolean(KEY_SHOW_WARNING, true),
            sessionTitle = p.getString(KEY_TITLE, "Deep Focus").orEmpty().ifBlank { "Deep Focus" },
        )
        // Auto-expire finished sessions on load
        val normalized = if (raw.active && !raw.loopUntilTurnedOff && raw.endEpochMs > 0L && System.currentTimeMillis() >= raw.endEpochMs) {
            restoreDndIfNeeded(context)
            raw.copy(active = false, endEpochMs = 0L).also { persist(context, it) }
        } else {
            raw
        }
        _config.value = normalized
        loaded = true
        return normalized
    }

    fun get(context: Context): FocusModeConfig =
        if (loaded) _config.value else load(context)

    fun update(context: Context, transform: (FocusModeConfig) -> FocusModeConfig): FocusModeConfig {
        val next = transform(get(context))
        persist(context, next)
        _config.value = next
        if (next.isEffectivelyActive()) {
            applyDndForFocus(context, next)
        }
        SmartControlsService.syncFromPrefs(context)
        return next
    }

    fun startFocus(
        context: Context,
        draft: FocusModeConfig,
        durationMinutesOverride: Int? = null,
    ): FocusModeConfig {
        val now = System.currentTimeMillis()
        val endMs = when {
            draft.loopUntilTurnedOff -> 0L
            durationMinutesOverride != null && durationMinutesOverride > 0 ->
                now + durationMinutesOverride * 60_000L
            else -> computeNextWindowEndMs(draft.endHour, draft.endMinute, now)
        }
        val activeCfg = draft.copy(
            active = true,
            startedAtEpochMs = now,
            endEpochMs = endMs,
        )
        persist(context, activeCfg)
        _config.value = activeCfg
        FocusNotificationHelper.showActiveNotification(context, activeCfg)
        scheduleEndAlarm(context, endMs)
        applyDndForFocus(context, activeCfg)
        SmartControlsService.syncFromPrefs(context)
        return activeCfg
    }

    fun stopFocus(context: Context): FocusModeConfig {
        val next = get(context).copy(active = false, endEpochMs = 0L)
        persist(context, next)
        _config.value = next
        cancelEndAlarm(context)
        FocusNotificationHelper.cancelNotification(context)
        restoreDndIfNeeded(context)
        SmartControlsService.syncFromPrefs(context)
        return next
    }

    private fun applyDndForFocus(context: Context, cfg: FocusModeConfig) {
        if (!cfg.blockNotifications) {
            restoreDndIfNeeded(context)
            return
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!SmartControlsPermissions.hasDndPolicyAccess(context)) return
        val p = prefs(context)
        runCatching {
            if (!p.getBoolean(KEY_DND_APPLIED_BY_US, false)) {
                p.edit()
                    .putBoolean(KEY_DND_APPLIED_BY_US, true)
                    .putInt(KEY_PREV_DND_FILTER, nm.currentInterruptionFilter)
                    .apply()
            }
            var categories = NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS
            if (cfg.allowSimCalls) {
                categories = categories or
                    NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
                    NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS
            }
            if (cfg.allowSimSms) {
                categories = categories or NotificationManager.Policy.PRIORITY_CATEGORY_MESSAGES
            }
            val callSenders = if (cfg.allowSimCalls) NotificationManager.Policy.PRIORITY_SENDERS_ANY else NotificationManager.Policy.PRIORITY_SENDERS_STARRED
            val msgSenders = if (cfg.allowSimSms) NotificationManager.Policy.PRIORITY_SENDERS_ANY else NotificationManager.Policy.PRIORITY_SENDERS_STARRED
            nm.notificationPolicy = NotificationManager.Policy(categories, callSenders, msgSenders)
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        }
    }

    private fun restoreDndIfNeeded(context: Context) {
        val p = prefs(context)
        if (!p.getBoolean(KEY_DND_APPLIED_BY_US, false)) return
        val prevFilter = p.getInt(KEY_PREV_DND_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
        p.edit().putBoolean(KEY_DND_APPLIED_BY_US, false).apply()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!SmartControlsPermissions.hasDndPolicyAccess(context)) return
        runCatching {
            nm.setInterruptionFilter(prevFilter)
        }
    }

    fun computeNextWindowEndMs(endHour: Int, endMinute: Int, nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, endHour.coerceIn(0, 23))
            set(Calendar.MINUTE, endMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMs + 60_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun scheduleEndAlarm(context: Context, endMs: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelEndAlarm(context)
        if (endMs <= 0L) return
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_END_ALARM,
            Intent(context, FocusModeReceiver::class.java).setAction(FocusModeReceiver.ACTION_FOCUS_END_ALARM),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endMs, pi)
        }
    }

    private fun cancelEndAlarm(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_END_ALARM,
            Intent(context, FocusModeReceiver::class.java).setAction(FocusModeReceiver.ACTION_FOCUS_END_ALARM),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            runCatching { am.cancel(pi) }
            pi.cancel()
        }
    }

    private fun persist(context: Context, cfg: FocusModeConfig) {
        prefs(context).edit()
            .putBoolean(KEY_ACTIVE, cfg.active)
            .putBoolean(KEY_LOOP, cfg.loopUntilTurnedOff)
            .putInt(KEY_START_HOUR, cfg.startHour)
            .putInt(KEY_START_MIN, cfg.startMinute)
            .putInt(KEY_END_HOUR, cfg.endHour)
            .putInt(KEY_END_MIN, cfg.endMinute)
            .putLong(KEY_STARTED_AT, cfg.startedAtEpochMs)
            .putLong(KEY_END_EPOCH, cfg.endEpochMs)
            .putBoolean(KEY_BLOCK_ALL, cfg.blockAllApps)
            .putStringSet(KEY_BLOCKED_PKGS, cfg.blockedPackages)
            .putBoolean(KEY_ALLOW_CALLS, cfg.allowSimCalls)
            .putBoolean(KEY_ALLOW_SMS, cfg.allowSimSms)
            .putBoolean(KEY_BLOCK_NOTIFS, cfg.blockNotifications)
            .putBoolean(KEY_SHOW_WARNING, cfg.showWarningOverlay)
            .putString(KEY_TITLE, cfg.sessionTitle)
            .apply()
    }

    fun isSimDialerPackage(context: Context, pkg: String): Boolean {
        val lower = pkg.lowercase(Locale.US)
        val defaultDialer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                (context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager)?.defaultDialerPackage
            } else null
        }.getOrNull()
        if (!defaultDialer.isNullOrBlank() && pkg == defaultDialer) return true
        return DIALER_PACKAGE_HINTS.any { lower == it || lower.contains(it) }
    }

    fun isSimSmsPackage(context: Context, pkg: String): Boolean {
        val lower = pkg.lowercase(Locale.US)
        val defaultSms = runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()
        if (!defaultSms.isNullOrBlank() && pkg == defaultSms) return true
        return SMS_PACKAGE_HINTS.any { lower == it || lower.contains(it) }
    }

    fun isAlwaysAllowedSystemPackage(
        context: Context,
        pkg: String,
        allowSimCalls: Boolean,
        allowSimSms: Boolean,
    ): Boolean {
        val lower = pkg.lowercase(Locale.US)
        if (pkg == context.packageName) return true
        if (lower == "android" || lower == "com.android.systemui" || lower == "com.android.settings") return true
        // Always keep default home launcher accessible so "Return Home" works cleanly
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val homePkg = runCatching {
            context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
        }.getOrNull()
        if (!homePkg.isNullOrBlank() && pkg == homePkg) return true
        if (lower.contains("launcher") || lower.contains("trebuchet") || lower.contains("nexuslauncher")) return true
        if (allowSimCalls && isSimDialerPackage(context, pkg)) return true
        if (allowSimSms && isSimSmsPackage(context, pkg)) return true
        return false
    }

    private val DIALER_PACKAGE_HINTS = listOf(
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.incallui",
        "com.android.server.telecom",
        "com.android.phone",
        "com.samsung.android.dialer",
        "com.samsung.android.incallui",
        "com.oplus.dialer",
        "com.coloros.dialer",
        "com.oneplus.dialer",
        "com.vivo.dialer",
        "com.huawei.contacts",
        "com.miui.phone",
        "com.asus.contacts",
    )

    private val SMS_PACKAGE_HINTS = listOf(
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.android.messaging",
        "com.samsung.android.messaging",
        "com.oneplus.mms",
        "com.coloros.mms",
        "com.oplus.mms",
        "com.miui.mms",
        "com.vivo.mms",
        "com.huawei.message",
    )
}
