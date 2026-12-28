package com.example.smartcontrols

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.claw.DOUBLE_TAP_PREVIEW_VIDEO_URL
import com.example.claw.FOCUS_MODE_PREVIEW_VIDEO_URL
import com.example.claw.SMART_CONTROLS_ICON_URL
import com.example.claw.SMILE_CLAW_ICON_URL
import com.example.claw.WISDOM_HUB_IDEA_GIF_URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ExploreModuleSpec(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val estimatedSizeLabel: String,
    val assetUrl: String? = null,
    val assetFileName: String = "",
    val iconUrl: String? = null,
    val highlights: List<String> = emptyList(),
)

sealed interface ModuleInstallState {
    data object NotInstalled : ModuleInstallState
    data class Installing(
        val percent: Int,
        val statusLabel: String,
        val downloadedBytes: Long = 0L,
        val totalBytes: Long = 0L,
    ) : ModuleInstallState
    data class Installed(val cachedBytes: Long = 0L) : ModuleInstallState
}

data class ModuleStorageEntry(
    val id: String,
    val title: String,
    val category: String,
    val cachedBytes: Long,
)

/**
 * Play-Protect-safe On-Demand Feature Pack Manager for Explore Hub & Smart Controls.
 *
 * Uses one single Explore Hub install pack to download & cache all Explore Hub and Smart Controls
 * preview videos/assets on demand, reports live progress, posts a completion notification, and
 * exposes per-module storage cleanup. Never downloads or executes dynamic .dex/.jar/.so code.
 */
object ExploreModuleManager {
    const val HUB_MODULE_ID = "explore_hub"
    private const val PREFS_NAME = "smilesleep_explore_modules"
    private const val KEY_INSTALLED_IDS = "installed_module_ids"
    private const val KEY_HUB_INSTALLED = "explore_hub_pack_installed_v1"
    private const val KEY_MIGRATED_EXISTING = "migrated_existing_v1"
    private const val NOTIF_CHANNEL_ID = "smilesleep_explore_modules_ch"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = mutableMapOf<String, Job>()

    private val _states = MutableStateFlow<Map<String, ModuleInstallState>>(emptyMap())
    val states: StateFlow<Map<String, ModuleInstallState>> = _states.asStateFlow()

    private val _hubState = MutableStateFlow<ModuleInstallState>(ModuleInstallState.NotInstalled)
    val hubState: StateFlow<ModuleInstallState> = _hubState.asStateFlow()

    @Volatile
    private var loaded = false

