package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SperxReceiptData
import com.example.util.SperxPricingHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exact ticket-style payment receipt modeled after smilesleep-receipt-new.png.
 * Includes semicircular edge cutouts along dashed horizontal dividers,
 * real account/transaction values, and a one-tap Download Receipt PNG button.
 */
@Composable
fun SperxReceiptOverlay(
    receipt: SperxReceiptData,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }

    val backdropColor = Color(0xFFF3F4F6)
    val inkDark = Color(0xFF111111)
    val mutedGray = Color(0xFF6B7280)

    val dateStr = remember(receipt.timestampMs) {
        SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(receipt.timestampMs))
    }
    val timeStr = remember(receipt.timestampMs) {
        SimpleDateFormat("h:mm a", Locale.US).format(Date(receipt.timestampMs))
    }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropColor)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("sperx_receipt_overlay"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 500.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Receipt",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = inkDark,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("receipt_close_button"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close receipt", tint = inkDark)
                }
            }

            // White rounded ticket card
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Header brand row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 24.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_smilesleep_card_logo),
                            contentDescription = "Smilesleep logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(48.dp),
                        )
                        Column {
                            Text(
                                text = "Smilesleep",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 23.sp,
                                ),
                                color = inkDark,
                            )
                            Text(
                                text = "Sleep Better. Live Happier.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = mutedGray,
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Black circular checkmark
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(inkDark, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Payment successful",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "Payment successful",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                        ),
                        color = inkDark,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Your Sperx has been added",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mutedGray,
                    )

                    Spacer(Modifier.height(18.dp))

                    // Gold P coin + amount
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_sperx_coin),
                            contentDescription = "Sperx coin",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = SperxPricingHelper.formatSperx(receipt.sperxBought),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 44.sp,
                            ),
                            color = inkDark,
                        )
                    }
                    Text(
                        text = "Sperx",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = mutedGray,
                    )

                    Spacer(Modifier.height(18.dp))

                    TicketDashedDivider(notchColor = backdropColor)

                    Spacer(Modifier.height(16.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ReceiptRow("Name", receipt.holderName.ifBlank { "Member" }, inkDark, mutedGray)
                        ReceiptRow("Paid with", receipt.paymentMethodLabel, inkDark, mutedGray)
                        ReceiptRow("Date", dateStr, inkDark, mutedGray)
                        ReceiptRow("Time", timeStr, inkDark, mutedGray)
                        ReceiptRow("Transaction ID", receipt.txCode, inkDark, mutedGray)
                    }

                    Spacer(Modifier.height(18.dp))

                    TicketDashedDivider(notchColor = backdropColor)

                    Spacer(Modifier.height(16.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ReceiptRow("Previous balance", "${SperxPricingHelper.formatSperx(receipt.previousBalance)} Sperx", inkDark, mutedGray)
                        ReceiptRow("Sperx bought", "+ ${SperxPricingHelper.formatSperx(receipt.sperxBought)} Sperx", inkDark, mutedGray)
                        ReceiptRow("New balance", "${SperxPricingHelper.formatSperx(receipt.newBalance)} Sperx", inkDark, mutedGray)
                    }

                    Spacer(Modifier.height(20.dp))

                    // Black pill Total Paid bar
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = inkDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Total paid",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = receipt.totalPaidLabel,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = "Thank you for your purchase",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = inkDark,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Keep this receipt for your records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedGray,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Action buttons
            Button(
                enabled = !saving,
                onClick = {
                    saving = true
                    scope.launch {
                        val bmp = CardBitmapExporter.renderReceiptBitmap(context, receipt)
                        val res = CardBitmapExporter.saveBitmapToGallery(
                            context = context,
                            bitmap = bmp,
                            fileName = "Smilesleep_Receipt_${receipt.txCode}.png",
                        )
                        bmp.recycle()
                        saving = false
                        res.onSuccess { path ->
                            Toast.makeText(context, "Receipt saved to $path", Toast.LENGTH_LONG).show()
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "Could not save receipt", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = inkDark, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("download_receipt_button"),
            ) {
                if (saving) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Saving...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Download Receipt", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("receipt_done_button"),
            ) {
                Text("Done", color = inkDark, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun TicketDashedDivider(notchColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val notchR = 13.dp.toPx()
            drawLine(
                color = Color(0xFFD1D5DB),
                start = Offset(22.dp.toPx(), cy),
                end = Offset(size.width - 22.dp.toPx(), cy),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
            )
            drawCircle(color = notchColor, radius = notchR, center = Offset(0f, cy))
            drawCircle(color = notchColor, radius = notchR, center = Offset(size.width, cy))
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, ink: Color, muted: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = muted,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = ink,
            textAlign = TextAlign.End,
        )
    }
}
