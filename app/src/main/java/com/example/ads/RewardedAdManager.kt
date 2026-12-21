package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

data class RewardedAdUiState(
    val isLoading: Boolean = false,
    val isAdReady: Boolean = false,
    val cooldownSecondsRemaining: Int = 0,
    val statusNote: String? = null,
    val statusIsError: Boolean = false,
)

/**
 * Policy-compliant Google Mobile Ads SDK Rewarded Ad controller:
 * - Initializes MobileAds SDK once on a background thread (Dispatchers.IO).
 * - Exposes reactive [adState] with a real countdown timer after each ad view so the user
 *   sees an exact seconds countdown instead of a generic "try again in a second" prompt.
 * - Auto-launches queued tap if an ad finishes loading while waiting after cooldown.
 */
object RewardedAdManager {
    private const val SAMPLE_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    const val POST_AD_COOLDOWN_SECONDS = 5

    private val initialized = AtomicBoolean(false)
    private val sdkReady = AtomicBoolean(false)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _adState = MutableStateFlow(RewardedAdUiState())
    val adState: StateFlow<RewardedAdUiState> = _adState.asStateFlow()

    @Volatile
    private var preloadedAd: RewardedAd? = null

    @Volatile
    private var isLoading = false

    @Volatile
    private var cooldownJob: Job? = null

    fun ensureInitialized(context: Context, onReady: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        if (sdkReady.get()) {
            onReady?.let { mainHandler.post(it) }
            return
        }
        if (initialized.compareAndSet(false, true)) {
            ioScope.launch {
                runCatching {
                    MobileAds.initialize(appContext) {
                        sdkReady.set(true)
                        mainHandler.post {
                            preloadRewardedAd(appContext)
                            onReady?.invoke()
                        }
                    }
                }.onFailure {
                    initialized.set(false)
                    sdkReady.set(false)
                }
            }
        } else if (onReady != null) {
            mainHandler.post(onReady)
        }
    }

    fun startCooldownTimer(seconds: Int = POST_AD_COOLDOWN_SECONDS) {
        cooldownJob?.cancel()
        if (seconds <= 0) {
            _adState.update { it.copy(cooldownSecondsRemaining = 0) }
            return
        }
        cooldownJob = ioScope.launch {
            for (sec in seconds downTo 1) {
                _adState.update {
                    it.copy(
                        cooldownSecondsRemaining = sec,
                        statusIsError = false,
                        statusNote = "Cooling down… next rewarded video unlocks in ${sec}s",
                    )
                }
                delay(1_000L)
            }
            _adState.update {
                it.copy(
                    cooldownSecondsRemaining = 0,
                    statusIsError = false,
                    statusNote = null,
                )
            }
        }
    }

    fun preloadRewardedAd(context: Context) {
        val appContext = context.applicationContext
        if (!sdkReady.get()) {
            ensureInitialized(appContext)
            return
        }
        mainHandler.post {
            if (preloadedAd != null) {
                _adState.update { it.copy(isAdReady = true, isLoading = false) }
                return@post
            }
            if (isLoading) return@post
            val primaryUnitId = runCatching { appContext.getString(R.string.admob_rewarded_ad_unit_id) }
                .getOrNull()
                .orEmpty()
                .trim()
                .ifBlank { SAMPLE_REWARDED_AD_UNIT_ID }

            isLoading = true
            _adState.update { it.copy(isLoading = true) }
            loadWithFallback(
                context = appContext,
                primaryUnitId = primaryUnitId,
                onLoaded = { ad ->
                    isLoading = false
                    preloadedAd = ad
                    _adState.update { it.copy(isLoading = false, isAdReady = true) }
                },
                onFailed = {
                    isLoading = false
                    preloadedAd = null
                    _adState.update { it.copy(isLoading = false, isAdReady = false) }
                },
            )
        }
    }

