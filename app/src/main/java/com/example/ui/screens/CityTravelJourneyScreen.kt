package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ActiveCityJourney
import com.example.data.CityTravelCatalog
import com.example.ui.components.MonoPalette
import com.example.ui.components.ProvideMonoTextSelection
import com.example.ui.components.rememberMonoPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CityTravelJourneyScreen(
    journey: ActiveCityJourney,
    currentCarFuelPct: Double,
    onArrivalDetected: () -> Unit,
    onClose: () -> Unit,
) {
    val mono = rememberMonoPalette()
    var nowMs by remember(journey.id) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(journey.id) {
        while (true) {
            nowMs = System.currentTimeMillis()
            if (nowMs >= journey.endTimeMs) {
                onArrivalDetected()
                break
            }
            delay(1_000L)
        }
    }

    val snapshot = remember(journey, nowMs) { journey.computeSnapshot(nowMs) }
    val etaLabel = remember(snapshot.etaTimestampMs) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(snapshot.etaTimestampMs))
    }

    BackHandler { onClose() }

    ProvideMonoTextSelection(mono = mono) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(mono.bg)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("city_travel_journey_screen"),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
            ) {
                // Header
                Surface(
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(mono.pill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = mono.ink,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (snapshot.hasArrived) "Arrived in ${journey.toCity}!" else "On the Highway",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${journey.fromCity} → ${journey.toCity} • ${journey.carName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("journey_screen_close_button"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close journey view", tint = mono.ink)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Animated HTML5 Canvas Highway Drive WebView
                    HighwayDriveWebViewCard(
                        carImageUrl = journey.carImageUrl,
                        speedKmh = journey.cruisingSpeedKmh,
                        mono = mono,
                    )

                    // Arrival Banner if reached destination
                    AnimatedVisibility(visible = snapshot.hasArrived, enter = fadeIn()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF16A34A).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Arrived",
                                        tint = Color(0xFF16A34A),
                                    )
                                    Text(
                                        text = "You arrived in ${journey.toCity}!",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                    )
                                }
                                Text(
                                    text = "Your current city has been updated to ${journey.toCity}. Rest well!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mono.muted,
                                )
                                Button(
                                    onClick = onClose,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = mono.accentBg,
                                        contentColor = mono.accentFg,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("journey_arrived_done_button"),
                                ) {
                                    Text("Back to Home", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Route & Progress Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("FROM", style = MaterialTheme.typography.labelSmall, color = mono.muted)
                                    Text(
                                        text = journey.fromCity,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                    )
                                }
                                Surface(shape = RoundedCornerShape(50), color = mono.pill) {
                                    Text(
                                        text = "${(snapshot.fraction * 100f).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("DESTINATION", style = MaterialTheme.typography.labelSmall, color = mono.muted)
                                    Text(
                                        text = journey.toCity,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { snapshot.fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = mono.ink,
                                trackColor = mono.pill,
                            )

                            val remText = if (snapshot.hasArrived) {
                                "Arrived"
                            } else {
                                "${CityTravelCatalog.formatDurationHuman(snapshot.remainingMs)} remaining"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", snapshot.distanceTravelledKm)} / ${String.format(Locale.US, "%.1f", journey.totalDistanceKm)} km",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = remText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.muted,
                                )
                            }
                        }
                    }

                    // Telemetry 2x2 Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        JourneyMetricCard(
                            icon = Icons.Rounded.Schedule,
                            label = "Arrival (ETA)",
                            value = etaLabel,
                            mono = mono,
                            modifier = Modifier.weight(1f),
                        )
                        JourneyMetricCard(
                            icon = Icons.Rounded.Speed,
                            label = "Cruising Speed",
                            value = "${journey.cruisingSpeedKmh} km/h",
                            mono = mono,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        JourneyMetricCard(
                            icon = Icons.Rounded.Navigation,
                            label = "Distance Left",
                            value = "${String.format(Locale.US, "%.1f", snapshot.remainingDistanceKm)} km",
                            mono = mono,
                            modifier = Modifier.weight(1f),
                        )
                        JourneyMetricCard(
                            icon = Icons.Rounded.LocalGasStation,
                            label = "Tank / Used",
                            value = "${String.format(Locale.US, "%.0f", currentCarFuelPct)}% left (-${String.format(Locale.US, "%.1f", journey.fuelUsedPct)}%)",
                            mono = mono,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = mono.pill,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "You can leave this screen or even close the app — your drive continues in real time and Smilesleep will notify you the moment you reach ${journey.toCity}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun HighwayDriveWebViewCard(
    carImageUrl: String,
    speedKmh: Int,
    mono: MonoPalette,
) {
    val context = LocalContext.current
    val assetUrl = remember(carImageUrl, speedKmh) {
        "file:///android_asset/highway_drive.html?carUrl=${Uri.encode(carImageUrl)}&speed=$speedKmh"
    }
    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.loadsImagesAutomatically = true
            webViewClient = WebViewClient()
            setBackgroundColor(android.graphics.Color.BLACK)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webView.stopLoading()
                webView.destroy()
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0E0E10),
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(22.dp))
            .testTag("journey_highway_webview"),
    ) {
        AndroidView(
            factory = { webView },
            update = { wv ->
                if (wv.url != assetUrl) {
                    wv.loadUrl(assetUrl)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun JourneyMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    mono: MonoPalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, contentDescription = null, tint = mono.muted, modifier = Modifier.size(16.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = mono.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = mono.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
