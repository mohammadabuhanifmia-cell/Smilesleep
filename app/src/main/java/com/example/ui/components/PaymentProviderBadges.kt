package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.ui.theme.SmileTheme
import com.example.util.PaymentBadgeSpec

@Composable
fun PaymentProviderLogoBadge(
    badge: PaymentBadgeSpec,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val cardBg = if (smile.isNight) Color(0xFF1F2A3A) else Color.White
    val borderColor = if (smile.isNight) Color(0xFF2D3C52) else Color(0xFFE1E8F2)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.5.dp,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (!badge.iconUrl.isNullOrBlank()) {
                PaymentMethodIconBadge(
                    url = badge.iconUrl,
                    fallbackBadgeId = badge.id,
                    size = 18.dp,
                )
            } else {
                PaymentBrandEmblem(badgeId = badge.id)
            }

            when (badge.id) {
                "visa" -> {
                    Text(
                        text = "VISA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontStyle = FontStyle.Italic,
                            fontSize = 10.sp,
                            letterSpacing = 0.4.sp,
                        ),
                        color = if (smile.isNight) Color(0xFF8AB4F8) else Color(0xFF1A1F71),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                "gpay" -> {
                    Text(
                        text = "Pay",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = if (smile.isNight) Color(0xFFE2E8F0) else Color(0xFF3C4043),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                else -> {
                    Text(
                        text = badge.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = if (smile.isNight) Color(0xFFE2E8F0) else Color(badge.bgHex),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentBrandEmblem(badgeId: String) {
    when (badgeId) {
        "bkash" -> {
            // bKash signature magenta origami folded bird-wing emblem
            Canvas(modifier = Modifier.size(16.dp)) {
                val w = size.width
                val h = size.height
                drawRoundRect(
                    color = Color(0xFFE2136E),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.24f, h * 0.24f),
                )
                val upperWing = Path().apply {
                    moveTo(w * 0.20f, h * 0.24f)
                    lineTo(w * 0.80f, h * 0.42f)
                    lineTo(w * 0.46f, h * 0.60f)
                    close()
                }
                val lowerWing = Path().apply {
                    moveTo(w * 0.28f, h * 0.78f)
                    lineTo(w * 0.56f, h * 0.48f)
                    lineTo(w * 0.80f, h * 0.42f)
                    lineTo(w * 0.48f, h * 0.82f)
                    close()
                }
                drawPath(upperWing, color = Color.White)
                drawPath(lowerWing, color = Color(0xFFFFC1DF))
            }
        }

        "nagad" -> {
            // Nagad warm orange-crimson radiant starburst/sun emblem
            Canvas(modifier = Modifier.size(16.dp)) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFF7941D), Color(0xFFED1C24)),
                    ),
                )
                drawCircle(
                    color = Color.White,
                    radius = w * 0.20f,
                    center = Offset(w * 0.5f, h * 0.52f),
                )
                val rayPath = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.58f, h * 0.34f)
                    lineTo(w * 0.42f, h * 0.34f)
                    close()
                }
                drawPath(rayPath, color = Color(0xFFFFE082))
            }
        }

        "rocket" -> {
            // Rocket Dutch-Bangla purple ring + speed emblem
            Canvas(modifier = Modifier.size(16.dp)) {
                val w = size.width
                val h = size.height
                drawCircle(color = Color(0xFF8C3494))
                val rocket = Path().apply {
                    moveTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.72f, h * 0.68f)
                    lineTo(w * 0.50f, h * 0.56f)
                    lineTo(w * 0.28f, h * 0.68f)
                    close()
                }
                drawPath(rocket, color = Color.White)
                drawCircle(
                    color = Color(0xFF8C3494),
                    radius = w * 0.09f,
                    center = Offset(w * 0.50f, h * 0.43f),
                )
            }
        }

        "mc" -> {
            // Mastercard overlapping red & amber-orange circles
            Canvas(modifier = Modifier.size(width = 20.dp, height = 14.dp)) {
                val r = size.height * 0.46f
                drawCircle(
                    color = Color(0xFFEB001B),
                    radius = r,
                    center = Offset(size.width * 0.35f, size.height * 0.5f),
                )
                drawCircle(
                    color = Color(0xFFF79E1B).copy(alpha = 0.88f),
                    radius = r,
                    center = Offset(size.width * 0.65f, size.height * 0.5f),
                )
            }
        }

        "visa" -> {
            // Visa navy/gold diagonal wing mark
            Canvas(modifier = Modifier.size(14.dp)) {
                val w = size.width
                val h = size.height
                drawRoundRect(
                    color = Color(0xFF1A1F71),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f),
                )
                val goldAccent = Path().apply {
                    moveTo(w * 0.15f, h * 0.32f)
                    lineTo(w * 0.48f, h * 0.32f)
                    lineTo(w * 0.34f, h * 0.72f)
                    lineTo(w * 0.18f, h * 0.72f)
                    close()
                }
                drawPath(goldAccent, color = Color(0xFFF7B600))
            }
        }

        "gpay" -> {
            // Google 4-color G mark
            Canvas(modifier = Modifier.size(14.dp)) {
                val stroke = Stroke(width = size.width * 0.22f, cap = StrokeCap.Butt)
                val inset = size.width * 0.14f
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)
                drawArc(Color(0xFFEA4335), startAngle = 215f, sweepAngle = 95f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
                drawArc(Color(0xFFFBBC05), startAngle = 140f, sweepAngle = 75f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
                drawArc(Color(0xFF34A853), startAngle = 35f, sweepAngle = 105f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
                drawArc(Color(0xFF4285F4), startAngle = -15f, sweepAngle = 55f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
                drawLine(
                    color = Color(0xFF4285F4),
                    start = Offset(size.width * 0.52f, size.height * 0.50f),
                    end = Offset(size.width * 0.88f, size.height * 0.50f),
                    strokeWidth = size.width * 0.20f,
                )
            }
        }

        "amex" -> {
            Canvas(modifier = Modifier.size(14.dp)) {
                drawRoundRect(
                    color = Color(0xFF2E77BC),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f),
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset(size.width * 0.22f, size.height * 0.36f),
                    size = Size(size.width * 0.56f, size.height * 0.28f),
                )
            }
        }

        "upi" -> {
            Canvas(modifier = Modifier.size(14.dp)) {
                val w = size.width
                val h = size.height
                drawPath(
                    Path().apply {
                        moveTo(w * 0.25f, h * 0.15f)
                        lineTo(w * 0.65f, h * 0.50f)
                        lineTo(w * 0.25f, h * 0.85f)
                        close()
                    },
                    color = Color(0xFFFF7A00),
                )
                drawPath(
                    Path().apply {
                        moveTo(w * 0.48f, h * 0.15f)
                        lineTo(w * 0.88f, h * 0.50f)
                        lineTo(w * 0.48f, h * 0.85f)
                        close()
                    },
                    color = Color(0xFF097939),
                )
            }
        }

        else -> {
            // Clean dual-tone wallet/card emblem for regional gateways (Easypaisa, mada, GoPay)
            val tint = when (badgeId) {
                "easypaisa" -> Color(0xFF00A859)
                "mada" -> Color(0xFF0085CA)
                "gopay" -> Color(0xFF00AED6)
                else -> Color(0xFF1877F2)
            }
            Canvas(modifier = Modifier.size(14.dp)) {
                drawCircle(color = tint)
                drawCircle(color = Color.White, radius = size.width * 0.20f)
            }
        }
    }
}

@Composable
fun PaymentMethodIconBadge(
    url: String?,
    fallbackBadgeId: String = "card",
    size: Dp = 28.dp,
    contentDescription: String = fallbackBadgeId,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    if (url.isNullOrBlank()) {
        Box(
            modifier = modifier.size(size),
            contentAlignment = Alignment.Center,
        ) {
            PaymentBrandEmblem(badgeId = fallbackBadgeId)
        }
        return
    }
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(url)
            .crossfade(true)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        loading = {
            ShimmerSkeletonBox(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(6.dp)),
            )
        },
        error = {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                PaymentBrandEmblem(badgeId = fallbackBadgeId)
            }
        },
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(6.dp)),
    )
}

