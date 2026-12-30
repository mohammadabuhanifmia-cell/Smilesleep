package com.example.smartcontrols

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.sqrt

/**
 * Unified, Play-Protect-safe foreground service powering:
 * 1) App Lock foreground app detection via UsageStatsManager + overlay-backed Activity launch
 * 2) Focus Mode blocked-app guard & automatic expiration sync
 * 3) Double-Tap Quick Screen Off zone (TYPE_APPLICATION_OVERLAY + DevicePolicyManager.lockNow)
 * 4) Double-Tap / Knock to Turn Screen On via accelerometer while screen is off
 */
class SmartControlsService : Service(), SensorEventListener {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var overlayLayoutParams: WindowManager.LayoutParams? = null
    private var lastTapElapsedMs: Long = 0L
    private var singleTapPassThroughRunnable: Runnable? = null
    private var restoreTouchRunnable: Runnable? = null
    private var passThroughHintShown: Boolean = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private var monitorLoopScheduled = false
    private var lastEventQueryMs: Long = 0L
    private var lastObservedForegroundPkg: String = ""
    private var activeForegroundPackage: String = ""

    private var sensorManager: SensorManager? = null
    private var wakeSensor: Sensor? = null
    private var usingLinearAccel = false
    private var screenOffWakeLock: PowerManager.WakeLock? = null
    private var screenReceiverRegistered = false
    private var sensorRegistered = false
    private var lastKnockElapsedMs: Long = 0L
    private var lastWakeElapsedMs: Long = 0L
    private val gravityEst = FloatArray(3)
    private var gravityInitialized = false
    private var lastVaultGuardLaunchElapsedMs: Long = 0L
    private var lastRestrictionLaunchElapsedMs: Long = 0L
    private var lastVaultGuardTargetPkg: String = ""

    @Volatile
    private var unlockedPackage: String = ""
    private var lastAppLockLaunchElapsedMs: Long = 0L
    private var lastAppLockTargetPkg: String = ""
    private var lastBlockLaunchElapsedMs: Long = 0L
    private var lastBlockedPackage: String = ""

    private val reusableEvent = UsageEvents.Event()

