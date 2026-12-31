package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.ActiveCityJourney
import com.example.data.CitySpec
import com.example.data.CityTravelCatalog
import com.example.data.TravelCarSpec
import com.example.data.TravelFuelSpec
import com.example.data.UserPreferences
import com.example.data.WalletCard
import com.example.ui.components.CountryIllustrationBadge
import com.example.ui.components.MonoPalette
import com.example.ui.components.PaymentVerificationModal
import com.example.ui.components.PaymentVerificationPhase
import com.example.ui.components.ProvideMonoTextSelection
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.components.monoSliderColors
import com.example.ui.components.rememberMonoPalette
import com.example.util.CountryCatalog
import com.example.util.SperxPricingHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private enum class CityTravelStep {
    CAR_GARAGE,
    CAR_CHECKOUT,
    FUEL_DEPOT,
    DESTINATION_PICKER,
}

private enum class GarageSubTab {
    MY_CARS,
    SHOWROOM,
}

@Composable
fun CityTravelFlowOverlay(
    countryCode: String,
    preferences: UserPreferences,
    walletCard: WalletCard?,
    isSignedIn: Boolean,
    isBusy: Boolean,
    cityCatalogLoadingCountry: String?,
    cityCatalogError: String?,
    onEnsureCountryCitiesLoaded: (forceRetry: Boolean) -> Unit,
    onSelectOwnedCar: (String) -> Unit,
    onPurchaseCar: (
        car: TravelCarSpec,
        payViaSmilesleepCard: Boolean,
        paidLabel: String,
        currencyCode: String,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onBuyFuel: (
        carId: String,
        fuel: TravelFuelSpec,
        percentToAdd: Double,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onStartJourney: (
        destination: CitySpec,
        onStarted: (ActiveCityJourney) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onPauseJourney: () -> Unit = {},
    onResumeJourney: (onError: (String) -> Unit) -> Unit = {},
    onReturnJourney: () -> Unit = {},
    onArrivalDetected: () -> Unit,
    onSignInClick: () -> Unit,
    onOpenTopUp: () -> Unit,
    onDismiss: () -> Unit,
    openActiveJourneyInitially: Boolean = false,
) {
    val mono = rememberMonoPalette()
    val context = LocalContext.current
    val code = countryCode.ifBlank { "US" }.uppercase()
    val countryName = remember(code, context) { CountryCatalog.nameForCode(code, context) }

    val activeJourney = remember(preferences.travelActiveJourneyJson) {
        ActiveCityJourney.fromJsonString(preferences.travelActiveJourneyJson)
    }
    val activeJourneyLocked = remember(activeJourney) {
        activeJourney != null && !activeJourney.computeSnapshot(System.currentTimeMillis()).hasArrived
    }

    var viewingJourneyScreen by remember(openActiveJourneyInitially, activeJourney?.id) {
        mutableStateOf(
            activeJourney != null && (openActiveJourneyInitially || activeJourneyLocked),
        )
    }

    if (viewingJourneyScreen && activeJourney != null) {
        CityTravelJourneyScreen(
            journey = activeJourney,
            walletCard = walletCard,
            isSignedIn = isSignedIn,
            isBusy = isBusy,
            onArrivalDetected = onArrivalDetected,
            onPauseJourney = onPauseJourney,
            onResumeJourney = onResumeJourney,
            onReturnJourney = onReturnJourney,
            onBuyFuel = { fuel, pct, onDone ->
                onBuyFuel(activeJourney.carId, fuel, pct, onDone)
            },
            onSignInClick = onSignInClick,
            onOpenTopUp = onOpenTopUp,
            onClose = onDismiss,
        )
        return
    }

    LaunchedEffect(code) {
        onEnsureCountryCitiesLoaded(false)
    }

    val cities = remember(code, preferences.travelCitiesCacheJson) {
        CityTravelCatalog.resolveCitiesForCountry(code, preferences.travelCitiesCacheJson)
    }
    val currentCityName = remember(code, preferences.travelCurrentCityByCountryJson, cities) {
        CityTravelCatalog.parseCurrentCityByCountry(preferences.travelCurrentCityByCountryJson)[code]
            ?.takeIf { it.isNotBlank() }
            ?: cities.firstOrNull()?.name.orEmpty()
    }
    val currentCity = remember(currentCityName, cities) {
        cities.firstOrNull { it.name.equals(currentCityName, ignoreCase = true) } ?: cities.firstOrNull()
    }

    val ownedCarIds = preferences.travelOwnedCarIds
    val fuelMap = remember(preferences.travelCarFuelJson) {
        CityTravelCatalog.parseCarFuelMap(preferences.travelCarFuelJson)
    }
    val selectedOwnedCar = remember(preferences.travelSelectedCarId, ownedCarIds) {
        val id = preferences.travelSelectedCarId.takeIf { it in ownedCarIds } ?: ownedCarIds.firstOrNull()
        id?.let { CityTravelCatalog.carById(it) }
    }

    var step by remember { mutableStateOf(CityTravelStep.CAR_GARAGE) }
    var checkoutCar by remember { mutableStateOf<TravelCarSpec?>(null) }
    var preparingDestination by remember { mutableStateOf<CitySpec?>(null) }
    var prepPhaseText by remember { mutableStateOf("") }
    var launchError by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        val dest = preparingDestination
        if (dest != null) {
            onStartJourney(
                dest,
                {
                    preparingDestination = null
                    viewingJourneyScreen = true
                },
                { err ->
                    preparingDestination = null
                    launchError = err
                },
            )
        }
    }

    LaunchedEffect(preparingDestination?.name) {
        val dest = preparingDestination ?: return@LaunchedEffect
        val carName = selectedOwnedCar?.name ?: "your car"
        prepPhaseText = "Inspecting $carName & fuel level..."
        delay(650L)
        prepPhaseText = "Plotting highway route to ${dest.name}..."
        delay(650L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return@LaunchedEffect
            }
        }
        onStartJourney(
            dest,
            {
                preparingDestination = null
                viewingJourneyScreen = true
            },
            { err ->
                preparingDestination = null
                launchError = err
            },
        )
    }

    BackHandler {
        when {
            preparingDestination != null -> Unit
            step == CityTravelStep.CAR_CHECKOUT -> step = CityTravelStep.CAR_GARAGE
            step == CityTravelStep.FUEL_DEPOT -> step = CityTravelStep.CAR_GARAGE
            step == CityTravelStep.DESTINATION_PICKER -> step = CityTravelStep.CAR_GARAGE
            else -> onDismiss()
        }
    }

    val isLoadingCities = cityCatalogLoadingCountry == code || (cities.isEmpty() && cityCatalogError.isNullOrBlank())

    ProvideMonoTextSelection(mono = mono) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(mono.bg)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .testTag("city_travel_root"),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
            ) {
                // Top Bar
                Surface(
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            enabled = preparingDestination == null,
                            onClick = {
                                when (step) {
                                    CityTravelStep.CAR_CHECKOUT,
                                    CityTravelStep.FUEL_DEPOT,
                                    CityTravelStep.DESTINATION_PICKER,
                                    -> step = CityTravelStep.CAR_GARAGE
                                    CityTravelStep.CAR_GARAGE -> onDismiss()
                                }
                            },
                            modifier = Modifier.testTag("city_travel_back_button"),
                        ) {
                            Icon(
                                imageVector = if (step == CityTravelStep.CAR_GARAGE) {
                                    Icons.Rounded.Close
                                } else {
                                    Icons.AutoMirrored.Rounded.ArrowBack
                                },
                                contentDescription = "Back",
                                tint = mono.ink,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Shift to another city?",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (currentCityName.isNotBlank()) {
                                    "$countryName • Currently in $currentCityName"
                                } else {
                                    countryName
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Sperx Balance Chip (tappable to Top Up)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mono.pill,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onOpenTopUp() }
                                .testTag("city_travel_sperx_chip"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_sperx_coin),
                                    contentDescription = "Sperx",
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = SperxPricingHelper.formatSperx(walletCard?.sperxBalance ?: 0L),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = mono.ink,
                                )
                            }
                        }
                    }
                }

                // Step / State Content
                when {
                    isLoadingCities -> {
                        CountryCityLoadingState(
                            countryCode = code,
                            countryName = countryName,
                            mono = mono,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    cities.isEmpty() && !cityCatalogError.isNullOrBlank() -> {
                        CountryCityErrorState(
                            countryName = countryName,
                            error = cityCatalogError,
                            mono = mono,
                            onRetry = { onEnsureCountryCitiesLoaded(true) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    else -> {
                        AnimatedContent(
                            targetState = step,
                            label = "city_travel_step",
                            modifier = Modifier.weight(1f),
                        ) { currentStep ->
                            when (currentStep) {
                                CityTravelStep.CAR_GARAGE -> CarGarageStepContent(
                                    ownedCarIds = ownedCarIds,
                                    selectedCarId = selectedOwnedCar?.id,
                                    fuelMap = fuelMap,
                                    activeJourney = activeJourney.takeIf { activeJourneyLocked },
                                    mono = mono,
                                    onSelectCar = { car -> onSelectOwnedCar(car.id) },
                                    onBuyCar = { car ->
                                        checkoutCar = car
                                        step = CityTravelStep.CAR_CHECKOUT
                                    },
                                    onUseCarForDestinations = { car ->
                                        if (!activeJourneyLocked) {
                                            onSelectOwnedCar(car.id)
                                            launchError = null
                                            step = CityTravelStep.DESTINATION_PICKER
                                        }
                                    },
                                    onOpenFuelDepot = { car ->
                                        if (activeJourneyLocked && activeJourney?.carId == car.id) {
                                            viewingJourneyScreen = true
                                        } else {
                                            if (!activeJourneyLocked) onSelectOwnedCar(car.id)
                                            launchError = null
                                            step = CityTravelStep.FUEL_DEPOT
                                        }
                                    },
                                    onOpenActiveJourney = { viewingJourneyScreen = true },
                                )
                                CityTravelStep.CAR_CHECKOUT -> {
                                    val targetCar = checkoutCar ?: CityTravelCatalog.cars.first()
                                    CityTravelCarCheckoutContent(
                                        car = targetCar,
                                        countryCode = code,
                                        walletCard = walletCard,
                                        isSignedIn = isSignedIn,
                                        isBusy = isBusy,
                                        mono = mono,
                                        onSignInClick = onSignInClick,
                                        onOpenTopUp = onOpenTopUp,
                                        onConfirmPurchase = { viaCard, paidLabel, curr, onDone ->
                                            onPurchaseCar(targetCar, viaCard, paidLabel, curr, onDone)
                                        },
                                        onBack = { step = CityTravelStep.CAR_GARAGE },
                                        onPurchased = {
                                            launchError = null
                                            step = if (activeJourneyLocked) {
                                                CityTravelStep.CAR_GARAGE
                                            } else {
                                                CityTravelStep.DESTINATION_PICKER
                                            }
                                        },
                                    )
                                }
                                CityTravelStep.FUEL_DEPOT -> {
                                    val activeCar = selectedOwnedCar ?: CityTravelCatalog.cars.first()
                                    val carFuel = (fuelMap[activeCar.id] ?: 0.0).coerceIn(0.0, 100.0)
                                    FuelDepotStepContent(
                                        car = activeCar,
                                        currentFuelPct = carFuel,
                                        walletCard = walletCard,
                                        isSignedIn = isSignedIn,
                                        isBusy = isBusy,
                                        mono = mono,
                                        onSignInClick = onSignInClick,
                                        onOpenTopUp = onOpenTopUp,
                                        onBuyFuel = { fuel, pct, onDone ->
                                            onBuyFuel(activeCar.id, fuel, pct, onDone)
                                        },
                                        onContinueDestinations = {
                                            launchError = null
                                            step = if (activeJourneyLocked) {
                                                CityTravelStep.CAR_GARAGE
                                            } else {
                                                CityTravelStep.DESTINATION_PICKER
                                            }
                                        },
                                    )
                                }
                                CityTravelStep.DESTINATION_PICKER -> {
                                    val activeCar = selectedOwnedCar ?: CityTravelCatalog.cars.first()
                                    val carFuel = (fuelMap[activeCar.id] ?: 0.0).coerceIn(0.0, 100.0)
                                    DestinationPickerStepContent(
                                        car = activeCar,
                                        currentFuelPct = carFuel,
                                        currentCity = currentCity,
                                        cities = cities,
                                        launchError = launchError,
                                        mono = mono,
                                        onOpenRefuel = { step = CityTravelStep.FUEL_DEPOT },
                                        onSwitchCar = { step = CityTravelStep.CAR_GARAGE },
                                        onSelectDestination = { dest ->
                                            launchError = null
                                            preparingDestination = dest
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Calm Animated Route Preparation Overlay
            if (preparingDestination != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {},
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier
                            .padding(24.dp)
                            .widthIn(max = 360.dp)
                            .fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            CircularProgressIndicator(
                                color = mono.ink,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(38.dp),
                            )
                            Text(
                                text = "Preparing Your Journey",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                            )
                            Text(
                                text = prepPhaseText,
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CountryCityLoadingState(
    countryCode: String,
    countryName: String,
    mono: MonoPalette,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "city_route_loader")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dash_phase",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CountryIllustrationBadge(countryCode = countryCode, size = 76.dp)
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Mapping Cities in $countryName",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = mono.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Fetching the capital and major highway cities with real road distances...",
            style = MaterialTheme.typography.bodyMedium,
            color = mono.muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(24.dp),
        ) {
            drawLine(
                color = mono.divider,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 6f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 16f), phase * 36f),
            )
            drawCircle(
                color = mono.ink,
                radius = 9f,
                center = Offset(size.width * phase, size.height / 2f),
            )
        }
    }
}

@Composable
private fun CountryCityErrorState(
    countryName: String,
    error: String,
    mono: MonoPalette,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = mono.pill,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = mono.ink, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Couldn't Load $countryName Cities",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = mono.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = error,
            style = MaterialTheme.typography.bodySmall,
            color = mono.muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
            modifier = Modifier
                .height(48.dp)
                .testTag("city_catalog_retry_button"),
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Retry", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CarGarageStepContent(
    ownedCarIds: Set<String>,
    selectedCarId: String?,
    fuelMap: Map<String, Double>,
    activeJourney: ActiveCityJourney?,
    mono: MonoPalette,
    onSelectCar: (TravelCarSpec) -> Unit,
    onBuyCar: (TravelCarSpec) -> Unit,
    onUseCarForDestinations: (TravelCarSpec) -> Unit,
    onOpenFuelDepot: (TravelCarSpec) -> Unit,
    onOpenActiveJourney: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cars = CityTravelCatalog.cars
    val ownedCars = remember(ownedCarIds) { cars.filter { it.id in ownedCarIds } }
    var subTab by remember(ownedCarIds.isEmpty()) {
        mutableStateOf(if (ownedCarIds.isNotEmpty()) GarageSubTab.MY_CARS else GarageSubTab.SHOWROOM)
    }
    val initialIndex = remember(selectedCarId) {
        val idx = cars.indexOfFirst { it.id == selectedCarId }
        if (idx >= 0) idx else 0
    }
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { cars.size })
    val currentCar = cars[pagerState.currentPage]
    val isOwned = currentCar.id in ownedCarIds
    val carFuel = (fuelMap[currentCar.id] ?: 0.0).coerceIn(0.0, 100.0)
    val carSwitchLocked = activeJourney != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Segmented Header: My Cars vs Showroom
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = mono.pill,
            border = BorderStroke(1.dp, mono.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    GarageSubTab.MY_CARS to "My Cars (${ownedCars.size})",
                    GarageSubTab.SHOWROOM to "Showroom (${cars.size})",
                ).forEach { (tab, label) ->
                    val active = subTab == tab
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) mono.card else Color.Transparent,
                        border = if (active) BorderStroke(1.dp, mono.divider) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { subTab = tab }
                            .testTag("garage_tab_${tab.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                ),
                                color = if (active) mono.ink else mono.muted,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        // Lock banner if journey in progress
        if (activeJourney != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.ink.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenActiveJourney() }
                    .testTag("garage_active_trip_lock_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(shape = CircleShape, color = mono.accentBg, modifier = Modifier.size(38.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = mono.accentFg, modifier = Modifier.size(19.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Active Trip • Car Switching Locked",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                        Text(
                            text = "${activeJourney.carName}: ${activeJourney.fromCity} → ${activeJourney.toCity}. Tap to open.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Open trip", tint = mono.ink)
                }
            }
        }

        if (subTab == GarageSubTab.MY_CARS) {
            if (ownedCars.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(shape = CircleShape, color = mono.pill, modifier = Modifier.size(58.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = mono.ink, modifier = Modifier.size(28.dp))
                            }
                        }
                        Text(
                            text = "No Cars in Your Garage Yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                        Text(
                            text = "Browse the Car Showroom to buy your first luxury car using Sperx or card.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = { subTab = GarageSubTab.SHOWROOM },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("my_cars_empty_browse_button"),
                        ) {
                            Text("Browse Showroom", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                ownedCars.forEach { car ->
                    val isSelected = car.id == selectedCarId
                    val isTripCar = activeJourney?.carId == car.id
                    val liveSnap = activeJourney?.takeIf { it.carId == car.id }?.computeSnapshot(System.currentTimeMillis())
                    val thisFuel = (liveSnap?.fuelRemainingPct ?: (fuelMap[car.id] ?: 0.0)).coerceIn(0.0, 100.0)

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = mono.card,
                        border = BorderStroke(
                            width = if (isSelected || isTripCar) 1.6.dp else 1.dp,
                            color = if (isSelected || isTripCar) mono.ink else mono.divider,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("my_car_card_${car.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(car.imageUrl)
                                        .crossfade(true)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .build(),
                                    contentDescription = car.name,
                                    contentScale = ContentScale.Fit,
                                    loading = {
                                        ShimmerSkeletonBox(modifier = Modifier.size(92.dp, 62.dp), shape = RoundedCornerShape(12.dp))
                                    },
                                    modifier = Modifier.size(96.dp, 66.dp),
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = car.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = mono.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (isTripCar) {
                                            Surface(shape = RoundedCornerShape(50), color = mono.accentBg) {
                                                Text(
                                                    text = "On Trip",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                                    color = mono.accentFg,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        } else if (isSelected) {
                                            Surface(shape = RoundedCornerShape(50), color = mono.pill) {
                                                Text(
                                                    text = "Active",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                                    color = mono.ink,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${car.brand} • ${car.cruisingSpeedKmh} km/h",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mono.muted,
                                    )
                                }
                            }

                            // Per-car fuel gauge
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Fuel Tank",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mono.muted,
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", thisFuel)}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (thisFuel <= 10.0) Color(0xFFDC2626) else mono.ink,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (thisFuel / 100.0).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = if (thisFuel <= 10.0) Color(0xFFDC2626) else mono.ink,
                                    trackColor = mono.pill,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenFuelDepot(car) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, mono.divider),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("my_car_refuel_${car.id}"),
                                ) {
                                    Icon(Icons.Rounded.LocalGasStation, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Refuel", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }

                                if (isTripCar) {
                                    Button(
                                        onClick = onOpenActiveJourney,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .height(48.dp),
                                    ) {
                                        Text("Open Trip", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    }
                                } else {
                                    Button(
                                        enabled = !carSwitchLocked,
                                        onClick = {
                                            onSelectCar(car)
                                            onUseCarForDestinations(car)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = mono.accentBg,
                                            contentColor = mono.accentFg,
                                            disabledContainerColor = mono.pill,
                                            disabledContentColor = mono.muted,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .height(48.dp)
                                            .testTag("my_car_drive_${car.id}"),
                                    ) {
                                        Text(
                                            text = if (carSwitchLocked) "Locked" else if (isSelected) "Drive This Car" else "Select & Drive",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Buy another car CTA
                if (ownedCars.size < cars.size) {
                    OutlinedButton(
                        onClick = { subTab = GarageSubTab.SHOWROOM },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, mono.divider),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("my_cars_buy_another_button"),
                    ) {
                        Icon(Icons.Rounded.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buy Another Car in Showroom", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Car Showroom",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                )
                Text(
                    text = "${ownedCarIds.size} of ${cars.size} cars owned",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    enabled = pagerState.currentPage > 0,
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
                    },
                    modifier = Modifier.testTag("garage_prev_car"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous car",
                        tint = if (pagerState.currentPage > 0) mono.ink else mono.muted,
                    )
                }
                IconButton(
                    enabled = pagerState.currentPage < cars.lastIndex,
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(cars.lastIndex)) }
                    },
                    modifier = Modifier.testTag("garage_next_car"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next car",
                        tint = if (pagerState.currentPage < cars.lastIndex) mono.ink else mono.muted,
                    )
                }
            }
        }

        // Pure borderless / boxless transparent car HorizontalPager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .testTag("garage_car_pager"),
        ) { page ->
            val car = cars[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(car.imageUrl)
                        .crossfade(true)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .build(),
                    contentDescription = car.name,
                    contentScale = ContentScale.Fit,
                    loading = {
                        ShimmerSkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(130.dp),
                            shape = RoundedCornerShape(18.dp),
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Dot Indicators
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(cars.size) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .height(7.dp)
                        .width(if (active) 22.dp else 7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) mono.ink else mono.divider)
                        .clickable { scope.launch { pagerState.animateScrollToPage(idx) } },
                )
            }
        }

        // Active Car Spec Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentCar.brand.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = mono.muted,
                        )
                        Text(
                            text = currentCar.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isOwned) mono.accentBg else mono.pill,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (isOwned) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = mono.accentFg,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Owned",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = mono.accentFg,
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_sperx_coin),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "${SperxPricingHelper.formatSperx(currentCar.sperxPrice)} Sperx",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = mono.ink,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = currentCar.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = mono.pill,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = mono.ink, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${currentCar.cruisingSpeedKmh} km/h",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = mono.pill,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.LocalGasStation, contentDescription = null, tint = mono.ink, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isOwned) "${carFuel.roundToInt()}% Fuel" else "${currentCar.tankLiters} L Tank",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                        }
                    }
                }
            }
        }

        // Actions
        if (isOwned) {
            Button(
                enabled = !carSwitchLocked || activeJourney?.carId == currentCar.id,
                onClick = {
                    if (activeJourney?.carId == currentCar.id) {
                        onOpenActiveJourney()
                    } else {
                        onUseCarForDestinations(currentCar)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = mono.accentBg,
                    contentColor = mono.accentFg,
                    disabledContainerColor = mono.pill,
                    disabledContentColor = mono.muted,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("garage_choose_destination_button"),
            ) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        activeJourney?.carId == currentCar.id -> "Open Active Trip"
                        carSwitchLocked -> "Car Locked During Active Trip"
                        else -> "Drive This Car • Choose Destination"
                    },
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = { onOpenFuelDepot(currentCar) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, mono.divider),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("garage_refuel_button"),
            ) {
                Icon(Icons.Rounded.LocalGasStation, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("Refuel (${carFuel.roundToInt()}% full)", fontWeight = FontWeight.Bold)
            }
        } else {
            Button(
                onClick = { onBuyCar(currentCar) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("garage_buy_car_button"),
            ) {
                Text(
                    text = "Buy ${currentCar.name} • ${SperxPricingHelper.formatSperx(currentCar.sperxPrice)} Sperx",
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FuelDepotStepContent(
    car: TravelCarSpec,
    currentFuelPct: Double,
    walletCard: WalletCard?,
    isSignedIn: Boolean,
    isBusy: Boolean,
    mono: MonoPalette,
    onSignInClick: () -> Unit,
    onOpenTopUp: () -> Unit,
    onBuyFuel: (fuel: TravelFuelSpec, percentToAdd: Double, onDone: (Boolean, String) -> Unit) -> Unit,
    onContinueDestinations: () -> Unit,
) {
    val context = LocalContext.current
    val fuels = CityTravelCatalog.fuels
    var selectedFuel by remember { mutableStateOf(fuels[1]) } // Gasoline default
    val maxAdd = (100.0 - currentFuelPct).coerceAtLeast(0.0)
    var addPct by remember(currentFuelPct) {
        mutableDoubleStateOf(maxAdd.coerceAtMost(20.0))
    }
    var verifyPhase by remember { mutableStateOf(PaymentVerificationPhase.IDLE) }
    var verifyError by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var fuelPurchaseInFlight by remember { mutableStateOf(false) }

    val clampedAdd = addPct.coerceIn(0.0, maxAdd)
    val costSperx = CityTravelCatalog.computeFuelCostSperx(selectedFuel, clampedAdd)
    val balance = walletCard?.sperxBalance ?: 0L
    val hasEnough = walletCard != null && balance >= costSperx
    val effectiveBusy = isBusy || fuelPurchaseInFlight

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Car PNG (no border/box)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            contentAlignment = Alignment.Center,
        ) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(car.imageUrl)
                    .crossfade(true)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build(),
                contentDescription = car.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Current Tank Meter
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${car.name} Tank",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", currentFuelPct)}% / 100%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                }
                LinearProgressIndicator(
                    progress = { (currentFuelPct / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = mono.ink,
                    trackColor = mono.pill,
                )
            }
        }

        Text(
            text = "Choose Fuel Type",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = mono.ink,
        )

        // All 5 transparent fuel PNGs cleanly displayed with NO box and NO hover card background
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
                        .padding(vertical = 4.dp)
                        .testTag("fuel_option_${fuel.id}"),
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(fuel.imageUrl)
                            .crossfade(true)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build(),
                        contentDescription = fuel.name,
                        contentScale = ContentScale.Fit,
                        loading = {
                            ShimmerSkeletonBox(modifier = Modifier.size(54.dp), shape = CircleShape)
                        },
                        modifier = Modifier.size(58.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = fuel.name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) mono.ink else mono.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${fuel.sperxPer10Pct} SPX/10%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = mono.muted,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) mono.ink else Color.Transparent),
                    )
                }
            }
        }

        if (maxAdd <= 0.05) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = mono.pill,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Your tank is already at 100% capacity. You're ready to drive!",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = mono.ink,
                    modifier = Modifier.padding(14.dp),
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Add ${clampedAdd.roundToInt()}% ${selectedFuel.name}",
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
                        listOf(10.0 to "+10%", 25.0 to "+25%", 50.0 to "+50%", maxAdd to "Fill 100%").forEach { (pct, label) ->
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
                    Text("Sign In with Google to Buy Fuel", fontWeight = FontWeight.Bold)
                }
            } else if (!hasEnough && clampedAdd > 0.0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFDC2626).copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Insufficient balance ($balance Sperx). Need $costSperx Sperx.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = mono.ink,
                        )
                        OutlinedButton(
                            onClick = onOpenTopUp,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, mono.ink),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("fuel_topup_button"),
                        ) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Top Up Sperx", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Button(
                enabled = isSignedIn && clampedAdd >= 1.0 && hasEnough && !effectiveBusy,
                onClick = {
                    if (fuelPurchaseInFlight || isBusy) return@Button
                    fuelPurchaseInFlight = true
                    verifyError = null
                    verifyPhase = PaymentVerificationPhase.VERIFYING
                    onBuyFuel(selectedFuel, clampedAdd) { ok, msg ->
                        fuelPurchaseInFlight = false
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
                    disabledContainerColor = mono.pill,
                    disabledContentColor = mono.muted,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("fuel_confirm_buy_button"),
            ) {
                if (effectiveBusy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = mono.accentFg, modifier = Modifier.size(18.dp))
                } else {
                    Text("Buy Fuel • $costSperx Sperx", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        OutlinedButton(
            onClick = onContinueDestinations,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, mono.divider),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("fuel_continue_destinations_button"),
        ) {
            Text("Continue to Destinations", fontWeight = FontWeight.Bold)
        }
    }

    PaymentVerificationModal(
        phase = verifyPhase,
        title = "Refueling Vehicle",
        subtitle = "Completing Sperx payment and filling your tank...",
        successTitle = "Tank Refueled!",
        successSubtitle = successMessage ?: "Your car is ready for the highway.",
        errorMessage = verifyError,
        primaryButtonText = "Great",
        onDismiss = { verifyPhase = PaymentVerificationPhase.IDLE },
    )
}

@Composable
private fun DestinationPickerStepContent(
    car: TravelCarSpec,
    currentFuelPct: Double,
    currentCity: CitySpec?,
    cities: List<CitySpec>,
    launchError: String?,
    mono: MonoPalette,
    onOpenRefuel: () -> Unit,
    onSwitchCar: () -> Unit,
    onSelectDestination: (CitySpec) -> Unit,
) {
    val destinations = remember(cities, currentCity) {
        if (currentCity == null) cities else cities.filterNot { it.name.equals(currentCity.name, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "dest_header_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${car.name} • ${car.cruisingSpeedKmh} km/h",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                            )
                            Text(
                                text = "From ${currentCity?.name ?: "Capital"} • Fuel ${String.format(Locale.US, "%.1f", currentFuelPct)}% (1% per 10 km)",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenRefuel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, mono.divider),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dest_refuel_button"),
                        ) {
                            Icon(Icons.Rounded.LocalGasStation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Refuel",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = onSwitchCar,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, mono.divider),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dest_change_car_button"),
                        ) {
                            Icon(Icons.Rounded.DirectionsCar, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Change Car",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (!launchError.isNullOrBlank()) {
            item(key = "dest_error") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFDC2626).copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                        Text(
                            text = launchError,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = mono.ink,
                        )
                    }
                }
            }
        }

        item(key = "dest_title") {
            Text(
                text = "Select Destination City",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = mono.ink,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        items(destinations, key = { it.name }) { city ->
            val distanceKm = if (currentCity != null) CityTravelCatalog.roadDistanceKm(currentCity, city) else 120.0
            val reqFuel = CityTravelCatalog.requiredFuelPercent(distanceKm)
            val durationMs = CityTravelCatalog.estimatedDurationMs(distanceKm, car.cruisingSpeedKmh)
            val enoughFuel = currentFuelPct + 0.001 >= reqFuel

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectDestination(city) }
                    .testTag("dest_city_${city.name.lowercase().replace(" ", "_")}"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = mono.pill,
                        modifier = Modifier.size(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = mono.ink, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = city.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                            )
                            if (city.isCapital) {
                                Surface(shape = RoundedCornerShape(50), color = mono.pill) {
                                    Text(
                                        text = "Capital",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                        color = mono.ink,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        if (city.tagline.isNotBlank()) {
                            Text(
                                text = city.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "${String.format(Locale.US, "%.1f", distanceKm)} km • ${CityTravelCatalog.formatDurationHuman(durationMs)} • Uses ${String.format(Locale.US, "%.1f", reqFuel)}% fuel",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (enoughFuel) mono.ink else Color(0xFFB45309),
                        )
                        if (!enoughFuel) {
                            Text(
                                text = "Low tank (${String.format(Locale.US, "%.0f", currentFuelPct)}%) — stops mid-way until refueled",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = Color(0xFFDC2626),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = mono.accentBg,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Drive",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = mono.accentFg,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = mono.accentFg,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