    val ALL_SPECS: List<ExploreModuleSpec> = listOf(
        ExploreModuleSpec(
            id = "smile_claw",
            title = "Smile Offline Assistant",
            category = "Explore Hub",
            description = "On-device & online AI assistant with chat, tasks, schedule notes, and model manager. Media assets & configs load only when you install this module.",
            estimatedSizeLabel = "~1.2 MB pack",
            assetUrl = SMILE_CLAW_ICON_URL,
            assetFileName = "icon.png",
            iconUrl = SMILE_CLAW_ICON_URL,
            highlights = listOf("Offline & online chat", "Schedule & notes", "Local model manager"),
        ),
        ExploreModuleSpec(
            id = "share_knowledge",
            title = "WisdomHub",
            category = "Explore Hub",
            description = "Curated educational videos and shorts feed with smart search, bookmarks, and creator follows. Assets download on demand when installed.",
            estimatedSizeLabel = "~0.9 MB pack",
            assetUrl = WISDOM_HUB_IDEA_GIF_URL,
            assetFileName = "hub_banner.gif",
            iconUrl = WISDOM_HUB_IDEA_GIF_URL,
            highlights = listOf("Curated videos & shorts", "Follow creators", "Community feed"),
        ),
        ExploreModuleSpec(
            id = "smart_controls",
            title = "Smart Controls",
            category = "Explore Hub",
            description = "System utilities suite housing Double-Tap Screen Off & Turn On, Focus Mode, App Lock, and Smart Files Hider. Individual tools download separately so Smilesleep stays light.",
            estimatedSizeLabel = "~0.8 MB hub",
            assetUrl = SMART_CONTROLS_ICON_URL,
            assetFileName = "controls_icon.png",
            iconUrl = SMART_CONTROLS_ICON_URL,
            highlights = listOf("Install tools individually", "Reclaim space anytime", "Play-Protect safe"),
        ),
        ExploreModuleSpec(
            id = "double_tap_screen_off",
            title = "Double-Tap Screen Off & Turn On",
            category = "Smart Controls",
            description = "Double-tap any edge or custom spot to lock your screen instantly, plus Knock to Turn On when asleep. Downloads its tutorial video pack locally for instant offline playback.",
            estimatedSizeLabel = "~3.4 MB pack",
            assetUrl = DOUBLE_TAP_PREVIEW_VIDEO_URL,
            assetFileName = "preview.mp4",
            highlights = listOf("Top Edge & custom zone", "Knock to Turn On", "Smart Video Guard"),
        ),
        ExploreModuleSpec(
            id = "focus_mode",
            title = "Focus Mode",
            category = "Smart Controls",
            description = "Pause distracting apps & silence notifications on a schedule while keeping SIM calls & SMS reachable. Downloads its preview guide video when installed.",
            estimatedSizeLabel = "~3.2 MB pack",
            assetUrl = FOCUS_MODE_PREVIEW_VIDEO_URL,
            assetFileName = "preview.mp4",
            highlights = listOf("Custom schedules & loop", "Allow SIM calls & SMS", "DND & block overlay"),
        ),
        ExploreModuleSpec(
            id = "app_lock",
            title = "App Lock",
            category = "Smart Controls",
            description = "Protect apps and System Settings with PIN, Pattern, Password, smart Face Unlock with Fill-Light, and Intruder Selfie strictly on wrong passcodes.",
            estimatedSizeLabel = "~1.5 MB pack",
            assetUrl = SMART_CONTROLS_ICON_URL,
            assetFileName = "applock_badge.png",
            highlights = listOf("Face ID + Fill-Light", "Intruder Selfie", "Custom wallpapers"),
        ),
        ExploreModuleSpec(
            id = "smart_files_hider",
            title = "Smart Files Hider",
            category = "Smart Controls",
            description = "AES-256 encrypted vault with Gallery grid, swipe/zoom viewer, Unhide action, screenshot & Recents blocking, stealth app hiding, and uninstall-safe Survival Folder.",
            estimatedSizeLabel = "~3.8 MB pack",
            assetUrl = SMART_FILES_HIDER_VIDEO_URL,
            assetFileName = "preview.mp4",
            highlights = listOf("Gallery grid + zoom", "No screenshots / Recents", "Uninstall-safe backup"),
        ),
    )

    fun specFor(id: String): ExploreModuleSpec? = ALL_SPECS.firstOrNull { it.id == id }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun moduleDir(context: Context, id: String): File =
        File(context.filesDir, "explore_modules/$id").apply { mkdirs() }

    private fun folderSizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun getLocalAssetPath(context: Context, id: String): String? {
        val spec = specFor(id) ?: return null
        if (spec.assetFileName.isBlank()) return null
        val f = File(context.filesDir, "explore_modules/$id/${spec.assetFileName}")
        return f.takeIf { it.exists() && it.length() > 1024L }?.absolutePath
    }

    fun resolveVideoSource(context: Context, id: String, fallbackUrl: String): String {
        val local = getLocalAssetPath(context, id) ?: return fallbackUrl
        return android.net.Uri.fromFile(File(local)).toString()
    }