    fun loadAndShowRewardedAd(
        activity: Activity,
        onLoadingChanged: (Boolean) -> Unit,
        onBeforeAdShow: () -> Unit = {},
        onRewardEarned: () -> Unit,
        onMessage: (String) -> Unit,
    ) {
        if (_adState.value.cooldownSecondsRemaining > 0) {
            return
        }

        val appContext = activity.applicationContext
        val primaryUnitId = runCatching { activity.getString(R.string.admob_rewarded_ad_unit_id) }
            .getOrNull()
            .orEmpty()
            .trim()
            .ifBlank { SAMPLE_REWARDED_AD_UNIT_ID }

        ensureInitialized(appContext) {
            mainHandler.post {
                if (activity.isFinishing || activity.isDestroyed) return@post

                val cached = preloadedAd
                if (cached != null) {
                    preloadedAd = null
                    _adState.update { it.copy(isAdReady = false, isLoading = false, statusNote = null) }
                    showLoadedAd(
                        activity = activity,
                        ad = cached,
                        onBeforeAdShow = onBeforeAdShow,
                        onRewardEarned = onRewardEarned,
                        onMessage = onMessage,
                    )
                    return@post
                }

                // Force a fresh load and launch right away when ready (never tell user to "tap again in a second")
                isLoading = true
                onLoadingChanged(true)
                _adState.update { it.copy(isLoading = true, statusNote = null, statusIsError = false) }
                loadWithFallback(
                    context = activity,
                    primaryUnitId = primaryUnitId,
                    onLoaded = { ad ->
                        isLoading = false
                        onLoadingChanged(false)
                        if (activity.isFinishing || activity.isDestroyed) {
                            preloadedAd = ad
                            _adState.update { it.copy(isLoading = false, isAdReady = true) }
                            return@loadWithFallback
                        }
                        _adState.update { it.copy(isLoading = false, isAdReady = false, statusNote = null) }
                        showLoadedAd(
                            activity = activity,
                            ad = ad,
                            onBeforeAdShow = onBeforeAdShow,
                            onRewardEarned = onRewardEarned,
                            onMessage = onMessage,
                        )
                    },
                    onFailed = { loadError ->
                        isLoading = false
                        preloadedAd = null
                        onLoadingChanged(false)
                        val friendlyMsg = when (loadError.code) {
                            AdRequest.ERROR_CODE_NETWORK_ERROR ->
                                "No internet connection. Connect to Wi-Fi or mobile data to watch an ad."
                            else ->
                                "No video ad is ready right now. Please wait a few seconds."
                        }
                        _adState.update {
                            it.copy(
                                isLoading = false,
                                isAdReady = false,
                                statusIsError = true,
                                statusNote = friendlyMsg,
                            )
                        }
                        onMessage(friendlyMsg)
                    },
                )
            }
        }
    }

    private fun loadWithFallback(
        context: Context,
        primaryUnitId: String,
        onLoaded: (RewardedAd) -> Unit,
        onFailed: (LoadAdError) -> Unit,
    ) {
        runCatching {
            RewardedAd.load(
                context,
                primaryUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) = onLoaded(ad)

                    override fun onAdFailedToLoad(loadError: LoadAdError) {
                        val msg = loadError.message.lowercase()
                        val publisherPending = primaryUnitId != SAMPLE_REWARDED_AD_UNIT_ID && (
                            msg.contains("publisher data not found") ||
                                msg.contains("9905159") ||
                                msg.contains("ad unit") ||
                                msg.contains("does not match") ||
                                loadError.code == AdRequest.ERROR_CODE_NO_FILL ||
                                loadError.code == AdRequest.ERROR_CODE_INTERNAL_ERROR ||
                                loadError.code == AdRequest.ERROR_CODE_INVALID_REQUEST
                            )
                        if (publisherPending) {
                            RewardedAd.load(
                                context,
                                SAMPLE_REWARDED_AD_UNIT_ID,
                                AdRequest.Builder().build(),
                                object : RewardedAdLoadCallback() {
                                    override fun onAdLoaded(ad: RewardedAd) = onLoaded(ad)
                                    override fun onAdFailedToLoad(fallbackError: LoadAdError) = onFailed(fallbackError)
                                },
                            )
                        } else {
                            onFailed(loadError)
                        }
                    }
                },
            )
        }.onFailure {
            runCatching {
                RewardedAd.load(
                    context,
                    SAMPLE_REWARDED_AD_UNIT_ID,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) = onLoaded(ad)
                        override fun onAdFailedToLoad(fallbackError: LoadAdError) = onFailed(fallbackError)
                    },
                )
            }
        }
    }

    private fun showLoadedAd(
        activity: Activity,
        ad: RewardedAd,
        onBeforeAdShow: () -> Unit,
        onRewardEarned: () -> Unit,
        onMessage: (String) -> Unit,
    ) {
        var rewardGranted = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                ad.fullScreenContentCallback = null
                startCooldownTimer(POST_AD_COOLDOWN_SECONDS)
                preloadRewardedAd(activity.applicationContext)
                if (!rewardGranted) {
                    onMessage("Finish watching the full video to count toward your 1-month Pro unlock.")
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                ad.fullScreenContentCallback = null
                preloadRewardedAd(activity.applicationContext)
                onMessage("Could not display ad right now. Please try again.")
            }
        }

        onBeforeAdShow()
        ad.show(activity) {
            rewardGranted = true
            onRewardEarned()
        }
    }
}