    private val pollRunnable = object : Runnable {
        override fun run() {
            monitorLoopScheduled = false
            pollForegroundAppAndCheckGuards()
            if (shouldPollForegroundApps()) {
                monitorLoopScheduled = true
                val nextDelay = if (PhoneRestrictionPrefs.isRestrictionActiveNow(this@SmartControlsService)) {
                    POLL_INTERVAL_RESTRICTED_MS
                } else {
                    POLL_INTERVAL_MS
                }
                mainHandler.postDelayed(this, nextDelay)
            }
        }
    }

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    unlockedPackage = ""
                    stopMonitorLoop()
                    updateWakeSensorRegistration()
                }
                Intent.ACTION_SCREEN_ON -> {
                    unregisterWakeSensor()
                    startMonitorLoopIfNeeded()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        _serviceRunning.value = true
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        sensorManager = getSystemService(SENSOR_SERVICE) as? SensorManager
        val linear = sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        if (linear != null) {
            wakeSensor = linear
            usingLinearAccel = true
        } else {
            wakeSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            usingLinearAccel = false
        }
        SmartScreenOffPrefs.load(this)
        FocusModePrefs.load(this)
        AppLockPrefs.load(this)
        SmartVaultPrefs.load(this)
        lastEventQueryMs = System.currentTimeMillis() - 4_000L
        if (isAnySmartControlActive(this)) {
            promoteToForeground()
            scheduleWatchdog(this, 60_000L)
        }
        registerScreenStateReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            cancelWatchdog(this)
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        SmartScreenOffPrefs.load(this)
        FocusModePrefs.load(this)
        AppLockPrefs.load(this)
        SmartVaultPrefs.load(this)

        if (!isAnySmartControlActive(this)) {
            cancelWatchdog(this)
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        promoteToForeground()
        scheduleWatchdog(this, 60_000L)
        applyCurrentConfigs()
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (isAnySmartControlActive(this)) {
            scheduleWatchdog(this, 1_000L)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        stopMonitorLoop()
        unregisterWakeSensor()
        unregisterScreenStateReceiver()
        removeOverlay()
        if (instance === this) {
            instance = null
        }
        _serviceRunning.value = false
        super.onDestroy()
    }

    fun applyCurrentConfigs() {
        if (!isAnySmartControlActive(this)) {
            PhoneRestrictionDndHelper.restoreDndIfOwned(this)
            cancelWatchdog(this)
            stopForegroundSafely()
            stopSelf()
            return
        }
        if (PhoneRestrictionPrefs.isRestrictionActiveNow(this)) {
            PhoneRestrictionDndHelper.enableRestrictionDnd(this)
        } else {
            PhoneRestrictionDndHelper.restoreDndIfOwned(this)
        }
        promoteToForeground()
        updateOverlay()
        updateWakeSensorRegistration()
        startMonitorLoopIfNeeded()
    }

    private fun promoteToForeground() {
        ensureNotificationChannel(this)
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setContentTitle("Smilesleep Guard Active")
            .setContentText("Screen Time limits & Smart Controls running in background")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setSilent(true)
            .setOngoing(true)
            .setShowWhen(false)
            .setContentIntent(openAppIntent)
            .build()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(FOREGROUND_NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(FOREGROUND_NOTIF_ID, notification)
            }
        }
    }

    private fun stopForegroundSafely() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    private fun shouldPollForegroundApps(): Boolean {
        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        if (pm != null && !pm.isInteractive) return false
        if (!SmartControlsPermissions.hasUsageStatsAccess(this)) return false
        val appLockCfg = AppLockPrefs.get(this)
        val focusCfg = FocusModePrefs.get(this)
        val tapCfg = SmartScreenOffPrefs.get(this)
        val vaultCfg = SmartVaultPrefs.get(this)
        return appLockCfg.isReadyToLock ||
            (vaultCfg.stealthGuardEnabled && vaultCfg.hiddenAppPackages.isNotEmpty()) ||
            (focusCfg.isEffectivelyActive() && focusCfg.showWarningOverlay) ||
            (tapCfg.enabled && tapCfg.smartVideoProtection) ||
            PhoneRestrictionPrefs.hasAnyTriggerConfigured(this) ||
            com.example.screentime.ScreenTimeRepository.hasAnyLimitConfigured(this)
    }

    private fun startMonitorLoopIfNeeded() {
        if (!monitorLoopScheduled && shouldPollForegroundApps()) {
            monitorLoopScheduled = true
            mainHandler.post(pollRunnable)
        }
    }

    private fun stopMonitorLoop() {
        monitorLoopScheduled = false
        mainHandler.removeCallbacks(pollRunnable)
    }

    private fun pollForegroundAppAndCheckGuards() {
        val usm = getSystemService(USAGE_STATS_SERVICE) as? UsageStatsManager ?: return
        val now = System.currentTimeMillis()
        val windowStart = if (lastObservedForegroundPkg.isBlank()) {
            now - 60_000L
        } else {
            (lastEventQueryMs - 600L).coerceAtLeast(now - 10_000L)
        }

        val events = runCatching { usm.queryEvents(windowStart, now) }.getOrNull() ?: return
        var latestResumedPkg = ""
        while (events.hasNextEvent()) {
            events.getNextEvent(reusableEvent)
            val isResumed = reusableEvent.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                    @Suppress("DEPRECATION")
                    reusableEvent.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
            if (isResumed) {
                val pkg = reusableEvent.packageName.orEmpty()
                if (pkg.isNotBlank() && pkg != "android" && pkg != "com.android.systemui") {
                    latestResumedPkg = pkg
                }
            }
        }
        lastEventQueryMs = now

        if (latestResumedPkg.isNotBlank()) {
            lastObservedForegroundPkg = latestResumedPkg
        }

        val rawPkg = lastObservedForegroundPkg
        if (rawPkg.isBlank()) return
        activeForegroundPackage = rawPkg.lowercase(Locale.US)

        if (rawPkg == packageName) return

        if (isLauncherPackage(rawPkg)) {
            lastBlockedPackage = ""
        }

        // Reset unlocked session if user switched to another app or the launcher
        if (unlockedPackage.isNotEmpty() && rawPkg != unlockedPackage) {
            if (isLauncherPackage(rawPkg) || rawPkg != unlockedPackage) {
                unlockedPackage = ""
            }
        }

        // -1) Phone Restriction Mode (schedule, 15-min prayer auto-lock, or manual session)
        if (PhoneRestrictionPrefs.isRestrictionActiveNow(this, now)) {
            PhoneRestrictionDndHelper.enableRestrictionDnd(this)
            val lowerPkg = rawPkg.lowercase(Locale.US)
            val allowedDuringRestriction = isAllowedDuringPhoneRestriction(lowerPkg)
            if (!allowedDuringRestriction) {
                val nowElapsed = SystemClock.elapsedRealtime()
                if ((nowElapsed - lastRestrictionLaunchElapsedMs) >= 420L) {
                    lastRestrictionLaunchElapsedMs = nowElapsed
                    PhoneRestrictionActivity.launch(this)
                    return
                }
            }
        } else {
            PhoneRestrictionDndHelper.restoreDndIfOwned(this)
        }

        // 0) Hidden Vault App stealth guard (blocks opening vaulted apps outside Smart Files Hider)
        val vaultCfg = SmartVaultPrefs.get(this)
        if (vaultCfg.stealthGuardEnabled && rawPkg in vaultCfg.hiddenAppPackages && rawPkg != unlockedPackage) {
            val nowElapsed = SystemClock.elapsedRealtime()
            val isSameRecentVault = rawPkg == lastVaultGuardTargetPkg &&
                (nowElapsed - lastVaultGuardLaunchElapsedMs) < 550L
            if (!isSameRecentVault) {
                lastVaultGuardTargetPkg = rawPkg
                lastVaultGuardLaunchElapsedMs = nowElapsed
                val guardIntent = Intent(this, SmartVaultHiddenGuardActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                    putExtra(SmartVaultHiddenGuardActivity.EXTRA_TARGET_PACKAGE, rawPkg)
                }
                runCatching { startActivity(guardIntent) }
                return
            }
        }

        // 1) App Lock enforcement (supports Phone Settings com.android.settings too)
        val lockCfg = AppLockPrefs.get(this)
        if (lockCfg.isReadyToLock && rawPkg in lockCfg.lockedPackages && rawPkg != unlockedPackage) {
            val nowElapsed = SystemClock.elapsedRealtime()
            val isSameRecentLock = rawPkg == lastAppLockTargetPkg &&
                (nowElapsed - lastAppLockLaunchElapsedMs) < 450L
            if (!isSameRecentLock) {
                lastAppLockTargetPkg = rawPkg
                lastAppLockLaunchElapsedMs = nowElapsed
                val lockIntent = Intent(this, AppLockActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                    putExtra(AppLockActivity.EXTRA_TARGET_PACKAGE, rawPkg)
                }
                runCatching { startActivity(lockIntent) }
                return
            }
        }

        // 2) Focus Mode enforcement
        val focusCfg = FocusModePrefs.get(this)
        if (focusCfg.showWarningOverlay && focusCfg.shouldBlockPackage(this, rawPkg)) {
            val nowElapsed = SystemClock.elapsedRealtime()
            val isSameRecent = rawPkg == lastBlockedPackage &&
                (nowElapsed - lastBlockLaunchElapsedMs) < 800L
            if (!isSameRecent) {
                lastBlockedPackage = rawPkg
                lastBlockLaunchElapsedMs = nowElapsed
                val appLabel = runCatching {
                    val appInfo = packageManager.getApplicationInfo(rawPkg, 0)
                    packageManager.getApplicationLabel(appInfo).toString()
                }.getOrDefault(rawPkg)
                val blockIntent = Intent(this, FocusBlockActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(FocusBlockActivity.EXTRA_BLOCKED_APP_NAME, appLabel)
                }
                runCatching { startActivity(blockIntent) }
                return
            }
        }

        // 3) Per-app Screen Time Limit enforcement
        val exceeded = com.example.screentime.ScreenTimeRepository.checkIfPackageExceededLimit(this, rawPkg)
        if (exceeded != null) {
            val nowElapsed = SystemClock.elapsedRealtime()
            val isSameRecent = rawPkg == lastBlockedPackage &&
                (nowElapsed - lastBlockLaunchElapsedMs) < 1_500L
            if (!isSameRecent) {
                lastBlockedPackage = rawPkg
                lastBlockLaunchElapsedMs = nowElapsed
                val appLabel = com.example.screentime.ScreenTimeRepository.resolveAppName(this, rawPkg)
                com.example.screentime.ScreenTimeLimitActivity.launch(
                    context = this,
                    packageName = rawPkg,
                    appName = appLabel,
                    limitMinutes = exceeded.first,
                    usedMillis = exceeded.second,
                )
            }
        }
    }

    private fun isAllowedDuringPhoneRestriction(lowerPkg: String): Boolean {
        if (lowerPkg == packageName.lowercase(Locale.US)) return true
        // Explicit Dialer, Phone, Telecom, Camera, SMS / MMS, and Talking-SMS speech helpers ONLY
        return lowerPkg.contains("dialer") ||
            lowerPkg.contains("telecom") ||
            lowerPkg.contains("incallui") ||
            lowerPkg == "com.android.phone" ||
            lowerPkg == "com.google.android.dialer" ||
            lowerPkg == "com.samsung.android.dialer" ||
            lowerPkg == "com.oplus.dialer" ||
            lowerPkg == "com.coloros.dialer" ||
            lowerPkg.contains("camera") ||
            lowerPkg.contains("mms") ||
            lowerPkg.contains("messaging") ||
            lowerPkg.contains("sms") ||
            lowerPkg == "com.google.android.apps.messaging" ||
            lowerPkg == "com.samsung.android.messaging" ||
            lowerPkg.contains("tts") ||
            lowerPkg.contains("speechservices") ||
            lowerPkg.contains("googlequicksearchbox") ||
            lowerPkg.contains("permissioncontroller") ||
            lowerPkg.contains("emergency")
    }

    private fun isLauncherPackage(pkg: String): Boolean = runCatching {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        val resolved = packageManager.resolveActivity(homeIntent, 0)
        resolved?.activityInfo?.packageName == pkg
    }.getOrDefault(false)

    private fun registerScreenStateReceiver() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(screenStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(screenStateReceiver, filter)
            }
            screenReceiverRegistered = true
        }
    }

    private fun unregisterScreenStateReceiver() {
        if (!screenReceiverRegistered) return
        runCatching { unregisterReceiver(screenStateReceiver) }
        screenReceiverRegistered = false
    }

    private fun acquireScreenOffWakeLockIfNeeded() {
        val pm = getSystemService(POWER_SERVICE) as? PowerManager ?: return
        if (screenOffWakeLock?.isHeld == true) return
        runCatching {
            val wl = screenOffWakeLock ?: pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "smilesleep:knock_sensor_guard",
            ).apply {
                setReferenceCounted(false)
                screenOffWakeLock = this
            }
            wl.acquire(60 * 60 * 1000L) // Safe 1-hour cap renewed on next screen-off
        }
    }

    private fun releaseScreenOffWakeLock() {
        runCatching {
            if (screenOffWakeLock?.isHeld == true) {
                screenOffWakeLock?.release()
            }
        }
    }

    private fun updateWakeSensorRegistration() {
        val cfg = SmartScreenOffPrefs.get(this)
        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        val isInteractive = pm?.isInteractive ?: true
        if (cfg.doubleTapTurnOnEnabled && !isInteractive && wakeSensor != null) {
            acquireScreenOffWakeLockIfNeeded()
            if (!sensorRegistered) {
                lastKnockElapsedMs = 0L
                gravityInitialized = false
                sensorRegistered = runCatching {
                    sensorManager?.registerListener(
                        this,
                        wakeSensor,
                        SensorManager.SENSOR_DELAY_GAME,
                        0, // Zero batching latency so taps wake immediately
                    ) == true
                }.getOrDefault(false)
            }
        } else {
            unregisterWakeSensor()
        }
    }

    private fun unregisterWakeSensor() {
        releaseScreenOffWakeLock()
        if (!sensorRegistered) return
        runCatching { sensorManager?.unregisterListener(this) }
        sensorRegistered = false
        lastKnockElapsedMs = 0L
        gravityInitialized = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        val cfg = SmartScreenOffPrefs.get(this)
        if (!cfg.doubleTapTurnOnEnabled) {
            unregisterWakeSensor()
            return
        }
        val rawX = event.values.getOrNull(0) ?: return
        val rawY = event.values.getOrNull(1) ?: return
        val rawZ = event.values.getOrNull(2) ?: return

        val lx: Float
        val ly: Float
        val lz: Float
        if (usingLinearAccel && event.sensor?.type == Sensor.TYPE_LINEAR_ACCELERATION) {
            lx = rawX
            ly = rawY
            lz = rawZ
        } else if (event.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            if (!gravityInitialized) {
                gravityEst[0] = rawX
                gravityEst[1] = rawY
                gravityEst[2] = rawZ
                gravityInitialized = true
                return
            }
            val alpha = 0.82f
            gravityEst[0] = alpha * gravityEst[0] + (1f - alpha) * rawX
            gravityEst[1] = alpha * gravityEst[1] + (1f - alpha) * rawY
            gravityEst[2] = alpha * gravityEst[2] + (1f - alpha) * rawZ
            lx = rawX - gravityEst[0]
            ly = rawY - gravityEst[1]
            lz = rawZ - gravityEst[2]
        } else {
            return
        }

        // Emphasize crisp Z-axis screen knocks alongside overall linear impulse magnitude
        val mag = sqrt((lx * lx + ly * ly + lz * lz * 1.4f).toDouble()).toFloat()
        val knockThreshold = when (cfg.wakeSensitivity) {
            1 -> 1.15f // Gentle screen tap
            3 -> 2.85f // Firm double-knock
            else -> 1.85f // Balanced
        }
        if (mag < knockThreshold) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastWakeElapsedMs < 1_200L) return

        val gap = now - lastKnockElapsedMs
        if (gap in 90L..900L) {
            lastKnockElapsedMs = 0L
            lastWakeElapsedMs = now
            wakeScreen()
        } else if (gap > 900L || lastKnockElapsedMs == 0L) {
            lastKnockElapsedMs = now
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    @Suppress("DEPRECATION")
    private fun wakeScreen(force: Boolean = false) {
        val pm = getSystemService(POWER_SERVICE) as? PowerManager ?: return
        if (!force && pm.isInteractive) return
        runCatching {
            val wl = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
                "smilesleep:double_tap_wake",
            )
            wl.acquire(2_400L)
        }
    }

    private fun updateOverlay() {
        mainHandler.post {
            val cfg = SmartScreenOffPrefs.get(this)
            if (!cfg.enabled || !SmartControlsPermissions.hasOverlayPermission(this)) {
                removeOverlay()
                return@post
            }
            if (windowManager == null) {
                windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
            }
            val wm = windowManager ?: return@post
            removeOverlay()

            val dm = resources.displayMetrics
            fun dp(value: Int): Int = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value.toFloat(),
                dm,
            ).toInt()

            val statusBarHeightPx: Int = run {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val insets = runCatching {
                        wm.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
                            android.view.WindowInsets.Type.statusBars() or
                                android.view.WindowInsets.Type.displayCutout(),
                        )
                    }.getOrNull()
                    if (insets != null && insets.top > 0) {
                        insets.top
                    } else {
                        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
                        if (resId > 0) resources.getDimensionPixelSize(resId) else dp(32)
                    }
                } else {
                    val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
                    if (resId > 0) resources.getDimensionPixelSize(resId) else dp(28)
                }
            }

            val screenWpx: Int
            val screenHpx: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bounds = wm.currentWindowMetrics.bounds
                screenWpx = bounds.width().coerceAtLeast(dm.widthPixels)
                screenHpx = bounds.height().coerceAtLeast(dm.heightPixels)
            } else {
                screenWpx = dm.widthPixels
                screenHpx = dm.heightPixels
            }

            val sizePx = dp(cfg.zoneSizeDp)
            val widthPx: Int
            val heightPx: Int
            val gravity: Int
            val xOffset: Int
            val yOffset: Int

            when (cfg.zonePosition) {
                TapZonePosition.TOP_STRIP -> {
                    widthPx = dp((cfg.zoneSizeDp * 3.0f).toInt().coerceIn(120, 260))
                    heightPx = dp(44.coerceAtLeast(cfg.zoneSizeDp))
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    xOffset = 0
                    // Sit cleanly below the Android status bar & display cutout so touches always register!
                    yOffset = statusBarHeightPx + dp(6)
                }
                TapZonePosition.RIGHT_EDGE -> {
                    widthPx = dp(38.coerceAtLeast(cfg.zoneSizeDp / 2))
                    heightPx = dp((cfg.zoneSizeDp * 2.6f).toInt().coerceIn(110, 240))
                    gravity = Gravity.END or Gravity.CENTER_VERTICAL
                    xOffset = 0
                    yOffset = 0
                }
                TapZonePosition.LEFT_EDGE -> {
                    widthPx = dp(38.coerceAtLeast(cfg.zoneSizeDp / 2))
                    heightPx = dp((cfg.zoneSizeDp * 2.6f).toInt().coerceIn(110, 240))
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    xOffset = 0
                    yOffset = 0
                }
                TapZonePosition.BOTTOM_RIGHT -> {
                    widthPx = sizePx
                    heightPx = sizePx
                    gravity = Gravity.BOTTOM or Gravity.END
                    xOffset = dp(10)
                    yOffset = dp(84)
                }
                TapZonePosition.BOTTOM_LEFT -> {
                    widthPx = sizePx
                    heightPx = sizePx
                    gravity = Gravity.BOTTOM or Gravity.START
                    xOffset = dp(10)
                    yOffset = dp(84)
                }
                TapZonePosition.CUSTOM -> {
                    widthPx = dp(cfg.customWidthDp.coerceIn(40, 220))
                    heightPx = dp(cfg.customHeightDp.coerceIn(36, 180))
                    gravity = Gravity.TOP or Gravity.START
                    val safeTopPx = statusBarHeightPx + dp(6)
                    val maxLeft = (screenWpx - widthPx).coerceAtLeast(0)
                    val spanY = ((screenHpx - heightPx) - safeTopPx).coerceAtLeast(1)
                    xOffset = (cfg.customXFraction.coerceIn(0f, 1f) * maxLeft).toInt().coerceIn(0, maxLeft)
                    yOffset = (safeTopPx + cfg.customYFraction.coerceIn(0f, 1f) * spanY)
                        .toInt()
                        .coerceIn(safeTopPx, (screenHpx - heightPx).coerceAtLeast(safeTopPx))
                }
            }

            val view = View(this).apply {
                contentDescription = "Double-tap quick screen off zone"
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(16).toFloat()
                    if (cfg.showZoneOutline) {
                        setColor(Color.argb(30, 255, 255, 255))
                        setStroke(dp(1).coerceAtLeast(1), Color.argb(110, 255, 255, 255))
                    } else {
                        setColor(Color.TRANSPARENT)
                    }
                }
                isClickable = true
                setOnTouchListener { v, ev ->
                    if (ev.action == MotionEvent.ACTION_DOWN) {
                        val now = SystemClock.elapsedRealtime()
                        val elapsed = now - lastTapElapsedMs
                        if (elapsed in 60L..cfg.doubleTapWindowMs.toLong()) {
                            lastTapElapsedMs = 0L
                            singleTapPassThroughRunnable?.let { mainHandler.removeCallbacks(it) }
                            singleTapPassThroughRunnable = null
                            if (cfg.hapticFeedback) {
                                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            attemptLockScreen(showVideoPausedToast = true)
                        } else {
                            lastTapElapsedMs = now
                            singleTapPassThroughRunnable?.let { mainHandler.removeCallbacks(it) }
                            val pendingRunnable = Runnable {
                                enableTemporaryPassThrough()
                            }
                            singleTapPassThroughRunnable = pendingRunnable
                            mainHandler.postDelayed(pendingRunnable, cfg.doubleTapWindowMs.toLong() + 40L)
                        }
                    } else if (ev.action == MotionEvent.ACTION_UP) {
                        v.performClick()
                    }
                    true
                }
            }

            val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val params = WindowManager.LayoutParams(
                widthPx,
                heightPx,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT,
            ).apply {
                this.gravity = gravity
                this.x = xOffset
                this.y = yOffset
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

            runCatching {
                wm.addView(view, params)
                overlayView = view
                overlayLayoutParams = params
            }
        }
    }

    private fun enableTemporaryPassThrough() {
        val wm = windowManager ?: return
        val view = overlayView ?: return
        val params = overlayLayoutParams ?: return
        if ((params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0) return

        params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        view.alpha = 0.22f
        runCatching { wm.updateViewLayout(view, params) }

        if (!passThroughHintShown) {
            passThroughHintShown = true
            Toast.makeText(this, "Tap-through active for 2s", Toast.LENGTH_SHORT).show()
        }

        restoreTouchRunnable?.let { mainHandler.removeCallbacks(it) }
        val restore = Runnable {
            val activeView = overlayView ?: return@Runnable
            val activeParams = overlayLayoutParams ?: return@Runnable
            activeParams.flags = activeParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            activeView.alpha = 1f
            runCatching { windowManager?.updateViewLayout(activeView, activeParams) }
        }
        restoreTouchRunnable = restore
        mainHandler.postDelayed(restore, 2_000L)
    }

    private fun removeOverlay() {
        singleTapPassThroughRunnable?.let { mainHandler.removeCallbacks(it) }
        singleTapPassThroughRunnable = null
        restoreTouchRunnable?.let { mainHandler.removeCallbacks(it) }
        restoreTouchRunnable = null
        val current = overlayView ?: return
        runCatching { windowManager?.removeView(current) }
        overlayView = null
        overlayLayoutParams = null
    }

    private fun isVideoPlaybackLikelyActive(): Boolean {
        val pkg = activeForegroundPackage
        val knownVideoApp = VIDEO_PACKAGE_KEYWORDS.any { pkg.contains(it) }
        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
        val audioPlaying = runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)
        if (knownVideoApp) return true
        val mediaSocialApp = SOCIAL_MEDIA_KEYWORDS.any { pkg.contains(it) }
        return mediaSocialApp && audioPlaying
    }

    fun attemptLockScreen(showVideoPausedToast: Boolean = false, bypassVideoCheck: Boolean = false): Boolean {
        val cfg = SmartScreenOffPrefs.get(this)
        if (!bypassVideoCheck && cfg.smartVideoProtection && isVideoPlaybackLikelyActive()) {
            if (showVideoPausedToast) {
                mainHandler.post {
                    Toast.makeText(
                        this,
                        "Screen off paused while watching video",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            return false
        }
        return if (SmartControlsPermissions.isDeviceAdminActive(this)) {
            val dpm = getSystemService(DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            runCatching {
                dpm?.lockNow()
                true
            }.getOrDefault(false)
        } else {
            mainHandler.post {
                Toast.makeText(
                    this,
                    "Enable Device Admin Screen Lock inside Double-Tap settings.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            false
        }
    }

    companion object {
        private const val ACTION_SYNC = "com.example.smartcontrols.ACTION_SYNC"
        private const val ACTION_STOP = "com.example.smartcontrols.ACTION_STOP"
        private const val CHANNEL_ID = "smilesleep_smart_controls_guard"
        private const val FOREGROUND_NOTIF_ID = 9502
        private const val WATCHDOG_REQUEST_CODE = 9503
        private const val POLL_INTERVAL_MS = 280L
        private const val POLL_INTERVAL_RESTRICTED_MS = 160L

        @Volatile
        private var instance: SmartControlsService? = null

        private val _serviceRunning = MutableStateFlow(false)
        val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

        private val VIDEO_PACKAGE_KEYWORDS = listOf(
            "youtube", "netflix", "tiktok", "musically", "trill",
            "vlc", "mxtech", "twitch", "primevideo", "amazon.avod",
            "disney", "bilibili", "dailymotion", "vimeo", "hulu",
            "plex", "kodi", "videoplayer", "gallery", "photos",
        )

        private val SOCIAL_MEDIA_KEYWORDS = listOf(
            "instagram", "facebook", "twitter", "reddit",
            "snapchat", "chrome", "firefox", "edge",
        )

        private fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val ch = NotificationChannel(
                        CHANNEL_ID,
                        "Screen Time & Smart Guard",
                        NotificationManager.IMPORTANCE_MIN,
                    ).apply {
                        setShowBadge(false)
                        enableVibration(false)
                        enableLights(false)
                        setSound(null, null)
                    }
                    nm.createNotificationChannel(ch)
                }
            }
        }

        fun scheduleWatchdog(context: Context, delayMs: Long = 60_000L) {
            val appCtx = context.applicationContext
            val am = appCtx.getSystemService(ALARM_SERVICE) as? AlarmManager ?: return
            val pi = PendingIntent.getBroadcast(
                appCtx,
                WATCHDOG_REQUEST_CODE,
                Intent(appCtx, SmartControlsWatchdogReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val triggerAt = SystemClock.elapsedRealtime() + delayMs.coerceAtLeast(1_000L)
            runCatching {
                am.set(AlarmManager.ELAPSED_REALTIME, triggerAt, pi)
            }
        }

        fun cancelWatchdog(context: Context) {
            val appCtx = context.applicationContext
            val am = appCtx.getSystemService(ALARM_SERVICE) as? AlarmManager ?: return
            val pi = PendingIntent.getBroadcast(
                appCtx,
                WATCHDOG_REQUEST_CODE,
                Intent(appCtx, SmartControlsWatchdogReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            runCatching { am.cancel(pi) }
        }

        fun isAnySmartControlActive(context: Context): Boolean {
            val appLock = AppLockPrefs.get(context).isReadyToLock
            val vault = SmartVaultPrefs.get(context).let { it.stealthGuardEnabled && it.hiddenAppPackages.isNotEmpty() }
            val focus = FocusModePrefs.get(context).isEffectivelyActive()
            val tap = SmartScreenOffPrefs.get(context)
            val restrict = PhoneRestrictionPrefs.hasAnyTriggerConfigured(context)
            val screenTimeLimits = com.example.screentime.ScreenTimeRepository.hasAnyLimitConfigured(context)
            return appLock || vault || focus || tap.enabled || tap.doubleTapTurnOnEnabled || restrict || screenTimeLimits
        }

        fun syncFromPrefs(context: Context) {
            val appCtx = context.applicationContext
            val active = isAnySmartControlActive(appCtx)
            if (active) {
                scheduleWatchdog(appCtx, 60_000L)
                val running = instance
                if (running != null) {
                    running.applyCurrentConfigs()
                } else {
                    val intent = Intent(appCtx, SmartControlsService::class.java).setAction(ACTION_SYNC)
                    runCatching { ContextCompat.startForegroundService(appCtx, intent) }
                }
            } else {
                cancelWatchdog(appCtx)
                if (instance != null || _serviceRunning.value) {
                    runCatching {
                        appCtx.startService(
                            Intent(appCtx, SmartControlsService::class.java).setAction(ACTION_STOP),
                        )
                    }
                }
            }
        }

        fun refreshOverlayFromPrefs() {
            instance?.updateOverlay()
        }

        fun refreshWakeSensorFromPrefs() {
            instance?.updateWakeSensorRegistration()
        }

        fun markAppUnlocked(pkg: String) {
            instance?.unlockedPackage = pkg
        }

        fun triggerTestLock(context: Context): Boolean {
            val svc = instance
            if (svc != null) {
                return svc.attemptLockScreen(showVideoPausedToast = false, bypassVideoCheck = true)
            }
            if (SmartControlsPermissions.isDeviceAdminActive(context)) {
                val dpm = context.getSystemService(DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                return runCatching {
                    dpm?.lockNow()
                    true
                }.getOrDefault(false)
            }
            return false
        }

        fun triggerTestWakeAfterDelay(context: Context, delayMs: Long = 3_000L): Boolean {
            val locked = triggerTestLock(context)
            if (locked) {
                Handler(Looper.getMainLooper()).postDelayed({
                    val svc = instance
                    if (svc != null) {
                        svc.wakeScreen(force = true)
                    } else {
                        val pm = context.getSystemService(POWER_SERVICE) as? PowerManager
                        @Suppress("DEPRECATION")
                        runCatching {
                            pm?.newWakeLock(
                                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                                    PowerManager.ON_AFTER_RELEASE,
                                "smilesleep:double_tap_wake_test",
                            )?.acquire(2_400L)
                        }
                    }
                }, delayMs.coerceIn(1_000L, 10_000L))
            }
            return locked
        }
    }
}