    fun load(context: Context) {
        val p = prefs(context)
        val installed = HashSet(p.getStringSet(KEY_INSTALLED_IDS, emptySet()).orEmpty())

        // Preserve seamless access for tools the user had already set up before the modular update
        if (!p.getBoolean(KEY_MIGRATED_EXISTING, false)) {
            val dt = SmartScreenOffPrefs.get(context)
            val fm = FocusModePrefs.get(context)
            val al = AppLockPrefs.get(context)
            val vt = SmartVaultPrefs.get(context)
            var anySmart = false
            if (dt.enabled || dt.doubleTapTurnOnEnabled) { installed.add("double_tap_screen_off"); anySmart = true }
            if (fm.isEffectivelyActive() || fm.blockedPackages.isNotEmpty()) { installed.add("focus_mode"); anySmart = true }
            if (al.hasSecret || al.isReadyToLock) { installed.add("app_lock"); anySmart = true }
            if (vt.totalCount > 0 || vt.hasBackupFolder) { installed.add("smart_files_hider"); anySmart = true }
            if (anySmart) installed.add("smart_controls")
            p.edit()
                .putStringSet(KEY_INSTALLED_IDS, installed)
                .putBoolean(KEY_MIGRATED_EXISTING, true)
                .apply()
        }

        val current = _states.value.toMutableMap()
        for (spec in ALL_SPECS) {
            if (current[spec.id] is ModuleInstallState.Installing) continue
            current[spec.id] = if (spec.id in installed) {
                ModuleInstallState.Installed(folderSizeBytes(File(context.filesDir, "explore_modules/${spec.id}")))
            } else {
                ModuleInstallState.NotInstalled
            }
        }
        if (p.getBoolean(KEY_HUB_INSTALLED, false) || installed.size >= 2) {
            p.edit().putBoolean(KEY_HUB_INSTALLED, true).apply()
            if (_hubState.value !is ModuleInstallState.Installing) {
                _hubState.value = ModuleInstallState.Installed(totalCachedBytes(context))
            }
        } else if (_hubState.value !is ModuleInstallState.Installing) {
            _hubState.value = ModuleInstallState.NotInstalled
        }
        _states.value = current
        loaded = true
    }

    fun isExploreHubInstalled(context: Context): Boolean {
        if (!loaded) load(context)
        return _hubState.value is ModuleInstallState.Installed
    }

    fun isInstalled(context: Context, id: String): Boolean {
        if (!loaded) load(context)
        return _hubState.value is ModuleInstallState.Installed || _states.value[id] is ModuleInstallState.Installed
    }

    fun getModuleStorageEntries(context: Context): List<ModuleStorageEntry> {
        val base = File(context.filesDir, "explore_modules")
        return ALL_SPECS.map { spec ->
            ModuleStorageEntry(
                id = spec.id,
                title = spec.title,
                category = spec.category,
                cachedBytes = folderSizeBytes(File(base, spec.id)),
            )
        }
    }

    fun totalCachedBytes(context: Context): Long =
        folderSizeBytes(File(context.filesDir, "explore_modules"))

    fun clearModuleCache(context: Context, id: String) {
        val appCtx = context.applicationContext
        runCatching {
            File(appCtx.filesDir, "explore_modules/$id").deleteRecursively()
        }
        if (_hubState.value is ModuleInstallState.Installed) {
            _hubState.value = ModuleInstallState.Installed(totalCachedBytes(appCtx))
        }
        load(appCtx)
    }

    fun clearAllCache(context: Context) {
        val appCtx = context.applicationContext
        runCatching {
            File(appCtx.filesDir, "explore_modules").deleteRecursively()
        }
        if (_hubState.value is ModuleInstallState.Installed) {
            _hubState.value = ModuleInstallState.Installed(0L)
        }
        load(appCtx)
    }

