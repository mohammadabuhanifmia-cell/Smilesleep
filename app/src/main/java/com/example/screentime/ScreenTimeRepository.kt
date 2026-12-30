package com.example.screentime

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.R
import com.example.data.firebase.FirestoreQuotaGuard
import com.example.smartcontrols.SmartControlsPermissions
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class AppUsageEntry(
    val packageName: String,
    val appName: String,
    val usageMillis: Long,
    val limitMinutes: Int,
) {
    val usageMinutes: Int get() = (usageMillis / 60_000L).toInt()
    val isOverLimit: Boolean get() = limitMinutes > 0 && usageMillis >= limitMinutes * 60_000L
}

data class ScreenTimeDayRecord(
    val dayKey: String, // yyyy-MM-dd
    val totalMillis: Long,
    val topApps: List<AppUsageEntry> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

data class ScreenTimeCloudDaySummary(
    val dayKey: String,
    val totalMillis: Long,
    val appCount: Int,
)

object ScreenTimeRepository {
    private const val PREFS_LIMITS = "screen_time_limits"
    private const val PREFS_GRACE = "screen_time_grace_until"
    private const val KEY_CACHE_DAYS_PREFIX = "day_total_"
    private const val KEY_GRACE_EXTEND_ENABLED = "__grace_extend_enabled__"
    private const val KEY_GRACE_EXTEND_MINUTES = "__grace_extend_minutes__"

    private val appNameCache = ConcurrentHashMap<String, String>()
    private val appIconCache = ConcurrentHashMap<String, Drawable>()
    private val dayFmt = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    @Volatile
    private var lastCloudSyncDay: String = ""
    @Volatile
    private var lastCloudSyncMs: Long = 0L
    @Volatile
    private var lastCloudSyncTotalMs: Long = 0L

    fun todayKey(): String = dayFmt.get()!!.format(Date())

    fun dayKeyForOffset(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return dayFmt.get()!!.format(cal.time)
    }

    fun dayKeyForDate(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        return dayFmt.get()!!.format(cal.time)
    }

    fun hasUsageStatsAccess(context: Context): Boolean =
        SmartControlsPermissions.hasUsageStatsAccess(context)

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val started = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!started) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    fun getAppLimitMinutes(context: Context, packageName: String): Int {
        val sp = context.applicationContext.getSharedPreferences(PREFS_LIMITS, Context.MODE_PRIVATE)
        return sp.getInt(packageName, 0).coerceAtLeast(0)
    }

    fun setAppLimitMinutes(context: Context, packageName: String, limitMinutes: Int) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_LIMITS, Context.MODE_PRIVATE)
        if (limitMinutes <= 0) {
            sp.edit().remove(packageName).apply()
        } else {
            sp.edit().putInt(packageName, limitMinutes.coerceIn(1, 1440)).apply()
        }
    }

    fun getAllLimits(context: Context): Map<String, Int> {
        val sp = context.applicationContext.getSharedPreferences(PREFS_LIMITS, Context.MODE_PRIVATE)
        return sp.all.mapNotNull { (pkg, value) ->
            if (pkg.startsWith("__") || pkg.startsWith(KEY_CACHE_DAYS_PREFIX)) return@mapNotNull null
            val mins = (value as? Int) ?: return@mapNotNull null
            if (mins > 0) pkg to mins else null
        }.toMap()
    }

    fun hasAnyLimitConfigured(context: Context): Boolean = getAllLimits(context).isNotEmpty()

    fun isGraceExtendEnabled(context: Context): Boolean {
        val sp = context.applicationContext.getSharedPreferences(PREFS_LIMITS, Context.MODE_PRIVATE)
        return sp.getBoolean(KEY_GRACE_EXTEND_ENABLED, true)
    }

    fun setGraceExtendEnabled(context: Context, enabled: Boolean) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_LIMITS, Context.MODE_PRIVATE)
        sp.edit().putBoolean(KEY_GRACE_EXTEND_ENABLED, enabled).apply()
    }

    fun getGraceExtendMinutes(context: Context): Int {
        val sp = context.applicationContext.getSharedPreferences(PREFS_LIMITS, Context.MODE_PRIVATE)
        return sp.getInt(KEY_GRACE_EXTEND_MINUTES, 5).coerceIn(1, 30)
    }

    fun setGraceExtendMinutes(context: Context, minutes: Int) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_LIMITS, Context.MODE_PRIVATE)
        sp.edit().putInt(KEY_GRACE_EXTEND_MINUTES, minutes.coerceIn(1, 30)).apply()
    }

    fun grantGraceMinutes(context: Context, packageName: String, minutes: Int = 5) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_GRACE, Context.MODE_PRIVATE)
        val today = todayKey()
        val untilMs = System.currentTimeMillis() + minutes * 60_000L
        sp.edit().putString(packageName, "$today|$untilMs").apply()
    }

    fun isInGraceWindow(context: Context, packageName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val sp = context.applicationContext.getSharedPreferences(PREFS_GRACE, Context.MODE_PRIVATE)
        val raw = sp.getString(packageName, null) ?: return false
        val parts = raw.split("|")
        if (parts.size != 2) return false
        if (parts[0] != todayKey()) return false
        val untilMs = parts[1].toLongOrNull() ?: return false
        return nowMs < untilMs
    }

    fun resolveAppName(context: Context, packageName: String): String {
        appNameCache[packageName]?.let { return it }
        val pm = context.packageManager
        val label = runCatching {
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrDefault(packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() })
        appNameCache[packageName] = label
        return label
    }

    fun resolveAppIcon(context: Context, packageName: String): Drawable? {
        appIconCache[packageName]?.let { return it }
        val icon = runCatching {
            context.packageManager.getApplicationIcon(packageName)
        }.getOrNull()
        if (icon != null) appIconCache[packageName] = icon
        return icon
    }

    fun getTodayUsageForPackageMs(context: Context, packageName: String): Long {
        if (!hasUsageStatsAccess(context)) return 0L
        val (startMs, endMs) = dayRangeMillis(todayKey())
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return 0L
        val fromEvents = computeExactPerPackageFromEvents(usm, startMs, endMs)[packageName]
        if (fromEvents != null && fromEvents > 0L) return fromEvents
        val stats = runCatching { usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMs, endMs) }.getOrNull()
            ?: return 0L
        return stats
            .filter { it.packageName == packageName && it.lastTimeUsed >= startMs }
            .maxOfOrNull { it.totalTimeInForeground } ?: 0L
    }

    fun checkIfPackageExceededLimit(context: Context, packageName: String): Pair<Int, Long>? {
        val limitMin = getAppLimitMinutes(context, packageName)
        if (limitMin <= 0) return null
        if (isInGraceWindow(context, packageName)) return null
        val usedMs = getTodayUsageForPackageMs(context, packageName)
        if (usedMs >= limitMin * 60_000L) {
            return limitMin to usedMs
        }
        return null
    }

    private fun computeExactPerPackageFromEvents(
        usm: UsageStatsManager,
        startMs: Long,
        endMs: Long,
    ): Map<String, Long> {
        val events = runCatching { usm.queryEvents(startMs, endMs) }.getOrNull() ?: return emptyMap()
        val totals = HashMap<String, Long>()
        val openStarts = HashMap<String, Long>()
        val seenPkgs = HashSet<String>()
        var currentForegroundPkg: String? = null
        val ev = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(ev)
            val pkg = ev.packageName ?: continue
            val ts = ev.timeStamp.coerceIn(startMs, endMs)
            val isResume = ev.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                    @Suppress("DEPRECATION")
                    ev.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
            val isPause = ev.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                ev.eventType == UsageEvents.Event.ACTIVITY_STOPPED ||
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                    @Suppress("DEPRECATION")
                    ev.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND)
            if (isResume) {
                // Close any previous foreground app whose pause event was skipped by the OS
                val prev = currentForegroundPkg
                if (prev != null && prev != pkg) {
                    val prevStart = openStarts.remove(prev)
                    if (prevStart != null && ts > prevStart) {
                        val delta = (ts - prevStart).coerceAtMost(4L * 3_600_000L)
                        totals[prev] = (totals[prev] ?: 0L) + delta
                    }
                }
                currentForegroundPkg = pkg
                seenPkgs.add(pkg)
                if (!openStarts.containsKey(pkg)) {
                    openStarts[pkg] = ts
                }
            } else if (isPause) {
                val began = openStarts.remove(pkg)
                    ?: if (!seenPkgs.contains(pkg)) startMs else null
                seenPkgs.add(pkg)
                if (currentForegroundPkg == pkg) {
                    currentForegroundPkg = null
                }
                if (began != null && ts > began) {
                    val delta = (ts - began).coerceAtMost(8L * 3_600_000L)
                    totals[pkg] = (totals[pkg] ?: 0L) + delta
                }
            }
        }
        // Close any still-foreground app cleanly at endMs (cap single ongoing session to 4h for safety)
        openStarts.forEach { (pkg, began) ->
            if (endMs > began) {
                val delta = (endMs - began).coerceAtMost(4L * 3_600_000L)
                totals[pkg] = (totals[pkg] ?: 0L) + delta
            }
        }
        return totals
    }

    suspend fun loadDayUsage(context: Context, dayKey: String): ScreenTimeDayRecord = withContext(Dispatchers.IO) {
        if (!hasUsageStatsAccess(context)) {
            return@withContext ScreenTimeDayRecord(dayKey = dayKey, totalMillis = 0L, topApps = emptyList())
        }
        val (startMs, endMs) = dayRangeMillis(dayKey)
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext ScreenTimeDayRecord(dayKey = dayKey, totalMillis = 0L, topApps = emptyList())

        val pm = context.packageManager
        val launchablePkgs = runCatching {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .mapNotNull { it.activityInfo?.packageName }
                .toSet()
        }.getOrDefault(emptySet())

        fun isUserVisibleApp(pkg: String): Boolean {
            if (pkg == context.packageName) return false
            if (launchablePkgs.isEmpty()) return true
            if (pkg in launchablePkgs) return true
            return runCatching { pm.getLaunchIntentForPackage(pkg) != null }.getOrDefault(false)
        }

        // Prefer exact UsageEvents pairing for accurate day-bounded real-time screen time
        val eventTotals = computeExactPerPackageFromEvents(usm, startMs, endMs)
        val perPkg = HashMap<String, Long>()
        if (eventTotals.isNotEmpty()) {
            for ((pkg, ms) in eventTotals) {
                if (ms < 1_000L) continue
                if (!isUserVisibleApp(pkg)) continue
                perPkg[pkg] = ms
            }
        }
        // Supplement with UsageStatsManager interval totals if events missed older/active sessions
        val rawStats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMs, endMs)
        }.getOrNull().orEmpty()
        for (item in rawStats) {
            val pkg = item.packageName ?: continue
            if (item.lastTimeUsed < startMs) continue
            val fg = item.totalTimeInForeground
            if (fg < 1_000L) continue
            if (!isUserVisibleApp(pkg)) continue
            if (perPkg.isEmpty() || (!eventTotals.containsKey(pkg) && fg > 15_000L)) {
                val prev = perPkg[pkg] ?: 0L
                if (fg > prev) perPkg[pkg] = fg
            }
        }

        val limits = getAllLimits(context)
        val sortedApps = perPkg.entries
            .sortedByDescending { it.value }
            .map { (pkg, fgMs) ->
                AppUsageEntry(
                    packageName = pkg,
                    appName = resolveAppName(context, pkg),
                    usageMillis = fgMs,
                    limitMinutes = limits[pkg] ?: 0,
                )
            }

        val totalMs = sortedApps.sumOf { it.usageMillis }
        if (totalMs > 0L) {
            context.applicationContext.getSharedPreferences(PREFS_LIMITS, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_CACHE_DAYS_PREFIX + dayKey, totalMs)
                .apply()
        }

        ScreenTimeDayRecord(
            dayKey = dayKey,
            totalMillis = totalMs,
            topApps = sortedApps,
        )
    }

    fun loadLocalHistorySummaries(context: Context): List<ScreenTimeCloudDaySummary> {
        val sp = context.applicationContext.getSharedPreferences(PREFS_LIMITS, Context.MODE_PRIVATE)
        return sp.all.mapNotNull { (k, v) ->
            if (k.startsWith(KEY_CACHE_DAYS_PREFIX) && v is Long && v > 0L) {
                ScreenTimeCloudDaySummary(
                    dayKey = k.removePrefix(KEY_CACHE_DAYS_PREFIX),
                    totalMillis = v,
                    appCount = 0,
                )
            } else null
        }.sortedByDescending { it.dayKey }
    }

    suspend fun syncDayToFirestore(context: Context, record: ScreenTimeDayRecord) = withContext(Dispatchers.IO) {
        if (FirestoreQuotaGuard.isBackedOff()) return@withContext
        val uid = Firebase.auth.currentUser?.uid ?: return@withContext
        if (record.totalMillis <= 0L && record.topApps.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        val sameDay = lastCloudSyncDay == record.dayKey
        val elapsed = now - lastCloudSyncMs
        val deltaMs = kotlin.math.abs(record.totalMillis - lastCloudSyncTotalMs)
        if (sameDay && elapsed < 180_000L && deltaMs < 120_000L) return@withContext

        val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        val appsPayload = record.topApps.take(25).map { entry ->
            mapOf(
                "packageName" to entry.packageName,
                "appName" to entry.appName.take(80),
                "usageMillis" to entry.usageMillis.coerceIn(0L, 86_400_000L),
                "limitMinutes" to entry.limitMinutes,
            )
        }
        val payload = hashMapOf<String, Any>(
            "dayKey" to record.dayKey,
            "totalMillis" to record.totalMillis.coerceIn(0L, 86_400_000L),
            "appCount" to record.topApps.size,
            "topApps" to appsPayload,
            "updatedAtMs" to now,
        )
        runCatching {
            db.collection("users")
                .document(uid)
                .collection("screen_time_days")
                .document(record.dayKey)
                .set(payload, SetOptions.merge())
                .await()
            lastCloudSyncDay = record.dayKey
            lastCloudSyncMs = now
            lastCloudSyncTotalMs = record.totalMillis
        }.onFailure { err ->
            if (FirestoreQuotaGuard.isQuotaError(err)) FirestoreQuotaGuard.markQuotaExceeded()
        }
    }

    suspend fun fetchCloudDayHistory(context: Context): List<ScreenTimeCloudDaySummary> = withContext(Dispatchers.IO) {
        val localMap = LinkedHashMap<String, ScreenTimeCloudDaySummary>()
        loadLocalHistorySummaries(context).forEach { localMap[it.dayKey] = it }
        val uid = Firebase.auth.currentUser?.uid
        if (uid != null) {
            val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
            runCatching {
                val snap = FirebaseFirestore.getInstance(databaseId)
                    .collection("users")
                    .document(uid)
                    .collection("screen_time_days")
                    .get()
                    .await()
                for (doc in snap.documents) {
                    val dk = doc.getString("dayKey") ?: doc.id
                    val total = doc.getLong("totalMillis") ?: 0L
                    val count = (doc.getLong("appCount") ?: 0L).toInt()
                    if (total > 0L) {
                        val existing = localMap[dk]?.totalMillis ?: 0L
                        if (total >= existing) {
                            localMap[dk] = ScreenTimeCloudDaySummary(dayKey = dk, totalMillis = total, appCount = count)
                        }
                    }
                }
            }
        }
        localMap.values.sortedByDescending { it.dayKey }
    }

    suspend fun fetchCloudDayDetail(context: Context, dayKey: String): ScreenTimeDayRecord? = withContext(Dispatchers.IO) {
        val uid = Firebase.auth.currentUser?.uid ?: return@withContext null
        val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
        runCatching {
            val doc = FirebaseFirestore.getInstance(databaseId)
                .collection("users")
                .document(uid)
                .collection("screen_time_days")
                .document(dayKey)
                .get()
                .await()
            if (!doc.exists()) return@withContext null
            val total = doc.getLong("totalMillis") ?: 0L
            @Suppress("UNCHECKED_CAST")
            val rawApps = doc.get("topApps") as? List<Map<String, Any?>> ?: emptyList()
            val limits = getAllLimits(context)
            val apps = rawApps.mapNotNull { map ->
                val pkg = map["packageName"] as? String ?: return@mapNotNull null
                val name = (map["appName"] as? String)?.takeIf { it.isNotBlank() } ?: resolveAppName(context, pkg)
                val ms = (map["usageMillis"] as? Number)?.toLong() ?: 0L
                val lim = limits[pkg] ?: (map["limitMinutes"] as? Number)?.toInt() ?: 0
                AppUsageEntry(packageName = pkg, appName = name, usageMillis = ms, limitMinutes = lim)
            }.sortedByDescending { it.usageMillis }
            ScreenTimeDayRecord(
                dayKey = dayKey,
                totalMillis = total.coerceAtLeast(apps.sumOf { it.usageMillis }),
                topApps = apps,
            )
        }.getOrNull()
    }

    fun formatDurationCompact(millis: Long): String {
        val totalMinutes = (millis / 60_000L).toInt().coerceAtLeast(0)
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            mins > 0 -> "${mins}m"
            millis > 0L -> "<1m"
            else -> "0m"
        }
    }

    fun formatDayLabelLong(dayKey: String): String {
        if (dayKey == todayKey()) return "Today"
        if (dayKey == dayKeyForOffset(1)) return "Yesterday"
        val parsed = runCatching { dayFmt.get()!!.parse(dayKey) }.getOrNull() ?: return dayKey
        return SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).format(parsed)
    }

    fun parseDayKeyToCal(dayKey: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { dayFmt.get()!!.parse(dayKey) }.getOrNull()
        if (parsed != null) cal.time = parsed
        return cal
    }

    private fun dayRangeMillis(dayKey: String): Pair<Long, Long> {
        val parsed = runCatching { dayFmt.get()!!.parse(dayKey) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMs = cal.timeInMillis
        val endMs = if (dayKey == todayKey()) {
            System.currentTimeMillis()
        } else {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.timeInMillis - 1L
        }
        return startMs to endMs
    }
}
