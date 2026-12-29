package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.R
import com.example.data.SperxReceiptData
import com.example.util.SperxPricingHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pixel-exact native Canvas renderer & MediaStore exporter for:
 *  1. Smilesleep Premium Card — Front (exact coordinates/gradients/waves from smilesleep-card-coin HTML)
 *  2. Smilesleep Premium Card — Back (magnetic strip, signature strip, gold CVV box, sparkles, badge)
 *  3. Sperx Payment Receipt (exact ticket style with semicircular edge cutouts from smilesleep-receipt-new.png)
 */
object CardBitmapExporter {

    private const val CARD_W = 1310f
    private const val CARD_H = 722f
    private const val ORIGIN_X = 114f
    private const val ORIGIN_Y = 141f
    private const val CORNER_R = 62f

    private fun goldShader(x0: Float, y0: Float, x1: Float, y1: Float): LinearGradient =
        LinearGradient(
            x0, y0, x1, y1,
            intArrayOf(
                Color.parseColor("#fff0bd"),
                Color.parseColor("#d9ac52"),
                Color.parseColor("#f7dc91"),
                Color.parseColor("#a87725"),
            ),
            floatArrayOf(0f, 0.45f, 0.7f, 1f),
            Shader.TileMode.CLAMP,
        )

    private fun navyRadialShader(): RadialGradient =
        RadialGradient(
            1430f - ORIGIN_X,
            540f - ORIGIN_Y,
            460f,
            intArrayOf(
                Color.parseColor("#0b47b5"),
                Color.parseColor("#08286e"),
                Color.parseColor("#030f2e"),
            ),
            floatArrayOf(0f, 0.4f, 1f),
            Shader.TileMode.CLAMP,
        )

