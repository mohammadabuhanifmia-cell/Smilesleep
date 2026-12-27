package com.example.smartcontrols

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.sqrt

class SmartScreenOffAccessibilityService : AccessibilityService(), SensorEventListener {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var lastTapElapsedMs: Long = 0L
    private var activeForegroundPackage: String = ""
    private var lastBlockLaunchElapsedMs: Long = 0L
    private var lastBlockedPackage: String = ""
    private val mainHandler = Handler(Looper.getMainLooper())

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var screenReceiverRegistered: Boolean = false
    private var sensorRegistered: Boolean = false
    private var lastKnockElapsedMs: Long = 0L
    private var lastWakeElapsedMs: Long = 0L
    private var lastAccelMagnitude: Float = -1f
    @Volatile
    private var unlockedPackage: String = ""
    private var lastAppLockLaunchElapsedMs: Long = 0L
    private var lastAppLockTargetPkg: String = ""

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    unlockedPackage = ""
                    updateWakeSensorRegistration()
                }
                Intent.ACTION_SCREEN_ON -> unregisterWakeSensor()
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _serviceRunning.value = true
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        sensorManager = getSystemService(SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        SmartScreenOffPrefs.load(this)
        FocusModePrefs.load(this)
        AppLockPrefs.load(this)
        registerScreenStateReceiver()
        updateOverlay()
        updateWakeSensorRegistration()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val rawPkg = event.packageName?.toString().orEmpty()
            val pkg = rawPkg.lowercase(Locale.US)
            if (pkg.isNotBlank() && pkg != "android" && pkg != "com.android.systemui") {
                activeForegroundPackage = pkg
            }
            if (rawPkg.isNotBlank() && rawPkg != packageName) {
                // Reset unlocked session when user leaves to launcher or another app
                if (rawPkg != "android" && rawPkg != "com.android.systemui" && rawPkg != unlockedPackage) {
                    val isLauncher = isLauncherPackage(rawPkg)
                    if (isLauncher || unlockedPackage.isNotEmpty()) {
                        unlockedPackage = ""
                    }
                }

                // Zero-delay App Lock check (supports Phone Settings com.android.settings too)
                val lockCfg = AppLockPrefs.get(this)
                if (lockCfg.isReadyToLock && rawPkg in lockCfg.lockedPackages && rawPkg != unlockedPackage) {
                    val nowLock = SystemClock.elapsedRealtime()
                    val isSameRecentLock = rawPkg == lastAppLockTargetPkg && (nowLock - lastAppLockLaunchElapsedMs) < 350L
                    if (!isSameRecentLock) {
                        lastAppLockTargetPkg = rawPkg
                        lastAppLockLaunchElapsedMs = nowLock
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

                val focusCfg = FocusModePrefs.get(this)
                if (focusCfg.showWarningOverlay && focusCfg.shouldBlockPackage(this, rawPkg)) {
                    val now = SystemClock.elapsedRealtime()
                    val isSameRecent = rawPkg == lastBlockedPackage && (now - lastBlockLaunchElapsedMs) < 700L
                    if (!isSameRecent) {
                        lastBlockedPackage = rawPkg
                        lastBlockLaunchElapsedMs = now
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
                    }
                }
            }
        }
    }

    private fun isLauncherPackage(pkg: String): Boolean = runCatching {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        val resolved = packageManager.resolveActivity(homeIntent, 0)
        resolved?.activityInfo?.packageName == pkg
    }.getOrDefault(false)

    override fun onInterrupt() {
        // No-op: service only reacts to explicit double-taps on its own quick-lock overlay and Focus Mode rules.
    }

    override fun onDestroy() {
        unregisterWakeSensor()
        unregisterScreenStateReceiver()
        removeOverlay()
        if (instance === this) {
            instance = null
        }
        _serviceRunning.value = false
        super.onDestroy()
    }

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

    private fun updateWakeSensorRegistration() {
        val cfg = SmartScreenOffPrefs.get(this)
        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        val isInteractive = pm?.isInteractive ?: true
        if (cfg.doubleTapTurnOnEnabled && !isInteractive && accelerometer != null) {
            if (!sensorRegistered) {
                lastKnockElapsedMs = 0L
                lastAccelMagnitude = -1f
                sensorRegistered = runCatching {
                    sensorManager?.registerListener(
                        this,
                        accelerometer,
                        SensorManager.SENSOR_DELAY_FASTEST,
                    ) == true
                }.getOrDefault(false)
            }
        } else {
            unregisterWakeSensor()
        }
    }

    private fun unregisterWakeSensor() {
        if (!sensorRegistered) return
        runCatching { sensorManager?.unregisterListener(this) }
        sensorRegistered = false
        lastKnockElapsedMs = 0L
        lastAccelMagnitude = -1f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val cfg = SmartScreenOffPrefs.get(this)
        if (!cfg.doubleTapTurnOnEnabled) {
            unregisterWakeSensor()
            return
        }
        val x = event.values.getOrNull(0) ?: return
        val y = event.values.getOrNull(1) ?: return
        val z = event.values.getOrNull(2) ?: return
        val mag = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        if (lastAccelMagnitude < 0f) {
            lastAccelMagnitude = mag
            return
        }
        val delta = kotlin.math.abs(mag - lastAccelMagnitude)
        lastAccelMagnitude = mag

        // Calibrated thresholds: 1=Gentle, 2=Balanced, 3=Firm
        val knockThreshold = when (cfg.wakeSensitivity) {
            1 -> 2.2f
            3 -> 5.2f
            else -> 3.4f
        }
        if (delta < knockThreshold) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastWakeElapsedMs < 1_200L) return

        val gap = now - lastKnockElapsedMs
        if (gap in 80L..800L) {
            lastKnockElapsedMs = 0L
            lastWakeElapsedMs = now
            wakeScreen()
        } else {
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
            if (!cfg.enabled) {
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

            val sizePx = dp(cfg.zoneSizeDp)
            val widthPx: Int
            val heightPx: Int
            val gravity: Int
            val xOffset: Int
            val yOffset: Int

            when (cfg.zonePosition) {
                TapZonePosition.TOP_STRIP -> {
                    widthPx = dp((cfg.zoneSizeDp * 2.8f).toInt().coerceIn(110, 240))
                    heightPx = dp(34.coerceAtLeast(cfg.zoneSizeDp / 2))
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    xOffset = 0
                    yOffset = dp(4)
                }
                TapZonePosition.RIGHT_EDGE -> {
                    widthPx = dp(30.coerceAtLeast(cfg.zoneSizeDp / 2))
                    heightPx = dp((cfg.zoneSizeDp * 2.6f).toInt().coerceIn(110, 240))
                    gravity = Gravity.END or Gravity.CENTER_VERTICAL
                    xOffset = 0
                    yOffset = 0
                }
                TapZonePosition.LEFT_EDGE -> {
                    widthPx = dp(30.coerceAtLeast(cfg.zoneSizeDp / 2))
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
            }

            val view = View(this).apply {
                contentDescription = "Double-tap quick screen off zone"
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(16).toFloat()
                    if (cfg.showZoneOutline) {
                        setColor(Color.argb(26, 255, 255, 255))
                        setStroke(dp(1).coerceAtLeast(1), Color.argb(95, 255, 255, 255))
                    } else {
                        setColor(Color.TRANSPARENT)
                    }
                }
                setOnTouchListener { v, ev ->
                    if (ev.action == MotionEvent.ACTION_DOWN) {
                        val now = SystemClock.elapsedRealtime()
                        val elapsed = now - lastTapElapsedMs
                        if (elapsed in 60L..cfg.doubleTapWindowMs.toLong()) {
                            lastTapElapsedMs = 0L
                            if (cfg.hapticFeedback) {
                                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            attemptLockScreen(showVideoPausedToast = true)
                        } else {
                            lastTapElapsedMs = now
                        }
                    }
                    // Consume only down taps inside the slim quick-lock zone itself
                    true
                }
            }

            val params = WindowManager.LayoutParams(
                widthPx,
                heightPx,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT,
            ).apply {
                this.gravity = gravity
                this.x = xOffset
                this.y = yOffset
            }

            runCatching {
                wm.addView(view, params)
                overlayView = view
            }
        }
    }

    private fun removeOverlay() {
        val current = overlayView ?: return
        runCatching { windowManager?.removeView(current) }
        overlayView = null
    }

    fun isVideoPlaybackLikelyActive(): Boolean {
        val pkg = activeForegroundPackage
        val knownVideoApp = VIDEO_PACKAGE_KEYWORDS.any { pkg.contains(it) }
        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
        val audioPlaying = runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)
        // Pause screen-off when inside a known video app (even if paused while double-tapping to like)
        // or if foreground is a browser/social app with active audio playback.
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
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            mainHandler.post {
                Toast.makeText(
                    this,
                    "Double-tap screen lock requires Android 9 or newer",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            false
        }
    }

    companion object {
        @Volatile
        private var instance: SmartScreenOffAccessibilityService? = null

        private val _serviceRunning = MutableStateFlow(false)
        val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

        private val VIDEO_PACKAGE_KEYWORDS = listOf(
            "youtube",
            "netflix",
            "tiktok",
            "musically",
            "trill",
            "vlc",
            "mxtech",
            "twitch",
            "primevideo",
            "amazon.avod",
            "disney",
            "bilibili",
            "dailymotion",
            "vimeo",
            "hulu",
            "plex",
            "kodi",
            "videoplayer",
            "gallery",
            "photos",
        )

        private val SOCIAL_MEDIA_KEYWORDS = listOf(
            "instagram",
            "facebook",
            "twitter",
            "reddit",
            "snapchat",
            "chrome",
            "firefox",
            "edge",
        )

        fun isEnabledInSystemSettings(context: Context): Boolean {
            if (_serviceRunning.value && instance != null) return true
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            val enabledList = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .orEmpty()
            val targetPackage = context.packageName
            val targetClass = SmartScreenOffAccessibilityService::class.java.name
            if (enabledList.any { info ->
                    val si = info.resolveInfo?.serviceInfo
                    si != null && si.packageName == targetPackage && si.name == targetClass
                }
            ) {
                return true
            }
            val expectedFlat = ComponentName(context, SmartScreenOffAccessibilityService::class.java).flattenToString()
            val raw = runCatching {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            }.getOrNull().orEmpty()
            return raw.split(':').any { it.equals(expectedFlat, ignoreCase = true) }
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

        fun triggerTestLock(): Boolean {
            val svc = instance ?: return false
            return svc.attemptLockScreen(showVideoPausedToast = false, bypassVideoCheck = true)
        }

        fun triggerTestWakeAfterDelay(delayMs: Long = 3_000L): Boolean {
            val svc = instance ?: return false
            val locked = svc.attemptLockScreen(showVideoPausedToast = false, bypassVideoCheck = true)
            if (locked) {
                svc.mainHandler.postDelayed({
                    svc.wakeScreen(force = true)
                }, delayMs.coerceIn(1_000L, 10_000L))
            }
            return locked
        }
    }
}
