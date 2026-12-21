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
 * - Preloads the next RewardedAd ("Pro 1 Month Reward") so user-initiated playback is instant.
 * - Grants reward strictly inside OnUserEarnedRewardListener (never on early dismiss).
 * - Never auto-shows ads; only displays when the user explicitly opts in via "Watch Ad".
 */
object RewardedAdManager {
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
            val unitId = runCatching { appContext.getString(R.string.admob_rewarded_ad_unit_id) }
                .getOrNull()
                .orEmpty()
                .trim()
            if (unitId.isBlank()) return@post

            isLoading = true
            runCatching {
                RewardedAd.load(
                    appContext,
                    unitId,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            isLoading = false
                            preloadedAd = ad
                        }

                        override fun onAdFailedToLoad(loadError: LoadAdError) {
                            isLoading = false
                            preloadedAd = null
                        }
                    },
                )
            }.onFailure {
                isLoading = false
            }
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
        val unitId = runCatching { activity.getString(R.string.admob_rewarded_ad_unit_id) }
            .getOrNull()
            .orEmpty()
            .trim()
        if (unitId.isBlank()) {
            onMessage("Rewarded ad unit ID is missing.")
            return
        }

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
                    onMessage("Preparing your rewarded ad, please tap again in a moment.")
                    return@post
                }

                isLoading = true
                onLoadingChanged(true)
                runCatching {
                    RewardedAd.load(
                        activity,
                        unitId,
                        AdRequest.Builder().build(),
                        object : RewardedAdLoadCallback() {
                            override fun onAdLoaded(ad: RewardedAd) {
                                isLoading = false
                                onLoadingChanged(false)
                                if (activity.isFinishing || activity.isDestroyed) {
                                    preloadedAd = ad
                                    return
                                }
                                showLoadedAd(
                                    activity = activity,
                                    ad = ad,
                                    onBeforeAdShow = onBeforeAdShow,
                                    onRewardEarned = onRewardEarned,
                                    onMessage = onMessage,
                                )
                            }

                            override fun onAdFailedToLoad(loadError: LoadAdError) {
                                isLoading = false
                                preloadedAd = null
                                onLoadingChanged(false)
                                val detail = loadError.message.ifBlank { "No ad fill available right now" }
                                onMessage("Ad couldn't load ($detail). Please ensure internet is active and try again.")
                            }
                        },
                    )
                }.onFailure { err ->
                    isLoading = false
                    onLoadingChanged(false)
                    onMessage(err.message ?: "Unable to start ad player on this device.")
                }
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
            override fun onAdShowedFullScreenContent() {
                // Single-use reference already cleared; preload next ad only after dismissal.
            }

            override fun onAdDismissedFullScreenContent() {
                ad.fullScreenContentCallback = null
                preloadRewardedAd(activity.applicationContext)
                if (!rewardGranted) {
                    onMessage("Finish watching the full ad to count toward your 1-month Pro unlock.")
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                ad.fullScreenContentCallback = null
                preloadRewardedAd(activity.applicationContext)
                onMessage("Could not display ad: ${adError.message}")
            }
        }

        onBeforeAdShow()
        ad.show(activity) {
            rewardGranted = true
            onRewardEarned()
        }
    }
}