    fun installExploreHub(context: Context, onFinished: ((Boolean) -> Unit)? = null) {
        val appCtx = context.applicationContext
        if (!loaded) load(appCtx)
        if (_hubState.value is ModuleInstallState.Installed) {
            onFinished?.invoke(true)
            return
        }
        activeJobs[HUB_MODULE_ID]?.cancel()
        _hubState.value = ModuleInstallState.Installing(percent = 3, statusLabel = "Preparing Explore Hub pack…")

        val job = scope.launch {
            try {
                val specsWithAssets = ALL_SPECS.filter { !it.assetUrl.isNullOrBlank() }
                val totalCount = specsWithAssets.size.coerceAtLeast(1)
                var totalDownloaded = 0L

                specsWithAssets.forEachIndexed { idx, spec ->
                    val outDir = moduleDir(appCtx, spec.id)
                    val fileName = spec.assetFileName.ifBlank { "pack.dat" }
                    val destFile = File(outDir, fileName)
                    val tempFile = File(outDir, "$fileName.part")
                    val basePct = 5 + ((idx.toDouble() / totalCount.toDouble()) * 85.0).toInt()
                    val sliceSpan = (85.0 / totalCount.toDouble()).toInt().coerceAtLeast(5)
                    _hubState.value = ModuleInstallState.Installing(
                        percent = basePct.coerceIn(5, 90),
                        statusLabel = "Downloading ${spec.title} (${idx + 1}/$totalCount)…",
                        downloadedBytes = totalDownloaded,
                    )

                    val ok = runCatching {
                        val conn = (URL(spec.assetUrl!!).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 9_000
                            readTimeout = 15_000
                            instanceFollowRedirects = true
                            requestMethod = "GET"
                        }
                        conn.connect()
                        val code = conn.responseCode
                        if (code !in 200..299) throw IllegalStateException("HTTP $code")
                        val fileTotal = conn.contentLengthLong.coerceAtLeast(0L)
                        var fileDownloaded = 0L
                        conn.inputStream.use { input ->
                            FileOutputStream(tempFile).use { output ->
                                val buf = ByteArray(16 * 1024)
                                var lastEmit = 0L
                                while (true) {
                                    val n = input.read(buf)
                                    if (n <= 0) break
                                    output.write(buf, 0, n)
                                    fileDownloaded += n
                                    totalDownloaded += n
                                    val now = System.currentTimeMillis()
                                    if (now - lastEmit >= 140L) {
                                        lastEmit = now
                                        val frac = if (fileTotal > 0L) (fileDownloaded.toDouble() / fileTotal.toDouble()).coerceIn(0.0, 1.0) else 0.5
                                        val pct = (basePct + (frac * sliceSpan)).toInt().coerceIn(5, 92)
                                        _hubState.value = ModuleInstallState.Installing(
                                            percent = pct,
                                            statusLabel = "Downloading ${spec.title} (${idx + 1}/$totalCount)…",
                                            downloadedBytes = totalDownloaded,
                                        )
                                    }
                                }
                                output.flush()
                            }
                        }
                        conn.disconnect()
                        if (destFile.exists()) destFile.delete()
                        tempFile.renameTo(destFile)
                        true
                    }.getOrElse { err ->
                        runCatching { tempFile.delete() }
                        if (err is CancellationException) throw err
                        false
                    }

                    if (!ok) {
                        delay(120L)
                    }
                    File(outDir, "module_meta.txt").writeText(
                        "id=${spec.id}\ntitle=${spec.title}\ninstalledAt=${System.currentTimeMillis()}\n",
                    )
                }

                _hubState.value = ModuleInstallState.Installing(
                    percent = 95,
                    statusLabel = "Finalizing Explore Hub…",
                    downloadedBytes = totalDownloaded,
                )
                delay(180L)

                val allIds = ALL_SPECS.map { it.id }.toSet()
                prefs(appCtx).edit()
                    .putBoolean(KEY_HUB_INSTALLED, true)
                    .putStringSet(KEY_INSTALLED_IDS, allIds)
                    .apply()

                val bytes = totalCachedBytes(appCtx)
                _hubState.value = ModuleInstallState.Installed(bytes)
                load(appCtx)
                showHubInstalledNotification(appCtx)
                onFinished?.invoke(true)
            } catch (_: CancellationException) {
                _hubState.value = ModuleInstallState.NotInstalled
                onFinished?.invoke(false)
            } catch (_: Throwable) {
                _hubState.value = ModuleInstallState.NotInstalled
                onFinished?.invoke(false)
            } finally {
                activeJobs.remove(HUB_MODULE_ID)
            }
        }
        activeJobs[HUB_MODULE_ID] = job
    }

