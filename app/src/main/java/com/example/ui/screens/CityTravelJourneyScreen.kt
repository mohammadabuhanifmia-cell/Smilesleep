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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.ActiveCityJourney
import com.example.data.CityTravelCatalog
import com.example.data.JourneyStatus
import com.example.data.TravelFuelSpec
import com.example.data.WalletCard
import com.example.ui.components.MonoPalette
import com.example.ui.components.PaymentVerificationModal
import com.example.ui.components.PaymentVerificationPhase
import com.example.ui.components.ProvideMonoTextSelection
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.components.monoSliderColors
import com.example.ui.components.rememberMonoPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CityTravelJourneyScreen(
    journey: ActiveCityJourney,
    walletCard: WalletCard?,
    isSignedIn: Boolean,
    isBusy: Boolean,
    onArrivalDetected: () -> Unit,
    onPauseJourney: () -> Unit,
    onResumeJourney: (onError: (String) -> Unit) -> Unit,
    onReturnJourney: () -> Unit,
    onBuyFuel: (fuel: TravelFuelSpec, percentToAdd: Double, onDone: (Boolean, String) -> Unit) -> Unit,
    onSignInClick: () -> Unit,
    onOpenTopUp: () -> Unit,
    onClose: () -> Unit,
) {
    val mono = rememberMonoPalette()
    var nowMs by remember(journey.id) { mutableLongStateOf(System.currentTimeMillis()) }
    var reportedEventForState by remember(
        journey.id,
        journey.segmentStartTimeMs,
        journey.isStopped,
        journey.fuelAtSegmentStartPct,
    ) {
        mutableStateOf(false)
    }

    LaunchedEffect(
        journey.id,
        journey.segmentStartTimeMs,
        journey.isStopped,
        journey.fuelAtSegmentStartPct,
        journey.isReturning,
    ) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMs = current
            val snap = journey.computeSnapshot(current)
            if ((snap.hasArrived || (snap.hasRunOutOfFuel && !journey.isStopped)) && !reportedEventForState) {
                reportedEventForState = true
                onArrivalDetected()
            }
            if (snap.hasArrived || journey.isStopped) break
            delay(1_000L)
        }
    }

    val snapshot = remember(journey, nowMs) { journey.computeSnapshot(nowMs) }
    val etaLabel = remember(snapshot.etaTimestampMs, snapshot.status, snapshot.hasRunOutOfFuel, journey.willRunOutOfFuel) {
        when {
            snapshot.hasArrived -> "Arrived"
            snapshot.status == JourneyStatus.OUT_OF_FUEL -> "Out of Fuel"
            snapshot.status == JourneyStatus.STOPPED -> "Paused"
            journey.willRunOutOfFuel -> "Refuel Needed"
            snapshot.etaTimestampMs > 0L ->
                SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(snapshot.etaTimestampMs))
            else -> "--"
        }
    }

    var showReturnConfirm by remember { mutableStateOf(false) }
    var showRefuelSheet by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    val carPausedInAnimation =
        snapshot.status == JourneyStatus.STOPPED ||
            snapshot.status == JourneyStatus.OUT_OF_FUEL ||
            snapshot.hasArrived

    val headerTitle = when (snapshot.status) {
        JourneyStatus.ARRIVED -> if (journey.isReturning) "Returned to ${journey.toCity}!" else "Arrived in ${journey.toCity}!"
        JourneyStatus.OUT_OF_FUEL -> "Out of Fuel"
        JourneyStatus.STOPPED -> "Journey Stopped"
        JourneyStatus.RETURNING -> "Returning to ${journey.toCity}"
        JourneyStatus.TRAVELLING -> "On the Highway"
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
                                imageVector = if (snapshot.status == JourneyStatus.OUT_OF_FUEL) {
                                    Icons.Rounded.WarningAmber
                                } else {
                                    Icons.Rounded.DirectionsCar
                                },
                                contentDescription = null,
                                tint = if (snapshot.status == JourneyStatus.OUT_OF_FUEL) Color(0xFFDC2626) else mono.ink,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerTitle,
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
                    // Animated HTML5 Canvas Highway Drive WebView with Paused/Out-of-Fuel Warning Overlay
                    HighwayDriveWebViewCard(
                        carImageUrl = journey.carImageUrl,
                        speedKmh = journey.cruisingSpeedKmh,
                        isPaused = carPausedInAnimation,
                        isOutOfFuel = snapshot.status == JourneyStatus.OUT_OF_FUEL,
                        isStopped = snapshot.status == JourneyStatus.STOPPED,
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
                                        text = if (journey.isReturning) {
                                            "Returned to ${journey.toCity}!"
                                        } else {
                                            "You arrived in ${journey.toCity}!"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                    )
                                }
                                Text(
                                    text = "Your current city is ${journey.toCity}. Rest well!",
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

                    // Out of Fuel Alert Card + Direct Refuel Action
                    AnimatedVisibility(visible = snapshot.status == JourneyStatus.OUT_OF_FUEL, enter = fadeIn()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFDC2626).copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journey_out_of_fuel_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = "Out of fuel warning",
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Out of Fuel • Car Stopped",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = mono.ink,
                                        )
                                        Text(
                                            text = "Your tank reached 0% at ${String.format(Locale.US, "%.1f", snapshot.distanceTravelledKm)} km. Refuel right here, then press Continue.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = mono.muted,
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        inlineError = null
                                        showRefuelSheet = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = mono.accentBg,
                                        contentColor = mono.accentFg,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("journey_out_of_fuel_refuel_button"),
                                ) {
                                    Icon(Icons.Rounded.LocalGasStation, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Refuel Car Now", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    // Stopped (Paused) Card + Continue Notice
                    AnimatedVisibility(visible = snapshot.status == JourneyStatus.STOPPED, enter = fadeIn()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = mono.card,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journey_stopped_card"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = mono.pill,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Pause, contentDescription = null, tint = mono.ink, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Car Parked Along the Highway",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = mono.ink,
                                    )
                                    Text(
                                        text = "Timer & fuel are paused at ${String.format(Locale.US, "%.1f", snapshot.distanceTravelledKm)} km. Press Continue whenever you're ready.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mono.muted,
                                    )
                                }
                            }
                        }
                    }

                    if (!inlineError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFDC2626).copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = inlineError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFDC2626),
                                modifier = Modifier.padding(12.dp),
                            )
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (journey.isReturning) "RETURNING FROM" else "FROM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mono.muted,
                                    )
                                    Text(
                                        text = journey.fromCity,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = if (journey.isReturning) "BACK TO" else "DESTINATION",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mono.muted,
                                    )
                                    Text(
                                        text = journey.toCity,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { snapshot.fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (snapshot.status == JourneyStatus.OUT_OF_FUEL) Color(0xFFDC2626) else mono.ink,
                                trackColor = mono.pill,
                            )

                            val remText = when (snapshot.status) {
                                JourneyStatus.ARRIVED -> "Arrived"
                                JourneyStatus.OUT_OF_FUEL -> "Stopped • Out of fuel"
                                JourneyStatus.STOPPED -> "Paused • ${CityTravelCatalog.formatDurationHuman(snapshot.remainingMs)} left"
                                else -> "${CityTravelCatalog.formatDurationHuman(snapshot.remainingMs)} remaining"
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
                                    color = if (snapshot.status == JourneyStatus.OUT_OF_FUEL) Color(0xFFDC2626) else mono.muted,
                                )
                            }
                        }
                    }

                    // Journey Controls: Stop / Continue, Refuel, Return
                    if (!snapshot.hasArrived) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (snapshot.status == JourneyStatus.STOPPED || snapshot.status == JourneyStatus.OUT_OF_FUEL) {
                                Button(
                                    enabled = !isBusy,
                                    onClick = {
                                        inlineError = null
                                        if (snapshot.fuelRemainingPct <= 0.05) {
                                            showRefuelSheet = true
                                        } else {
                                            onResumeJourney { err -> inlineError = err }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = mono.accentBg,
                                        contentColor = mono.accentFg,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("journey_continue_button"),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (snapshot.fuelRemainingPct <= 0.05) "Refuel & Go" else "Continue",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        inlineError = null
                                        showRefuelSheet = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, mono.divider),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("journey_refuel_button"),
                                ) {
                                    Icon(Icons.Rounded.LocalGasStation, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Refuel", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            } else {
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        inlineError = null
                                        onPauseJourney()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, mono.divider),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("journey_stop_button"),
                                ) {
                                    Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Stop", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        inlineError = null
                                        showRefuelSheet = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, mono.divider),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("journey_refuel_inline_button"),
                                ) {
                                    Icon(Icons.Rounded.LocalGasStation, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Refuel", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }

                        if (!journey.isReturning) {
                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = { showReturnConfirm = true },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, mono.divider),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("journey_return_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Return to ${journey.originCityName}",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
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
                            value = if (carPausedInAnimation) "0 km/h (Parked)" else "${journey.cruisingSpeedKmh} km/h",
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
                            value = "${String.format(Locale.US, "%.1f", snapshot.fuelRemainingPct)}% (-${String.format(Locale.US, "%.1f", snapshot.fuelUsedSoFarPct)}%)",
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
                            text = if (journey.willRunOutOfFuel && snapshot.status != JourneyStatus.OUT_OF_FUEL) {
                                "Heads up: your current tank won't reach ${journey.toCity}. Your car will safely stop at 0% fuel and notify you to refuel."
                            } else {
                                "You can leave this screen or close the app — your drive runs in real time and Smilesleep notifies you on arrival or if fuel reaches 0%."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
        }
    }

    if (showReturnConfirm) {
        val backKm = snapshot.distanceTravelledKm.coerceAtLeast(1.0)
        val backDur = CityTravelCatalog.estimatedDurationMs(backKm, journey.cruisingSpeedKmh)
        val backFuel = CityTravelCatalog.requiredFuelPercent(backKm)
        AlertDialog(
            onDismissRequest = { showReturnConfirm = false },
            containerColor = mono.card,
            titleContentColor = mono.ink,
            textContentColor = mono.muted,
            title = {
                Text(
                    text = "Return to ${journey.originCityName}?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
            },
            text = {
                Text(
                    text = "Turn around from your current position (${String.format(Locale.US, "%.1f", backKm)} km away)? Returning takes ${CityTravelCatalog.formatDurationHuman(backDur)} and needs ${String.format(Locale.US, "%.1f", backFuel)}% fuel.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReturnConfirm = false
                        onReturnJourney()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = mono.accentBg,
                        contentColor = mono.accentFg,
                    ),
                    modifier = Modifier.testTag("journey_confirm_return_button"),
                ) {
                    Text("Turn Around & Return", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReturnConfirm = false }) {
                    Text("Cancel", color = mono.ink, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    if (showRefuelSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showRefuelSheet = false },
            sheetState = sheetState,
            containerColor = mono.card,
            contentColor = mono.ink,
        ) {
            InTripRefuelSheetContent(
                carName = journey.carName,
                currentFuelPct = snapshot.fuelRemainingPct,
                walletCard = walletCard,
                isSignedIn = isSignedIn,
                isBusy = isBusy,
                mono = mono,
                onSignInClick = {
                    showRefuelSheet = false
                    onSignInClick()
                },
                onOpenTopUp = {
                    showRefuelSheet = false
                    onOpenTopUp()
                },
                onBuyFuel = onBuyFuel,
                onDone = { showRefuelSheet = false },
            )
        }
    }
}

@Composable
private fun InTripRefuelSheetContent(
    carName: String,
    currentFuelPct: Double,
    walletCard: WalletCard?,
    isSignedIn: Boolean,
    isBusy: Boolean,
    mono: MonoPalette,
    onSignInClick: () -> Unit,
    onOpenTopUp: () -> Unit,
    onBuyFuel: (fuel: TravelFuelSpec, percentToAdd: Double, onDone: (Boolean, String) -> Unit) -> Unit,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val fuels = CityTravelCatalog.fuels
    var selectedFuel by remember { mutableStateOf(fuels[1]) }
    val maxAdd = (100.0 - currentFuelPct).coerceAtLeast(0.0)
    var addPct by remember(currentFuelPct) {
        mutableDoubleStateOf(maxAdd.coerceAtMost(30.0).coerceAtLeast(if (maxAdd >= 10.0) 10.0 else maxAdd))
    }
    var verifyPhase by remember { mutableStateOf(PaymentVerificationPhase.IDLE) }
    var verifyError by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var inFlight by remember { mutableStateOf(false) }

    val clampedAdd = addPct.coerceIn(0.0, maxAdd)
    val costSperx = CityTravelCatalog.computeFuelCostSperx(selectedFuel, clampedAdd)
    val balance = walletCard?.sperxBalance ?: 0L
    val hasEnough = walletCard != null && balance >= costSperx

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Refuel $carName",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                )
                Text(
                    text = "Tank currently at ${String.format(Locale.US, "%.1f", currentFuelPct)}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )
            }
            Surface(shape = RoundedCornerShape(50), color = mono.pill) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_sperx_coin),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "$balance Sperx",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                }
            }
        }

        // Fuel selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            fuels.forEach { fuel ->
                val isSelected = selectedFuel.id == fuel.id
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { selectedFuel = fuel }
                        .padding(vertical = 4.dp),
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(fuel.imageUrl)
                            .crossfade(true)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build(),
                        contentDescription = fuel.name,
                        contentScale = ContentScale.Fit,
                        loading = { ShimmerSkeletonBox(modifier = Modifier.size(48.dp), shape = CircleShape) },
                        modifier = Modifier.size(50.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = fuel.name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) mono.ink else mono.muted,
                        maxLines = 1,
                    )
                    Text(
                        text = "${fuel.sperxPer10Pct} SPX",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = mono.muted,
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) mono.ink else Color.Transparent),
                    )
                }
            }
        }

        if (maxAdd <= 0.5) {
            Text(
                text = "Your tank is already full (100%)!",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = mono.ink,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Add +${clampedAdd.roundToInt()}% ${selectedFuel.name}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    Text(
                        text = "$costSperx Sperx",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                }
                Slider(
                    value = clampedAdd.toFloat(),
                    onValueChange = { addPct = it.toDouble().coerceIn(0.0, maxAdd) },
                    valueRange = 0f..maxAdd.toFloat().coerceAtLeast(1f),
                    colors = monoSliderColors(mono),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(10.0 to "+10%", 25.0 to "+25%", 50.0 to "+50%", maxAdd to "Full").forEach { (pct, label) ->
                        val target = pct.coerceAtMost(maxAdd)
                        val active = kotlin.math.abs(clampedAdd - target) < 0.8
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) mono.accentBg else mono.pill,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { addPct = target },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) mono.accentFg else mono.ink,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            if (!isSignedIn) {
                Button(
                    onClick = onSignInClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("Sign In to Buy Fuel", fontWeight = FontWeight.Bold)
                }
            } else if (!hasEnough && clampedAdd >= 1.0) {
                OutlinedButton(
                    onClick = onOpenTopUp,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, mono.ink),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Insufficient Balance • Top Up Sperx", fontWeight = FontWeight.Bold)
                }
            }

            Button(
                enabled = isSignedIn && clampedAdd >= 1.0 && hasEnough && !isBusy && !inFlight,
                onClick = {
                    if (inFlight || isBusy) return@Button
                    inFlight = true
                    verifyError = null
                    verifyPhase = PaymentVerificationPhase.VERIFYING
                    onBuyFuel(selectedFuel, clampedAdd) { ok, msg ->
                        inFlight = false
                        if (ok) {
                            successMessage = msg
                            verifyPhase = PaymentVerificationPhase.SUCCESS
                        } else {
                            verifyError = msg
                            verifyPhase = PaymentVerificationPhase.ERROR
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = mono.accentBg,
                    contentColor = mono.accentFg,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("in_trip_confirm_fuel_button"),
            ) {
                if (inFlight || isBusy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = mono.accentFg, modifier = Modifier.size(18.dp))
                } else {
                    Text("Buy Fuel • $costSperx Sperx", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    PaymentVerificationModal(
        phase = verifyPhase,
        title = "Refueling Vehicle",
        subtitle = "Adding fuel cleanly to your car's tank...",
        successTitle = "Refueled!",
        successSubtitle = successMessage ?: "Press Continue on the trip screen to resume.",
        errorMessage = verifyError,
        primaryButtonText = "Done",
        onDismiss = {
            val wasSuccess = verifyPhase == PaymentVerificationPhase.SUCCESS
            verifyPhase = PaymentVerificationPhase.IDLE
            if (wasSuccess) onDone()
        },
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun HighwayDriveWebViewCard(
    carImageUrl: String,
    speedKmh: Int,
    isPaused: Boolean,
    isOutOfFuel: Boolean,
    isStopped: Boolean,
    mono: MonoPalette,
) {
    val context = LocalContext.current
    val initialPausedParam = if (isPaused) "1" else "0"
    val baseAssetUrl = remember(carImageUrl, speedKmh) {
        "file:///android_asset/highway_drive.html?carUrl=${Uri.encode(carImageUrl)}&speed=$speedKmh&paused=$initialPausedParam"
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
    LaunchedEffect(isPaused) {
        delay(200L)
        runCatching {
            webView.evaluateJavascript("if(window.setDrivePaused)window.setDrivePaused(${if (isPaused) "true" else "false"});", null)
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
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { webView },
                update = { wv ->
                    if (wv.url.isNullOrBlank()) {
                        wv.loadUrl(baseAssetUrl)
                    } else {
                        runCatching {
                            wv.evaluateJavascript("if(window.setDrivePaused)window.setDrivePaused(${if (isPaused) "true" else "false"});", null)
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Warning sign beside the stopped car when Out of Fuel or Stopped
            if (isOutOfFuel) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFDC2626),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                        .testTag("journey_canvas_out_of_fuel_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Out of fuel",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "OUT OF FUEL",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                    }
                }
            } else if (isStopped) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                        .testTag("journey_canvas_stopped_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Car stopped",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "STOPPED",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                    }
                }
            }
        }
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
