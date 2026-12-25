package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SmileTheme
import com.example.util.SubscriptionPricingHelper
import kotlinx.coroutines.delay
import java.util.Locale

private const val URL_SERVER_CHOOSING_ICON =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq0Qp8zpCnd5jorZ9esaYGluc4JEPVk8Btf0q6"
private const val URL_SERVER_CELEBRATION_GIF =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqLiSPJ2ogT7Me34H1vPOVAjoqmRfywcDtCdNI"
private const val URL_SERVER_PLACE_FOUND_GIF =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqonaNTnyDI9gpPCKZY2vnb3oVdhOiW7LmEeGQ"
private const val URL_SERVER_PLANE_GIF =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq8I9DpMMX3JHnGuyUwQ91lBfoW5vit0a2eYRm"
private const val URL_SERVER_LOADING_CLIP =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqS6dm5HcIQvHs6LVJ3fMpRx2ClSeFano5Twb4"

private val FEATURED_COMING_SOON = listOf(
    "EG" to "Egypt",
    "DE" to "Germany",
    "RU" to "Russia",
    "FR" to "France",
    "IT" to "Italy",
)

@Composable
fun HomeServerOnboardingModal(
    isMandatory: Boolean,
    currentHomeCode: String,
    preferredCountryCode: String,
    countryMemberCounts: Map<String, Int>,
    isProActive: Boolean,
    onConfirmServer: (countryCode: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onCompleted: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    // Non-skippable during mandatory initial onboarding
    BackHandler(enabled = true) {
        if (!isMandatory) onDismiss()
    }

    val countries = remember { SubscriptionPricingHelper.SUPPORTED_COUNTRIES }
    val defaultLocalCode = remember(currentHomeCode, preferredCountryCode) {
        val candidates = listOf(
            currentHomeCode.uppercase(),
            preferredCountryCode.uppercase(),
            Locale.getDefault().country.uppercase(),
        )
        candidates.firstOrNull { code ->
            code.isNotBlank() && countries.any { it.countryCode.equals(code, ignoreCase = true) }
        } ?: countries.firstOrNull()?.countryCode ?: "US"
    }

    var selectedCode by remember(defaultLocalCode) { mutableStateOf(defaultLocalCode) }
    var stage by remember { mutableIntStateOf(0) } // 0=Picker, 1=Celebration+PlaceFound, 2=Plane, 3=EyeOpenReveal
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedCountry = remember(selectedCode) {
        SubscriptionPricingHelper.pricingFor(selectedCode)
    }

    val pendingComingSoon = remember(countries) {
        FEATURED_COMING_SOON.filter { (code, _) ->
            countries.none { it.countryCode.equals(code, ignoreCase = true) }
        }.map { it.second }
    }

    // Prefetch confirmation GIFs so transitions play instantaneously
    LaunchedEffect(Unit) {
        CosmeticMediaSupport.fetchRawFile(context, URL_SERVER_CELEBRATION_GIF)
        CosmeticMediaSupport.fetchRawFile(context, URL_SERVER_PLACE_FOUND_GIF)
        CosmeticMediaSupport.fetchRawFile(context, URL_SERVER_PLANE_GIF)
    }

    val eyeOpenAnim = remember { Animatable(0f) }
    LaunchedEffect(stage) {
        when (stage) {
            1 -> {
                delay(2400L)
                stage = 2
            }
            2 -> {
                delay(2500L)
                stage = 3
            }
            3 -> {
                eyeOpenAnim.snapTo(0f)
                eyeOpenAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                )
                onCompleted()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (stage == 3) Color.Transparent else MaterialTheme.colorScheme.background,
            )
            .testTag("home_server_onboarding_modal"),
    ) {
        when (stage) {
            0 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .widthIn(max = 600.dp)
                        .align(Alignment.Center),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(smile.blueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isMandatory) "Choose Your Home" else "Switch Home Server",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                        )
                        if (!isMandatory) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("home_server_close_btn"),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close server picker")
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "hero_intro") {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = smile.cardSurface,
                                border = BorderStroke(1.dp, smile.divider),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "Before you enjoy the experience, choose the home where you will stay!",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            lineHeight = 28.sp,
                                        ),
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(136.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(smile.blueSoft.copy(alpha = 0.65f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AnimatedCosmeticImage(
                                            source = URL_SERVER_LOADING_CLIP,
                                            contentDescription = "Choose home server globe",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize().padding(8.dp),
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (pendingComingSoon.isNotEmpty()) smile.amberSoft else smile.successSoft,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = if (pendingComingSoon.isNotEmpty()) {
                                                "Famous regions opening soon: ${pendingComingSoon.joinToString(", ")}"
                                            } else {
                                                "All famous global regions are now open for you!"
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (pendingComingSoon.isNotEmpty()) smile.amberIcon else smile.successIcon,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                        items(countries, key = { it.countryCode }) { country ->
                            val isSelected = selectedCode.equals(country.countryCode, ignoreCase = true)
                            val memberCount = countryMemberCounts[country.countryCode.uppercase()] ?: 0
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) smile.blueSoft else smile.cardSurface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.8.dp else 1.dp,
                                    color = if (isSelected) primary else smile.divider,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        selectedCode = country.countryCode
                                        errorMsg = null
                                    }
                                    .testTag("home_server_option_${country.countryCode.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    CountryIllustrationBadge(
                                        countryCode = country.countryCode,
                                        size = 44.dp,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = country.countryName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        MemberCountBadge(count = memberCount)
                                    }
                                    if (isSelected) {
                                        CachedLogoImage(
                                            url = URL_SERVER_CHOOSING_ICON,
                                            contentDescription = "Selected home",
                                            shape = CircleShape,
                                            modifier = Modifier.size(34.dp),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(smile.mutedPill),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Sticky bottom confirm footer
                    Surface(
                        color = smile.cardSurface,
                        shadowElevation = 6.dp,
                        border = BorderStroke(0.8.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!errorMsg.isNullOrBlank()) {
                                Text(
                                    text = errorMsg!!,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = smile.coralIcon,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (!isMandatory && !isProActive) {
                                Text(
                                    text = "Free accounts have a 5-day cooldown between server switches. Pro switches instantly.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Button(
                                onClick = {
                                    errorMsg = null
                                    onConfirmServer(selectedCode) { ok, msg ->
                                        if (ok) {
                                            stage = 1
                                        } else {
                                            errorMsg = msg
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("home_server_confirm_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Stay in ${selectedCountry.countryName}",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                // Stage 1: Center one-shot "Place found" GIF + bottom transparent celebration GIF
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                if (smile.isNight) listOf(Color(0xFF071120), Color(0xFF0F213B))
                                else listOf(Color(0xFFF0F9FF), Color(0xFFE0F2FE)),
                            ),
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        OneShotGifPlayer(
                            url = URL_SERVER_PLACE_FOUND_GIF,
                            onFinished = { /* advanced smoothly by LaunchedEffect */ },
                            contentDescription = "Place found",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(220.dp),
                        )
                        Text(
                            text = "You are in ${selectedCountry.countryName}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        CountryIllustrationBadge(countryCode = selectedCountry.countryCode, size = 48.dp)
                    }

                    AnimatedCosmeticImage(
                        source = URL_SERVER_CELEBRATION_GIF,
                        contentDescription = "Celebration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(210.dp),
                    )
                }
            }

            2 -> {
                // Stage 2: Full-screen plane GIF with intelligent square aspect ratio + message
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0B1933), Color(0xFF1E3A8A), Color(0xFF0F172A)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        OneShotGifPlayer(
                            url = URL_SERVER_PLANE_GIF,
                            onFinished = { /* advanced by LaunchedEffect */ },
                            contentDescription = "Flying to your home",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(28.dp)),
                        )
                        Text(
                            text = "Taking you to your home...",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            3 -> {
                // Stage 3: Smooth eye-open reveal splitting open top & bottom shutters into Home
                val open = eyeOpenAnim.value
                val shutterFraction = ((1f - open) * 0.5f).coerceIn(0f, 0.5f)
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .fillMaxSize(shutterFraction.coerceAtLeast(0.001f))
                            .graphicsLayer { alpha = (1f - open).coerceIn(0f, 1f) }
                            .background(Color(0xFF060B18)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxSize(shutterFraction.coerceAtLeast(0.001f))
                            .graphicsLayer { alpha = (1f - open).coerceIn(0f, 1f) }
                            .background(Color(0xFF060B18)),
                    )
                }
            }
        }
    }
}