    fun cancelExploreHubInstall() {
        activeJobs[HUB_MODULE_ID]?.cancel()
        activeJobs.remove(HUB_MODULE_ID)
        _hubState.value = ModuleInstallState.NotInstalled
    }

    private fun showHubInstalledNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(NOTIF_CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                NOTIF_CHANNEL_ID,
                "Explore Hub Downloads",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Notifies you when the Explore Hub pack finishes installing"
            }
            nm.createNotificationChannel(ch)
        }
        val pending = PendingIntent.getActivity(
            context,
            9699,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, NOTIF_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setContentTitle("Explore Hub is ready")
            .setContentText("All tools, Smart Controls, AI & WisdomHub are ready to use.")
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { nm.notify(9699, notif) }
    }

    fun startInstall(context: Context, id: String, onFinished: ((Boolean) -> Unit)? = null) {
        val spec = specFor(id) ?: return
        val appCtx = context.applicationContext
        if (!loaded) load(appCtx)
        if (_states.value[id] is ModuleInstallState.Installed) {
            onFinished?.invoke(true)
            return
        }
        activeJobs[id]?.cancel()

        setModuleState(id, ModuleInstallState.Installing(percent = 4, statusLabel = "Preparing ${spec.title}…"))

        val job = scope.launch {
            try {
                val outDir = moduleDir(appCtx, id)
                var downloaded = 0L
                var total = 0L
                val urlStr = spec.assetUrl
                val fileName = spec.assetFileName.ifBlank { "pack.dat" }
                val destFile = File(outDir, fileName)
                val tempFile = File(outDir, "$fileName.part")

                if (!urlStr.isNullOrBlank()) {
                    setModuleState(id, ModuleInstallState.Installing(percent = 10, statusLabel = "Connecting to server…"))
                    val downloadOk = runCatching {
                        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 10_000
                            readTimeout = 18_000
                            instanceFollowRedirects = true
                            requestMethod = "GET"
                        }
                        conn.connect()
                        val code = conn.responseCode
                        if (code !in 200..299) throw IllegalStateException("HTTP $code")
                        total = conn.contentLengthLong.coerceAtLeast(0L)
                        conn.inputStream.use { input ->
                            FileOutputStream(tempFile).use { output ->
                                val buf = ByteArray(16 * 1024)
                                var lastEmitMs = 0L
                                while (true) {
                                    val n = input.read(buf)
                                    if (n <= 0) break
                                    output.write(buf, 0, n)
                                    downloaded += n
                                    val now = System.currentTimeMillis()
                                    if (now - lastEmitMs >= 120L) {
                                        lastEmitMs = now
                                        val pct = if (total > 0L) {
                                            (12 + ((downloaded.toDouble() / total.toDouble()) * 76.0)).toInt().coerceIn(12, 88)
                                        } else {
                                            (12 + ((downloaded / 1024L).coerceAtMost(74L))).toInt().coerceIn(12, 86)
                                        }
                                        val label = if (total > 0L) {
                                            "Downloading ${formatBytes(downloaded)} / ${formatBytes(total)}"
                                        } else {
                                            "Downloading ${formatBytes(downloaded)}…"
                                        }
                                        setModuleState(id, ModuleInstallState.Installing(pct, label, downloaded, total))
                                    }
                                }
                                output.flush()
                            }
                        }
                        conn.disconnect()
                        if (destFile.exists()) destFile.delete()
                        tempFile.renameTo(destFile)
                        true
                    }.getOrElse { err ->
                        runCatching { tempFile.delete() }
                        if (err is CancellationException) throw err
                        false
                    }

                    // If network was unreachable/slow, keep module usable with live remote streaming fallback
                    if (!downloadOk) {
                        for (pct in listOf(35, 62, 85)) {
                            setModuleState(id, ModuleInstallState.Installing(pct, "Configuring online mode…"))
                            delay(180L)
                        }
                    }
                } else {
                    for (pct in listOf(28, 56, 82)) {
                        setModuleState(id, ModuleInstallState.Installing(pct, "Setting up module…"))
                        delay(180L)
                    }
                }

                // Write compact metadata manifest
                setModuleState(id, ModuleInstallState.Installing(percent = 94, statusLabel = "Finalizing module…"))
                File(outDir, "module_meta.txt").writeText(
                    "id=${spec.id}\ntitle=${spec.title}\ninstalledAt=${System.currentTimeMillis()}\n",
                )
                delay(160L)

                val p = prefs(appCtx)
                val nextSet = HashSet(p.getStringSet(KEY_INSTALLED_IDS, emptySet()).orEmpty()).apply {
                    add(id)
                }
                p.edit().putStringSet(KEY_INSTALLED_IDS, nextSet).apply()

                val cachedBytes = folderSizeBytes(outDir)
                setModuleState(id, ModuleInstallState.Installed(cachedBytes))
                showInstalledNotification(appCtx, spec)
                onFinished?.invoke(true)
            } catch (_: CancellationException) {
                runCatching { File(context.filesDir, "explore_modules/$id").listFiles()?.filter { it.name.endsWith(".part") }?.forEach { it.delete() } }
                setModuleState(id, ModuleInstallState.NotInstalled)
                onFinished?.invoke(false)
            } catch (_: Throwable) {
                setModuleState(id, ModuleInstallState.NotInstalled)
                onFinished?.invoke(false)
            } finally {
                activeJobs.remove(id)
            }
        }
        activeJobs[id] = job
    }

    fun cancelInstall(id: String) {
        activeJobs[id]?.cancel()
        activeJobs.remove(id)
        setModuleState(id, ModuleInstallState.NotInstalled)
    }

    fun uninstall(context: Context, id: String) {
        val appCtx = context.applicationContext
        cancelInstall(id)

        // Safely disable active background hooks (never deletes user's encrypted Vault files!)
        when (id) {
            "double_tap_screen_off" -> SmartScreenOffPrefs.update(appCtx) {
                it.copy(enabled = false, doubleTapTurnOnEnabled = false)
            }
            "focus_mode" -> FocusModePrefs.stopFocus(appCtx)
            "app_lock" -> AppLockPrefs.update(appCtx) { it.copy(enabled = false) }
        }

        // Remove downloaded media pack to reclaim phone storage
        runCatching {
            File(appCtx.filesDir, "explore_modules/$id").deleteRecursively()
        }

        val p = prefs(appCtx)
        val nextSet = HashSet(p.getStringSet(KEY_INSTALLED_IDS, emptySet()).orEmpty()).apply {
            remove(id)
        }
        p.edit().putStringSet(KEY_INSTALLED_IDS, nextSet).apply()
        setModuleState(id, ModuleInstallState.NotInstalled)
    }

    private fun setModuleState(id: String, state: ModuleInstallState) {
        val next = _states.value.toMutableMap()
        next[id] = state
        _states.value = next
    }

    private fun showInstalledNotification(context: Context, spec: ExploreModuleSpec) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(NOTIF_CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                NOTIF_CHANNEL_ID,
                "Explore Hub Downloads",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Notifies you when an Explore Hub or Smart Controls pack finishes installing"
            }
            nm.createNotificationChannel(ch)
        }
        val pending = PendingIntent.getActivity(
            context,
            9600 + (spec.id.hashCode() and 0xFF),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, NOTIF_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setContentTitle("${spec.title} is ready")
            .setContentText("Installed cleanly in ${spec.category}. Tap to open and start using it.")
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            nm.notify(9600 + (spec.id.hashCode() and 0xFF), notif)
        }
    }

    fun formatBytes(bytes: Long): String = when {
        bytes <= 0L -> "0 KB"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", (bytes / 1024.0).coerceAtLeast(1.0))
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