    private fun loadLogo(context: Context): Bitmap? =
        runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.ic_smilesleep_card_logo) }.getOrNull()

    private fun loadCoin(context: Context): Bitmap? =
        runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.ic_sperx_coin) }.getOrNull()

    private fun titleCaseName(raw: String): String {
        return raw.trim().ifBlank { "Smilesleep Member" }
            .lowercase(Locale.US)
            .split(Regex("\\s+"))
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            }
    }

    fun renderCardFrontBitmap(
        context: Context,
        holderName: String,
        cardNumber: String,
        expiry: String,
        sperxBalance: Long,
        outWidth: Int = 1310,
        outHeight: Int = 722,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val sx = outWidth / CARD_W
        val sy = outHeight / CARD_H
        canvas.save()
        canvas.scale(sx, sy)

        val clipPath = Path().apply {
            addRoundRect(RectF(0f, 0f, CARD_W, CARD_H), CORNER_R, CORNER_R, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        // Base deep navy fill + radial glow matching HTML #b
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#030f2e") }
        canvas.drawRect(0f, 0f, CARD_W, CARD_H, bgPaint)
        bgPaint.shader = navyRadialShader()
        canvas.drawRect(0f, 0f, CARD_W, CARD_H, bgPaint)

        // Soft silver/shadow edge behind top-left white swoosh
        val shadowWave = Path().apply {
            moveTo(0f, 0f)
            lineTo(1100f - ORIGIN_X, 0f)
            cubicTo(
                1010f - ORIGIN_X, 265f - ORIGIN_Y,
                940f - ORIGIN_X, 378f - ORIGIN_Y,
                760f - ORIGIN_X, 386f - ORIGIN_Y,
            )
            cubicTo(
                560f - ORIGIN_X, 398f - ORIGIN_Y,
                320f - ORIGIN_X, 352f - ORIGIN_Y,
                0f, 408f - ORIGIN_Y,
            )
            close()
        }
        canvas.drawPath(shadowWave, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#c9cddd") })

        // Top-left white swoosh (#w gradient)
        val whiteWave = Path().apply {
            moveTo(1075f - ORIGIN_X, 0f)
            cubicTo(
                990f - ORIGIN_X, 260f - ORIGIN_Y,
                930f - ORIGIN_X, 350f - ORIGIN_Y,
                760f - ORIGIN_X, 362f - ORIGIN_Y,
            )
            cubicTo(
                560f - ORIGIN_X, 376f - ORIGIN_Y,
                320f - ORIGIN_X, 330f - ORIGIN_Y,
                0f, 385f - ORIGIN_Y,
            )
            lineTo(0f, 0f)
            close()
        }
        val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 960f, 385f - ORIGIN_Y,
                Color.parseColor("#ffffff"),
                Color.parseColor("#dfe2ee"),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(whiteWave, wavePaint)

        // Gold stroke under white swoosh
        val waveStrokePath = Path().apply {
            moveTo(1075f - ORIGIN_X, 0f)
            cubicTo(
                990f - ORIGIN_X, 260f - ORIGIN_Y,
                930f - ORIGIN_X, 350f - ORIGIN_Y,
                760f - ORIGIN_X, 362f - ORIGIN_Y,
            )
            cubicTo(
                560f - ORIGIN_X, 376f - ORIGIN_Y,
                320f - ORIGIN_X, 330f - ORIGIN_Y,
                0f, 385f - ORIGIN_Y,
            )
        }
        canvas.drawPath(
            waveStrokePath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                shader = goldShader(0f, 0f, 960f, 300f)
            },
        )

        // Bottom-right gold ribbon accent
        val brRibbon = Path().apply {
            moveTo(1150f - ORIGIN_X, 863f - ORIGIN_Y)
            cubicTo(
                1250f - ORIGIN_X, 820f - ORIGIN_Y,
                1320f - ORIGIN_X, 740f - ORIGIN_Y,
                1424f - ORIGIN_X, 706f - ORIGIN_Y,
            )
            lineTo(1424f - ORIGIN_X, 732f - ORIGIN_Y)
            cubicTo(
                1330f - ORIGIN_X, 766f - ORIGIN_Y,
                1270f - ORIGIN_X, 830f - ORIGIN_Y,
                1172f - ORIGIN_X, 863f - ORIGIN_Y,
            )
            close()
        }
        canvas.drawPath(
            brRibbon,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = goldShader(1000f, 560f, CARD_W, CARD_H) },
        )

        // Smilesleep moon logo PNG
        loadLogo(context)?.let { logo ->
            val dst = RectF(206f - ORIGIN_X, 188f - ORIGIN_Y, 384f - ORIGIN_X, 353f - ORIGIN_Y)
            canvas.drawBitmap(logo, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        // Vertical divider
        val divRect = RectF(434f - ORIGIN_X, 211f - ORIGIN_Y, 438f - ORIGIN_X, 329f - ORIGIN_Y)
        canvas.drawRoundRect(divRect, 2f, 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0a1f55") })

        // "Smilesleep" + tagline
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#08194a")
            textSize = 74f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = -0.02f
        }
        canvas.drawText("Smilesleep", 478f - ORIGIN_X, 286f - ORIGIN_Y, brandPaint)

        val taglinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#27396b")
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("Sleep Better. Live Happier.", 483f - ORIGIN_X, 328f - ORIGIN_Y, taglinePaint)

        // "Premium" pill badge top-right
        val pillRect = RectF(1080f - ORIGIN_X, 222f - ORIGIN_Y, 1376f - ORIGIN_X, 300f - ORIGIN_Y)
        canvas.drawRoundRect(pillRect, 39f, 39f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#06163f") })
        canvas.drawRoundRect(
            pillRect, 39f, 39f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                shader = goldShader(pillRect.left, pillRect.top, pillRect.right, pillRect.bottom)
            },
        )
        // Crown icon
        val crownPath = Path().apply {
            moveTo(1118f - ORIGIN_X, 273f - ORIGIN_Y)
            lineTo(1110f - ORIGIN_X, 251f - ORIGIN_Y)
            lineTo(1127f - ORIGIN_X, 260f - ORIGIN_Y)
            lineTo(1141f - ORIGIN_X, 241f - ORIGIN_Y)
            lineTo(1155f - ORIGIN_X, 260f - ORIGIN_Y)
            lineTo(1172f - ORIGIN_X, 251f - ORIGIN_Y)
            lineTo(1164f - ORIGIN_X, 273f - ORIGIN_Y)
            close()
        }
        val crownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = goldShader(1000f, 100f, 1060f, 140f)
        }
        canvas.drawPath(crownPath, crownPaint)
        canvas.drawRect(1118f - ORIGIN_X, 277f - ORIGIN_Y, 1164f - ORIGIN_X, 283f - ORIGIN_Y, crownPaint)

        val premiumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ffe2a0")
            textSize = 37f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("Premium", 1191f - ORIGIN_X, 275f - ORIGIN_Y, premiumPaint)

        // Gold EMV Chip
        val chipRect = RectF(227f - ORIGIN_X, 394f - ORIGIN_Y, 384f - ORIGIN_X, 520f - ORIGIN_Y)
        canvas.drawRoundRect(
            chipRect, 20f, 20f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = goldShader(chipRect.left, chipRect.top, chipRect.right, chipRect.bottom)
            },
        )
        val chipStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#6d4b12")
        }
        canvas.drawRoundRect(chipRect, 20f, 20f, chipStroke)
        val cx = { x: Float -> x - ORIGIN_X }
        val cy = { y: Float -> y - ORIGIN_Y }
        canvas.drawLine(cx(227f), cy(428f), cx(280f), cy(428f), chipStroke)
        canvas.drawLine(cx(227f), cy(457f), cx(280f), cy(457f), chipStroke)
        canvas.drawLine(cx(227f), cy(487f), cx(280f), cy(487f), chipStroke)
        canvas.drawLine(cx(332f), cy(428f), cx(384f), cy(428f), chipStroke)
        canvas.drawLine(cx(332f), cy(457f), cx(384f), cy(457f), chipStroke)
        canvas.drawLine(cx(332f), cy(487f), cx(384f), cy(487f), chipStroke)
        canvas.drawLine(cx(284f), cy(394f), cx(292f), cy(416f), chipStroke)
        canvas.drawLine(cx(328f), cy(394f), cx(320f), cy(416f), chipStroke)
        canvas.drawLine(cx(284f), cy(520f), cx(292f), cy(498f), chipStroke)
        canvas.drawLine(cx(328f), cy(520f), cx(320f), cy(498f), chipStroke)
        canvas.drawRoundRect(RectF(cx(280f), cy(416f), cx(332f), cy(498f)), 12f, 12f, chipStroke)

        // Contactless waves
        val nfcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 9f
            strokeCap = Paint.Cap.ROUND
            color = Color.WHITE
        }
        val waves = listOf(
            Triple(450f, 446f, 460f to 460f) to (450f to 476f),
            Triple(466f, 437f, 482f to 460f) to (466f to 486f),
            Triple(481f, 429f, 504f to 462f) to (482f to 495f),
            Triple(496f, 422f, 524f to 462f) to (497f to 503f),
        )
        waves.forEach { (startAndCtrl, end) ->
            val p = Path().apply {
                moveTo(cx(startAndCtrl.first), cy(startAndCtrl.second))
                quadTo(cx(startAndCtrl.third.first), cy(startAndCtrl.third.second), cx(end.first), cy(end.second))
            }
            canvas.drawPath(p, nfcPaint)
        }

        // Balance label + gold value + gold P-coin icon
        val balLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#aebce6")
            textSize = 26f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("Balance", cx(1362f), cy(430f), balLabelPaint)

        val balText = SperxPricingHelper.formatSperx(sperxBalance)
        val balValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ffe7ae")
            textSize = 56f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val balWidth = balValPaint.measureText(balText).coerceAtMost(330f)
        if (balValPaint.measureText(balText) > 330f) {
            balValPaint.textSize = 56f * (330f / balValPaint.measureText(balText))
        }
        canvas.drawText(balText, cx(1362f), cy(497f), balValPaint)

        loadCoin(context)?.let { coin ->
            val coinX = cx(1362f) - balWidth - 68f
            val coinY = cy(449f)
            canvas.drawBitmap(coin, null, RectF(coinX, coinY, coinX + 56f, coinY + 56f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        // 16-digit metallic silver card number
        val digits = cardNumber.filter { it.isDigit() }.padEnd(16, '•').take(16)
        val groups = listOf(digits.substring(0, 4), digits.substring(4, 8), digits.substring(8, 12), digits.substring(12, 16))
        val xs = listOf(228f, 497f, 779f, 1062f)
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 84f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(2f, 2f, 4f, Color.argb(170, 0, 0, 0))
            shader = LinearGradient(
                0f, cy(570f), 0f, cy(640f),
                intArrayOf(
                    Color.parseColor("#ffffff"),
                    Color.parseColor("#c3c8d2"),
                    Color.parseColor("#f4f6fa"),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        groups.forEachIndexed { idx, g ->
            canvas.drawText(g, cx(xs[idx]), cy(636f), numPaint)
        }

        // Holder name (uppercase)
        val holderUpper = holderName.trim().ifBlank { "SMILESLEEP MEMBER" }.uppercase(Locale.US).take(26)
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            letterSpacing = 0.09f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            setShadowLayer(3f, 1f, 3f, Color.argb(150, 0, 0, 0))
        }
        val measuredName = namePaint.measureText(holderUpper)
        if (measuredName > 550f) {
            namePaint.textSize = namePaint.textSize * (550f / measuredName)
        }
        canvas.drawText(holderUpper, cx(242f), cy(790f), namePaint)

        // VALID THRU + MM/YY
        val validPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 23f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            setShadowLayer(2f, 1f, 2f, Color.argb(140, 0, 0, 0))
        }
        canvas.drawText("VALID", cx(831f), cy(742f), validPaint)
        canvas.drawText("THRU", cx(831f), cy(768f), validPaint)

        val expPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 50f
            letterSpacing = 0.05f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            setShadowLayer(3f, 1f, 3f, Color.argb(150, 0, 0, 0))
        }
        canvas.drawText(expiry.ifBlank { "MM/YY" }, cx(926f), cy(765f), expPaint)

        canvas.restore() // end clipPath

        // Outer gold border
        val borderRect = RectF(2f, 2f, CARD_W - 2f, CARD_H - 2f)
        canvas.drawRoundRect(
            borderRect, CORNER_R - 1f, CORNER_R - 1f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                shader = goldShader(0f, 0f, CARD_W, CARD_H)
            },
        )
        canvas.restore()
        return bmp
    }

    fun renderCardBackBitmap(
        context: Context,
        holderName: String,
        cvv: String,
        revealCvv: Boolean,
        outWidth: Int = 1310,
        outHeight: Int = 722,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val sx = outWidth / CARD_W
        val sy = outHeight / CARD_H
        canvas.save()
        canvas.scale(sx, sy)

        val cx = { x: Float -> x - ORIGIN_X }
        val cy = { y: Float -> y - ORIGIN_Y }

        val clipPath = Path().apply {
            addRoundRect(RectF(0f, 0f, CARD_W, CARD_H), CORNER_R, CORNER_R, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#030f2e") }
        canvas.drawRect(0f, 0f, CARD_W, CARD_H, bgPaint)
        bgPaint.shader = navyRadialShader()
        canvas.drawRect(0f, 0f, CARD_W, CARD_H, bgPaint)

        // Magnetic black strip
        canvas.drawRect(0f, cy(205f), CARD_W, cy(335f), Paint().apply { color = Color.parseColor("#01040d") })

        // Signature strip
        val sigRect = RectF(cx(200f), cy(400f), cx(1020f), cy(500f))
        canvas.drawRoundRect(sigRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#eef0f6") })
        val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#08194a")
            textSize = 44f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        canvas.drawText(titleCaseName(holderName), cx(230f), cy(465f), sigPaint)

        // CVV box
        val cvvRect = RectF(cx(1045f), cy(400f), cx(1245f), cy(500f))
        canvas.drawRoundRect(cvvRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(
            cvvRect, 8f, 8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 5f
                shader = goldShader(cvvRect.left, cvvRect.top, cvvRect.right, cvvRect.bottom)
            },
        )
        val cvvTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#08194a")
            textSize = 54f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(if (revealCvv) cvv.ifBlank { "•••" } else "•••", cx(1145f), cy(468f), cvvTextPaint)

        val cvvLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ffe2a0")
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("CVV", cx(1145f), cy(540f), cvvLabelPaint)

        // Gold sweeping wave
        val backWave = Path().apply {
            moveTo(0f, cy(800f))
            cubicTo(cx(500f), cy(610f), cx(900f), cy(850f), CARD_W, cy(590f))
            lineTo(CARD_W, cy(604f))
            cubicTo(cx(900f), cy(880f), cx(500f), cy(650f), 0f, cy(820f))
            close()
        }
        canvas.drawPath(backWave, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = goldShader(0f, 460f, CARD_W, 680f) })

        // White logo badge + Smilesleep
        val badgeRect = RectF(cx(190f), cy(690f), cx(330f), cy(815f))
        canvas.drawRoundRect(badgeRect, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        loadLogo(context)?.let { logo ->
            canvas.drawBitmap(
                logo, null,
                RectF(cx(205f), cy(702f), cx(315f), cy(804f)),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
            )
        }
        val bBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Smilesleep", cx(355f), cy(770f), bBrandPaint)

        // Gold sparkle bottom-right
        drawFourPointStar(canvas, cx(1330f), cy(750f), 26f, Color.parseColor("#ffe7ae"))
        // White sparkle near CVV
        drawFourPointStar(canvas, cx(1270f), cy(380f), 14f, Color.WHITE)

        canvas.restore()

        val borderRect = RectF(2f, 2f, CARD_W - 2f, CARD_H - 2f)
        canvas.drawRoundRect(
            borderRect, CORNER_R - 1f, CORNER_R - 1f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                shader = goldShader(0f, 0f, CARD_W, CARD_H)
            },
        )
        canvas.restore()
        return bmp
    }

    private fun drawFourPointStar(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val inner = r * 0.16f
        val p = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx + inner, cy - inner, cx + r, cy)
            quadTo(cx + inner, cy + inner, cx, cy + r)
            quadTo(cx - inner, cy + inner, cx - r, cy)
            quadTo(cx - inner, cy - inner, cx, cy - r)
            close()
        }
        canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    fun renderReceiptBitmap(context: Context, receipt: SperxReceiptData): Bitmap {
        val w = 1080
        val h = 1580
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#F3F4F6"))

        val card = RectF(64f, 64f, w - 64f, h - 64f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            setShadowLayer(26f, 0f, 10f, Color.argb(24, 0, 0, 0))
        }
        canvas.drawRoundRect(card, 48f, 48f, cardPaint)

        // Header logo + Smilesleep
        val logoSize = 112f
        val logoX = 300f
        val logoY = 128f
        loadLogo(context)?.let { logo ->
            canvas.drawBitmap(logo, null, RectF(logoX, logoY, logoX + logoSize, logoY + logoSize), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        canvas.drawText(
            "Smilesleep", 434f, 188f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111111")
                textSize = 56f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            },
        )
        canvas.drawText(
            "Sleep Better. Live Happier.", 436f, 224f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B7280")
                textSize = 23f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            },
        )

        // Black check circle
        val checkCx = w / 2f
        val checkCy = 342f
        canvas.drawCircle(checkCx, checkCy, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111111") })
        val tick = Path().apply {
            moveTo(checkCx - 22f, checkCy + 2f)
            lineTo(checkCx - 6f, checkCy + 18f)
            lineTo(checkCx + 24f, checkCy - 14f)
        }
        canvas.drawPath(
            tick,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 9f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            },
        )

        val centerBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            textSize = 48f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Payment successful", w / 2f, 466f, centerBold)
        canvas.drawText(
            "Your Sperx has been added", w / 2f, 512f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B7280")
                textSize = 28f
                textAlign = Paint.Align.CENTER
            },
        )

        // Gold P coin + amount
        val amtStr = SperxPricingHelper.formatSperx(receipt.sperxBought)
        val amtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            textSize = 96f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val amtW = amtPaint.measureText(amtStr)
        val coinSize = 84f
        val groupW = coinSize + 24f + amtW
        val groupX = (w - groupW) / 2f
        loadCoin(context)?.let { coin ->
            canvas.drawBitmap(coin, null, RectF(groupX, 560f, groupX + coinSize, 560f + coinSize), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        canvas.drawText(amtStr, groupX + coinSize + 24f, 636f, amtPaint)
        canvas.drawText(
            "Sperx", w / 2f, 686f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B7280")
                textSize = 32f
                textAlign = Paint.Align.CENTER
            },
        )

        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1D5DB")
            strokeWidth = 3f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
        }
        val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F3F4F6") }

        fun drawDivider(y: Float) {
            canvas.drawLine(card.left + 44f, y, card.right - 44f, y, dashPaint)
            canvas.drawCircle(card.left, y, 26f, notchPaint)
            canvas.drawCircle(card.right, y, 26f, notchPaint)
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            textSize = 30f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        fun drawRow(label: String, value: String, y: Float) {
            canvas.drawText(label, card.left + 64f, y, labelPaint)
            canvas.drawText(value, card.right - 64f, y, valuePaint)
        }

        val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
        val timeFmt = SimpleDateFormat("h:mm a", Locale.US)
        val dt = Date(receipt.timestampMs)

        drawDivider(740f)
        drawRow("Name", receipt.holderName.ifBlank { "Member" }, 818f)
        drawRow("Paid with", receipt.paymentMethodLabel, 878f)
        drawRow("Date", dateFmt.format(dt), 938f)
        drawRow("Time", timeFmt.format(dt), 998f)
        drawRow("Transaction ID", receipt.txCode, 1058f)

        drawDivider(1122f)
        drawRow("Previous balance", "${SperxPricingHelper.formatSperx(receipt.previousBalance)} Sperx", 1196f)
        drawRow("Sperx bought", "+ ${SperxPricingHelper.formatSperx(receipt.sperxBought)} Sperx", 1254f)
        drawRow("New balance", "${SperxPricingHelper.formatSperx(receipt.newBalance)} Sperx", 1312f)

        // Black Total Paid bar
        val bar = RectF(card.left + 58f, 1348f, card.right - 58f, 1450f)
        canvas.drawRoundRect(bar, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111111") })
        canvas.drawText(
            "Total paid", bar.left + 40f, bar.centerY() + 14f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 38f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            },
        )
        canvas.drawText(
            receipt.totalPaidLabel, bar.right - 40f, bar.centerY() + 14f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 40f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            },
        )

        canvas.drawText(
            "Thank you for your purchase", w / 2f, 1492f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111111")
                textSize = 26f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            },
        )
        canvas.drawText(
            "Keep this receipt for your records.", w / 2f, 1524f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B7280")
                textSize = 22f
                textAlign = Paint.Align.CENTER
            },
        )

        return bmp
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = fileName.replace(Regex("[^A-Za-z0-9_.-]"), "_")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Smilesleep")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not save image.")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: throw IllegalStateException("Could not open image output stream.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Pictures/Smilesleep/$safeName"
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir,
                    "Smilesleep",
                ).apply { mkdirs() }
                val file = File(dir, safeName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                file.name
            }
        }
    }
}
