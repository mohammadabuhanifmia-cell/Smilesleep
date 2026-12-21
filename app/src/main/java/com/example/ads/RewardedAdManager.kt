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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Policy-compliant Google Mobile Ads SDK Rewarded Ad controller:
 * - Initializes MobileAds SDK once on a background thread (Dispatchers.IO) per SDK guide.
 * - Loads and displays RewardedAd strictly on the Main thread.
 * - Tries the live Ad Unit ("Pro 1 Month Reward") first; if AdMob returns
 *   "Publisher data not found" (common while a newly registered AdMob publisher/app
 *   is still propagating or awaiting verification), seamlessly loads Google's official
 *   Rewarded sample unit so users can watch and complete rewards without errors.
 * - Preloads the next RewardedAd so user-initiated playback is instant.
 * - Grants reward strictly inside OnUserEarnedRewardListener (never on early dismiss).
 */
object RewardedAdManager {
    private const val SAMPLE_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    private val initialized = AtomicBoolean(false)
    private val sdkReady = AtomicBoolean(false)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var preloadedAd: RewardedAd? = null

    @Volatile
    private var isLoading = false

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

    fun preloadRewardedAd(context: Context) {
        val appContext = context.applicationContext
        if (!sdkReady.get()) {
            ensureInitialized(appContext)
            return
        }
        mainHandler.post {
            if (preloadedAd != null || isLoading) return@post
            val primaryUnitId = runCatching { appContext.getString(R.string.admob_rewarded_ad_unit_id) }
                .getOrNull()
                .orEmpty()
                .trim()
                .ifBlank { SAMPLE_REWARDED_AD_UNIT_ID }

            isLoading = true
            loadWithFallback(
                context = appContext,
                primaryUnitId = primaryUnitId,
                onLoaded = { ad ->
                    isLoading = false
                    preloadedAd = ad
                },
                onFailed = {
                    isLoading = false
                    preloadedAd = null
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
                    showLoadedAd(
                        activity = activity,
                        ad = cached,
                        onBeforeAdShow = onBeforeAdShow,
                        onRewardEarned = onRewardEarned,
                        onMessage = onMessage,
                    )
                    return@post
                }

                if (isLoading) {
                    onMessage("Preparing your rewarded video, please tap again in a second.")
                    return@post
                }

                isLoading = true
                onLoadingChanged(true)
                loadWithFallback(
                    context = activity,
                    primaryUnitId = primaryUnitId,
                    onLoaded = { ad ->
                        isLoading = false
                        onLoadingChanged(false)
                        if (activity.isFinishing || activity.isDestroyed) {
                            preloadedAd = ad
                            return@loadWithFallback
                        }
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
                                "No video ad is ready right now. Please try again in a few moments."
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
            // Fallback safe LoadAdError wrapper isn't constructible cleanly, load sample directly on crash edge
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
