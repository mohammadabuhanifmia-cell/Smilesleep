package com.example.smartcontrols

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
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

class SmartScreenOffAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var lastTapElapsedMs: Long = 0L
    private var activeForegroundPackage: String = ""
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _serviceRunning.value = true
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        SmartScreenOffPrefs.load(this)
        updateOverlay()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString().orEmpty().lowercase(Locale.US)
            if (pkg.isNotBlank() && pkg != "android" && pkg != "com.android.systemui") {
                activeForegroundPackage = pkg
            }
        }
    }

    override fun onInterrupt() {
        // No-op: service only reacts to explicit double-taps on its own quick-lock overlay.
    }

    override fun onDestroy() {
        removeOverlay()
        if (instance === this) {
            instance = null
        }
        _serviceRunning.value = false
        super.onDestroy()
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

        fun triggerTestLock(): Boolean {
            val svc = instance ?: return false
            return svc.attemptLockScreen(showVideoPausedToast = false, bypassVideoCheck = true)
        }
    }
}
