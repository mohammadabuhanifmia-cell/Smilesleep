package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import com.example.R

@Immutable
enum class AppIconOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val aliasClassName: String,
    val isProOnly: Boolean,
    @param:DrawableRes val previewRes: Int,
    val accentHex: Long,
    val bgHex: Long,
) {
    DEFAULT(
        id = "default",
        title = "Classic",
        subtitle = "Original calm emblem",
        aliasClassName = "com.example.LauncherDefault",
        isProOnly = false,
        previewRes = R.drawable.smilesleep_logo,
        accentHex = 0xFF147CE5,
        bgHex = 0xFFFFFFFF,
    ),
    AURORA(
        id = "aurora",
        title = "Aurora",
        subtitle = "Twilight indigo & mint wave",
        aliasClassName = "com.example.LauncherAurora",
        isProOnly = true,
        previewRes = R.drawable.ic_preview_aurora,
        accentHex = 0xFF5EEAD4,
        bgHex = 0xFF141E3D,
    ),
    DAWN(
        id = "dawn",
        title = "Golden Dawn",
        subtitle = "Warm sunrise & soft clouds",
        aliasClassName = "com.example.LauncherDawn",
        isProOnly = true,
        previewRes = R.drawable.ic_preview_dawn,
        accentHex = 0xFFD97706,
        bgHex = 0xFFF5E6D3,
    ),
    ROSE(
        id = "rose",
        title = "Midnight Rose",
        subtitle = "Velvet plum & blush moon",
        aliasClassName = "com.example.LauncherRose",
        isProOnly = true,
        previewRes = R.drawable.ic_preview_rose,
        accentHex = 0xFFF9A8D4,
        bgHex = 0xFF2D1436,
    );

    companion object {
        fun byId(id: String?): AppIconOption =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * Manages Telegram-style dynamic launcher icon switching via manifest `<activity-alias>`
 * components targeting `com.example.MainActivity`.
 */
object AppIconManager {

    /**
     * Reads the currently enabled launcher icon directly from [PackageManager] so the UI
     * always matches the actual home screen state.
     */
    fun getActiveIcon(context: Context): AppIconOption {
        val pm = context.packageManager
        val pkg = context.packageName

        for (option in AppIconOption.entries) {
            val component = ComponentName(pkg, option.aliasClassName)
            val state = runCatching { pm.getComponentEnabledSetting(component) }.getOrDefault(
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            )
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return option
            }
        }
        return AppIconOption.DEFAULT
    }

    /**
     * Renders the currently active launcher icon as a rounded bitmap suitable for
     * `NotificationCompat.Builder.setLargeIcon(...)`, so notifications always reflect
     * the icon selected by the user in Settings.
     */
    fun getActiveIconBitmap(context: Context, sizePx: Int = 128): Bitmap? {
        return runCatching {
            val active = getActiveIcon(context)
            val drawable = ContextCompat.getDrawable(context, active.previewRes) ?: return null
            val raw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val rawCanvas = Canvas(raw)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(rawCanvas)

            val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rect = Rect(0, 0, sizePx, sizePx)
            val rectF = RectF(rect)
            val radius = sizePx * 0.24f
            canvas.drawRoundRect(rectF, radius, radius, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(raw, rect, rect, paint)
            raw.recycle()
            output
        }.getOrNull()
    }

    /**
     * Switches the active launcher icon safely:
     * 1. Enables the NEW alias first so the app always has an active launcher entry.
     * 2. Disables all other aliases afterward with `DONT_KILL_APP`.
     */
    fun switchIcon(context: Context, target: AppIconOption): Boolean {
        val pm = context.packageManager
        val pkg = context.packageName
        val current = getActiveIcon(context)
        if (current == target) return true

        return runCatching {
            val targetComp = ComponentName(pkg, target.aliasClassName)
            pm.setComponentEnabledSetting(
                targetComp,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )

            AppIconOption.entries
                .filter { it != target }
                .forEach { other ->
                    val otherComp = ComponentName(pkg, other.aliasClassName)
                    val desiredState = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    val currentState = pm.getComponentEnabledSetting(otherComp)
                    if (currentState != desiredState) {
                        pm.setComponentEnabledSetting(
                            otherComp,
                            desiredState,
                            PackageManager.DONT_KILL_APP,
                        )
                    }
                }
            true
        }.getOrDefault(false)
    }

    /**
     * Reverts a Pro icon back to [AppIconOption.DEFAULT] only when Pro verification is
     * completely settled (signed in, online, not loading) and Pro is inactive.
     * Never resets while offline or while billing/entitlement status is still loading.
     */
    fun revertIfProExpired(
        context: Context,
        isSignedIn: Boolean,
        isOnline: Boolean,
        isEntitlementLoading: Boolean,
        isProActive: Boolean,
    ): Boolean {
        if (!isSignedIn || !isOnline || isEntitlementLoading || isProActive) return false
        val active = getActiveIcon(context)
        if (!active.isProOnly) return false
        return switchIcon(context, AppIconOption.DEFAULT)
    }
}
