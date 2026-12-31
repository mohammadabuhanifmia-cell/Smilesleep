package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.SperxReceiptData
import com.example.data.WALLET_CARD_CREATION_GIF_URL
import com.example.data.WALLET_CARD_GUIDE_SLIDES
import com.example.data.WALLET_CARD_INTRO_ANIM_URL
import com.example.data.WalletCard
import com.example.data.WalletTransaction
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.CardBitmapExporter
import com.example.ui.components.CardSecuritySetupOverlay
import com.example.ui.components.CardUnlockOverlay
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.FlippableSmilesleepCard
import com.example.ui.components.OneShotGifPlayer
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.components.SperxReceiptOverlay
import com.example.ui.components.SperxTopUpScreen
import com.example.ui.components.rememberMonoPalette
import com.example.util.SperxPricingHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PaymentMethodStep {
    LIST,
    INTRO,
    SLIDES,
    SECURITY_SETUP,
    CREATING_GIF,
    CARD_READY,
    UNLOCK_GATE,
    DASHBOARD,
    TOP_UP,
    HISTORY,
}

@Composable
fun PaymentMethodsOverlay(
    isSignedIn: Boolean,
    holderNameDefault: String,
    countryCode: String,
    walletCard: WalletCard?,
    transactions: List<WalletTransaction>,
    paymentControls: com.example.data.PaymentControlFlags = com.example.data.PaymentControlFlags(),
    isBusy: Boolean,
    onCreateCard: (
        holderName: String,
        lockType: String,
        secret: String,
        faceEnabled: Boolean,
        fingerprintEnabled: Boolean,
        onDone: (Result<WalletCard>) -> Unit,
    ) -> Unit,
    onPerformTopUp: (
        sperxAmount: Long,
        paymentMethodLabel: String,
        totalPaidLabel: String,
        currencyCode: String,
        onDone: (Result<WalletTransaction>) -> Unit,
    ) -> Unit,
    onSignInClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val mono = rememberMonoPalette()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableStateOf(PaymentMethodStep.LIST) }
    var newlyCreatedCard by remember { mutableStateOf<WalletCard?>(null) }
    var creatingGifDone by remember { mutableStateOf(false) }
    var creatingSaveDone by remember { mutableStateOf(false) }
    var creatingError by remember { mutableStateOf<String?>(null) }
    var activeReceipt by remember { mutableStateOf<SperxReceiptData?>(null) }

    val activeCard = walletCard ?: newlyCreatedCard

    // Automatically transition to Card Ready as soon as BOTH GIF finishes and Firestore save succeeds
    LaunchedEffect(creatingGifDone, creatingSaveDone, step) {
        if (step == PaymentMethodStep.CREATING_GIF && creatingGifDone && creatingSaveDone && activeCard != null) {
            step = PaymentMethodStep.CARD_READY
        }
    }

    BackHandler {
        when {
            activeReceipt != null -> activeReceipt = null
            step == PaymentMethodStep.LIST -> onDismiss()
            step == PaymentMethodStep.CREATING_GIF -> Unit
            step == PaymentMethodStep.TOP_UP -> step = PaymentMethodStep.DASHBOARD
            step == PaymentMethodStep.HISTORY -> step = PaymentMethodStep.DASHBOARD
            step == PaymentMethodStep.SLIDES -> step = PaymentMethodStep.INTRO
            step == PaymentMethodStep.SECURITY_SETUP -> step = PaymentMethodStep.SLIDES
            else -> step = PaymentMethodStep.LIST
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .testTag("payment_methods_overlay"),
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "payment_methods_step",
        ) { curStep ->
            when (curStep) {
                PaymentMethodStep.LIST -> {
                    PaymentMethodsListPage(
                        isSignedIn = isSignedIn,
                        walletCard = activeCard,
                        onOpenCreditCard = {
                            if (!isSignedIn) {
                                onSignInClick()
                            } else if (activeCard == null) {
                                step = PaymentMethodStep.INTRO
                            } else {
                                step = PaymentMethodStep.UNLOCK_GATE
                            }
                        },
                        onClose = onDismiss,
                    )
                }

                PaymentMethodStep.INTRO -> {
                    CardIntroPage(
                        holderName = holderNameDefault,
                        onUnderstand = { step = PaymentMethodStep.SLIDES },
                        onBack = { step = PaymentMethodStep.LIST },
                    )
                }

                PaymentMethodStep.SLIDES -> {
                    CardGuideSlidesPage(
                        onGetCard = { step = PaymentMethodStep.SECURITY_SETUP },
                        onBack = { step = PaymentMethodStep.INTRO },
                    )
                }

                PaymentMethodStep.SECURITY_SETUP -> {
                    CardSecuritySetupOverlay(
                        onComplete = { lockType, secret, faceEnabled, fingerprintEnabled ->
                            creatingGifDone = false
                            creatingSaveDone = false
                            creatingError = null
                            step = PaymentMethodStep.CREATING_GIF
                            onCreateCard(
                                holderNameDefault.ifBlank { "Smilesleep Member" },
                                lockType,
                                secret,
                                faceEnabled,
                                fingerprintEnabled,
                            ) { res ->
                                res.onSuccess { card ->
                                    newlyCreatedCard = card
                                    creatingSaveDone = true
                                }.onFailure { err ->
                                    creatingError = err.message ?: "Could not create your card."
                                    step = PaymentMethodStep.SECURITY_SETUP
                                    Toast.makeText(context, creatingError, Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        onDismiss = { step = PaymentMethodStep.SLIDES },
                    )
                }

                PaymentMethodStep.CREATING_GIF -> {
                    // Full-screen GIF animation only (with skeleton while loading)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White)
                            .testTag("card_creating_gif_screen"),
                        contentAlignment = Alignment.Center,
                    ) {
                        var gifLoaded by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            delay(250L)
                            gifLoaded = true
                        }
                        if (!gifLoaded) {
                            ShimmerSkeletonBox(modifier = Modifier.fillMaxSize())
                        }
                        OneShotGifPlayer(
                            url = WALLET_CARD_CREATION_GIF_URL,
                            onFinished = { creatingGifDone = true },
                            contentDescription = "Creating your Smilesleep Credit Card",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                        )
                    }
                }

                PaymentMethodStep.CARD_READY -> {
                    val card = activeCard
                    if (card != null) {
                        CardReadyCelebrationPage(
                            card = card,
                            onDownloadCard = {
                                scope.launch {
                                    val front = CardBitmapExporter.renderCardFrontBitmap(
                                        context, card.holderName, card.cardNumber, card.expiry, card.sperxBalance,
                                        outWidth = 1965, outHeight = 1083,
                                    )
                                    val back = CardBitmapExporter.renderCardBackBitmap(
                                        context, card.holderName, card.cvv, revealCvv = true,
                                        outWidth = 1965, outHeight = 1083,
                                    )
                                    val r1 = CardBitmapExporter.saveBitmapToGallery(context, front, "Smilesleep_Card_Front_${card.last4}.png")
                                    val r2 = CardBitmapExporter.saveBitmapToGallery(context, back, "Smilesleep_Card_Back_${card.last4}.png")
                                    front.recycle()
                                    back.recycle()
                                    if (r1.isSuccess && r2.isSuccess) {
                                        Toast.makeText(context, "Front & Back card PNGs saved to Pictures/Smilesleep", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Could not save card images.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onContinue = { step = PaymentMethodStep.DASHBOARD },
                        )
                    }
                }

                PaymentMethodStep.UNLOCK_GATE -> {
                    val card = activeCard
                    if (card != null) {
                        CardUnlockOverlay(
                            walletCard = card,
                            title = "Enter Credit Card Dashboard",
                            subtitle = "Verify your identity to access your card & Sperx balance",
                            onUnlocked = { step = PaymentMethodStep.DASHBOARD },
                            onCancel = { step = PaymentMethodStep.LIST },
                        )
                    }
                }

                PaymentMethodStep.DASHBOARD -> {
                    val card = activeCard
                    if (card != null) {
                        CardDashboardPage(
                            card = card,
                            onClose = onDismiss,
                            onOpenHistory = { step = PaymentMethodStep.HISTORY },
                            onOpenTopUp = { step = PaymentMethodStep.TOP_UP },
                        )
                    }
                }

                PaymentMethodStep.TOP_UP -> {
                    val card = activeCard
                    if (card != null) {
                        SperxTopUpScreen(
                            walletCard = card,
                            initialCountryCode = countryCode,
                            paymentControls = paymentControls,
                            isProcessing = isBusy,
                            onPerformTopUp = onPerformTopUp,
                            onReceiptReady = { receipt ->
                                activeReceipt = receipt
                                step = PaymentMethodStep.DASHBOARD
                            },
                            onDismiss = { step = PaymentMethodStep.DASHBOARD },
                        )
                    }
                }

                PaymentMethodStep.HISTORY -> {
                    WalletHistoryPage(
                        transactions = transactions,
                        holderName = activeCard?.holderName ?: holderNameDefault,
                        onOpenReceipt = { tx ->
                            if (tx.isTopUp) {
                                activeReceipt = SperxReceiptData(
                                    txCode = tx.txCode,
                                    holderName = activeCard?.holderName ?: holderNameDefault,
                                    paymentMethodLabel = tx.paymentMethodLabel,
                                    timestampMs = tx.createdAt,
                                    previousBalance = tx.previousBalance,
                                    sperxBought = tx.amountDelta,
                                    newBalance = tx.newBalance,
                                    totalPaidLabel = tx.totalPaidLabel,
                                )
                            }
                        },
                        onBack = { step = PaymentMethodStep.DASHBOARD },
                    )
                }
            }
        }

        activeReceipt?.let { receipt ->
            SperxReceiptOverlay(
                receipt = receipt,
                onDismiss = { activeReceipt = null },
            )
        }
    }
}

@Composable
private fun PaymentMethodsListPage(
    isSignedIn: Boolean,
    walletCard: WalletCard?,
    onOpenCreditCard: () -> Unit,
    onClose: () -> Unit,
) {
    val mono = rememberMonoPalette()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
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
                    IconButton(onClick = onClose, modifier = Modifier.testTag("payment_methods_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = mono.ink)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Payment Methods",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                        Text(
                            text = "Manage your digital wallet and cards",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenCreditCard)
                        .testTag("payment_method_smilesleep_card_row"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF08286E),
                            modifier = Modifier.size(52.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CreditCard,
                                    contentDescription = "Smilesleep Credit Card",
                                    tint = Color(0xFFF7DC91),
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Smilesleep Credit Card",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = when {
                                    !isSignedIn -> "Sign in with Google to activate"
                                    walletCard != null -> "•••• ${walletCard.last4}  •  ${SperxPricingHelper.formatSperx(walletCard.sperxBalance)} Sperx"
                                    else -> "Get your free digital wallet card"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        }
                        if (walletCard != null) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Protected", tint = mono.muted, modifier = Modifier.size(18.dp))
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Open", tint = mono.muted)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = mono.pill,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Your Smilesleep Credit Card holds your Sperx balance so you can send Pro gifts, unlock perks, and save instant digital receipts.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = mono.muted,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CardIntroPage(
    holderName: String,
    onUnderstand: () -> Unit,
    onBack: () -> Unit,
) {
    val mono = rememberMonoPalette()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            Surface(
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = mono.ink)
                    }
                    Text(
                        text = "Smilesleep Credit Card",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                // Full-width auto-playing looping intro animation (skeleton first, no controls/audio)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .background(mono.pill),
                ) {
                    ShimmerSkeletonBox(modifier = Modifier.fillMaxSize())
                    AnimatedCosmeticImage(
                        source = WALLET_CARD_INTRO_ANIM_URL,
                        contentDescription = "Smilesleep Credit Card animation preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = mono.pill,
                    ) {
                        Text(
                            text = "DIGITAL WALLET",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = mono.ink,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Text(
                        text = "Meet your Smilesleep Credit Card",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                    Text(
                        text = "This card is your personal digital wallet inside Smilesleep. Top up your Sperx balance anytime using local payment methods or card, and pay instantly for Pro gifts, perks, and more.",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = mono.muted,
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IntroBullet("Hold your real Sperx balance safely in one place")
                            IntroBullet("Protected by PIN or password plus Face or Fingerprint")
                            IntroBullet("Downloadable card images and instant payment receipts")
                        }
                    }
                }
            }

            Surface(
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onUnderstand,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(52.dp)
                        .testTag("card_intro_understand_button"),
                ) {
                    Text("Understand", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun IntroBullet(text: String) {
    val mono = rememberMonoPalette()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(mono.ink),
        )
        Text(text, style = MaterialTheme.typography.bodyMedium, color = mono.ink)
    }
}

@Composable
private fun CardGuideSlidesPage(
    onGetCard: () -> Unit,
    onBack: () -> Unit,
) {
    val mono = rememberMonoPalette()
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { WALLET_CARD_GUIDE_SLIDES.size })

    // Auto-scroll to next slide every 10 seconds
    LaunchedEffect(pagerState.currentPage) {
        delay(10_000L)
        val next = (pagerState.currentPage + 1) % WALLET_CARD_GUIDE_SLIDES.size
        pagerState.animateScrollToPage(next)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            Surface(
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = mono.ink)
                    }
                    Text(
                        text = "How It Works",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val url = WALLET_CARD_GUIDE_SLIDES[page]
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        SubcomposeAsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(url)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Card guide slide ${page + 1}",
                            contentScale = ContentScale.Fit,
                            loading = {
                                ShimmerSkeletonBox(
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp)),
                        )
                    }
                }
            }

            // Dot indicators
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(WALLET_CARD_GUIDE_SLIDES.size) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(7.dp)
                            .width(if (active) 24.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (active) mono.ink else mono.divider),
                    )
                }
            }

            Surface(
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onGetCard,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(52.dp)
                        .testTag("get_your_credit_card_button"),
                ) {
                    Text("Get Your Credit Card", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun CardReadyCelebrationPage(
    card: WalletCard,
    onDownloadCard: () -> Unit,
    onContinue: () -> Unit,
) {
    val mono = rememberMonoPalette()
    var flipped by remember { mutableStateOf(false) }

    // Auto-flip after 10 seconds to showcase the back
    LaunchedEffect(Unit) {
        delay(10_000L)
        flipped = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("card_ready_celebration_page"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Congratulations!\nYour card is now ready!",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = mono.ink,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Tap the card to flip and reveal your CVV.",
                style = MaterialTheme.typography.bodyMedium,
                color = mono.muted,
                textAlign = TextAlign.Center,
            )

            FlippableSmilesleepCard(
                holderName = card.holderName,
                cardNumber = card.cardNumber,
                expiry = card.expiry,
                cvv = card.cvv,
                sperxBalance = card.sperxBalance,
                flipped = flipped,
                revealCvv = true,
                onFlipToggle = { flipped = !flipped },
                modifier = Modifier.widthIn(max = 460.dp),
            )

            Spacer(Modifier.height(6.dp))

            OutlinedButton(
                onClick = onDownloadCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, mono.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .height(50.dp)
                    .testTag("download_card_button"),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = mono.ink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Download Card", color = mono.ink, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .height(52.dp)
                    .testTag("card_ready_continue_button"),
            ) {
                Text("Continue", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }

        // Non-blocking confetti celebration layer
        ConfettiOverlay(modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun CardDashboardPage(
    card: WalletCard,
    onClose: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenTopUp: () -> Unit,
) {
    val mono = rememberMonoPalette()
    val context = LocalContext.current
    var flipped by remember { mutableStateOf(false) }
    var showNumber by remember { mutableStateOf(false) }
    var showCvv by remember { mutableStateOf(false) }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Top bar: Close + History icon right beside it on top-right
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Smilesleep Card",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                        Text(
                            text = "Premium Digital Wallet",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("card_history_button"),
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = "Transaction History", tint = mono.ink)
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("card_dashboard_close_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = mono.ink)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                FlippableSmilesleepCard(
                    holderName = card.holderName,
                    cardNumber = if (showNumber) card.cardNumber else card.maskedNumber,
                    expiry = card.expiry,
                    cvv = card.cvv,
                    sperxBalance = card.sperxBalance,
                    flipped = flipped,
                    revealCvv = showCvv,
                    onFlipToggle = { flipped = !flipped },
                )

                Text(
                    text = "Tap card to flip between front and back",
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Primary Top Up button
                Button(
                    onClick = onOpenTopUp,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("card_topup_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Top Up", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }

                // Card details with reveal toggles & Copy buttons
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Card Details",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                        CardDetailRow(
                            label = "Card Number",
                            value = if (showNumber) card.formattedNumber else card.maskedNumber,
                            trailingIcon = if (showNumber) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            onToggle = { showNumber = !showNumber },
                            onCopy = { copyToClipboard("Card Number", card.formattedNumber) },
                        )
                        CardDetailRow(
                            label = "Cardholder",
                            value = card.holderName.uppercase(Locale.US),
                            onCopy = { copyToClipboard("Cardholder Name", card.holderName) },
                        )
                        CardDetailRow(
                            label = "Valid Thru",
                            value = card.expiry,
                            onCopy = { copyToClipboard("Expiry", card.expiry) },
                        )
                        CardDetailRow(
                            label = "CVV",
                            value = if (showCvv) card.cvv else "•••",
                            trailingIcon = if (showCvv) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            onToggle = {
                                showCvv = !showCvv
                                if (showCvv) flipped = true
                            },
                            onCopy = { copyToClipboard("CVV", card.cvv) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardDetailRow(
    label: String,
    value: String,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onToggle: (() -> Unit)? = null,
    onCopy: () -> Unit,
) {
    val mono = rememberMonoPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(mono.pill.copy(alpha = 0.6f))
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = mono.muted)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = mono.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailingIcon != null && onToggle != null) {
            IconButton(onClick = onToggle) {
                Icon(trailingIcon, contentDescription = "Toggle $label", tint = mono.ink, modifier = Modifier.size(18.dp))
            }
        }
        IconButton(onClick = onCopy) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label", tint = mono.ink, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun WalletHistoryPage(
    transactions: List<WalletTransaction>,
    holderName: String,
    onOpenReceipt: (WalletTransaction) -> Unit,
    onBack: () -> Unit,
) {
    val mono = rememberMonoPalette()
    val fmt = remember { SimpleDateFormat("dd MMM yyyy • h:mm a", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            Surface(
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("history_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = mono.ink)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Transaction History",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                        Text(
                            text = "All Sperx top-ups & gift purchases",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                }
            }

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = mono.muted, modifier = Modifier.size(44.dp))
                        Text(
                            text = "No transactions yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                        Text(
                            text = "Your Sperx top-ups and gift card payments will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(transactions, key = { it.id }) { tx ->
                        val positive = tx.amountDelta >= 0L
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = mono.card,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = tx.isTopUp) { onOpenReceipt(tx) }
                                .testTag("wallet_tx_${tx.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (positive) Color(0xFF16A34A).copy(alpha = 0.14f) else mono.pill,
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (positive) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                            contentDescription = null,
                                            tint = if (positive) Color(0xFF16A34A) else mono.ink,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = mono.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${tx.paymentMethodLabel} • ${fmt.format(Date(tx.createdAt))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mono.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tx.txCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mono.muted,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_sperx_coin),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = (if (positive) "+" else "") + SperxPricingHelper.formatSperx(tx.amountDelta),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (positive) Color(0xFF16A34A) else mono.ink,
                                        )
                                    }
                                    if (tx.totalPaidLabel.isNotBlank()) {
                                        Text(
                                            text = tx.totalPaidLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mono.muted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
