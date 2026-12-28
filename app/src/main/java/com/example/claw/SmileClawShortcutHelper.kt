package com.example.claw

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface PinShortcutResult {
    data object Requested : PinShortcutResult
    data object NotSupportedByLauncher : PinShortcutResult
    data class Failed(val message: String) : PinShortcutResult
}

object SmileClawShortcutHelper {
    private const val SHORTCUT_ID = "smile_claw_home_shortcut"
    const val ACTION_OPEN_SMILE_CLAW = "com.example.claw.OPEN_SMILE_CLAW"

    suspend fun pinSmileClawToHomeScreen(context: Context): PinShortcutResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(appContext)) {
            return@withContext PinShortcutResult.NotSupportedByLauncher
        }

        val bitmap = fetchRoundedShortcutBitmap(appContext, SMILE_CLAW_ICON_URL)
        val icon = if (bitmap != null) {
            IconCompat.createWithBitmap(bitmap)
        } else {
            IconCompat.createWithResource(appContext, R.mipmap.ic_launcher_round)
        }

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            action = ACTION_OPEN_SMILE_CLAW
            putExtra(SmileClawNotificationHelper.EXTRA_OPEN_SMILE_CLAW, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val shortcut = ShortcutInfoCompat.Builder(appContext, SHORTCUT_ID)
            .setShortLabel("Smile Offline")
            .setLongLabel("Smile Offline Assistant")
            .setIcon(icon)
            .setIntent(launchIntent)
            .build()

        val queued = runCatching {
            ShortcutManagerCompat.requestPinShortcut(appContext, shortcut, null)
        }.getOrElse { err ->
            return@withContext PinShortcutResult.Failed(err.message ?: "Could not request shortcut")
        }

        if (queued) PinShortcutResult.Requested else PinShortcutResult.NotSupportedByLauncher
    }

    const val ACTION_OPEN_APP_PAGE = "com.example.OPEN_APP_PAGE"
    const val EXTRA_SHORTCUT_PAGE = "extra_shortcut_page"

    suspend fun pinAppPageShortcut(
        context: Context,
        shortcutId: String,
        shortLabel: String,
        longLabel: String,
        pageKey: String,
        iconUrl: String? = null,
    ): PinShortcutResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(appContext)) {
            return@withContext PinShortcutResult.NotSupportedByLauncher
        }

        val bitmap = if (!iconUrl.isNullOrBlank()) fetchRoundedShortcutBitmap(appContext, iconUrl) else null
        val icon = if (bitmap != null) {
            IconCompat.createWithBitmap(bitmap)
        } else {
            IconCompat.createWithResource(appContext, R.mipmap.ic_launcher_round)
        }

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            action = ACTION_OPEN_APP_PAGE
            putExtra(EXTRA_SHORTCUT_PAGE, pageKey)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val shortcut = ShortcutInfoCompat.Builder(appContext, shortcutId)
            .setShortLabel(shortLabel.take(24))
            .setLongLabel(longLabel.take(40))
            .setIcon(icon)
            .setIntent(launchIntent)
            .build()

        val queued = runCatching {
            ShortcutManagerCompat.requestPinShortcut(appContext, shortcut, null)
        }.getOrElse { err ->
            return@withContext PinShortcutResult.Failed(err.message ?: "Could not request shortcut")
        }

        if (queued) PinShortcutResult.Requested else PinShortcutResult.NotSupportedByLauncher
    }

    private suspend fun fetchRoundedShortcutBitmap(context: Context, url: String): Bitmap? {
        return runCatching {
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(192)
                .allowHardware(false)
                .build()
            val result = context.imageLoader.execute(request)
            val drawableBitmap = (result as? SuccessResult)?.drawable as? BitmapDrawable
            val source = drawableBitmap?.bitmap ?: run {
                val bytes = java.net.URL(url).openStream().use { it.readBytes() }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } ?: return@runCatching null

            makeRoundedSquareBitmap(source, 192)
        }.getOrNull()
    }

    private fun makeRoundedSquareBitmap(source: Bitmap, sizePx: Int): Bitmap {
        val scaled = Bitmap.createScaledBitmap(source, sizePx, sizePx, true)
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, sizePx, sizePx)
        val rectF = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val radius = sizePx * 0.24f

        canvas.drawRoundRect(rectF, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(scaled, rect, rect, paint)
        return output
    }
}
