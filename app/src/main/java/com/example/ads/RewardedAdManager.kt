package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface RewardedAdStatus {
    data object Idle : RewardedAdStatus
    data object Loading : RewardedAdStatus
    data object Ready : RewardedAdStatus
    data object Showing : RewardedAdStatus
    data class Failed(val message: String) : RewardedAdStatus
}

data class EarnedReward(
    val amount: Int,
    val type: String
)

/**
 * Manages Google Mobile Ads Rewarded Ad lifecycle using the official Google test rewarded ad unit:
 * ca-app-pub-3940256099942544/5224354917
 */
class RewardedAdManager(context: Context) {

    companion object {
        private const val TAG = "RewardedAdManager"
        const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    }

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var rewardedAd: RewardedAd? = null
    private var sdkInitialized = false

    private val _status = MutableStateFlow<RewardedAdStatus>(RewardedAdStatus.Idle)
    val status: StateFlow<RewardedAdStatus> = _status.asStateFlow()

    fun initializeAndPreload() {
        if (sdkInitialized) {
            if (rewardedAd == null && _status.value !is RewardedAdStatus.Loading) {
                loadAd()
            }
            return
        }
        _status.value = RewardedAdStatus.Loading
        scope.launch {
            runCatching {
                MobileAds.initialize(appContext) {
                    sdkInitialized = true
                    scope.launch(Dispatchers.Main) {
                        loadAd()
                    }
                }
            }.onFailure { err ->
                Log.e(TAG, "MobileAds.initialize failed", err)
                _status.value = RewardedAdStatus.Failed(err.localizedMessage ?: "Ads SDK init failed")
            }
        }
    }

    fun loadAd(onReady: (() -> Unit)? = null) {
        if (rewardedAd != null) {
            _status.value = RewardedAdStatus.Ready
            onReady?.invoke()
            return
        }
        _status.value = RewardedAdStatus.Loading
        scope.launch {
            withContext(Dispatchers.Main) {
                val request = AdRequest.Builder().build()
                RewardedAd.load(
                    appContext,
                    TEST_REWARDED_AD_UNIT_ID,
                    request,
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            Log.d(TAG, "Test rewarded ad loaded successfully.")
                            rewardedAd = ad
                            _status.value = RewardedAdStatus.Ready
                            onReady?.invoke()
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            Log.w(TAG, "Rewarded ad failed to load: ${loadAdError.message}")
                            rewardedAd = null
                            _status.value = RewardedAdStatus.Failed(loadAdError.message)
                        }
                    }
                )
            }
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: (EarnedReward) -> Unit,
        onUnavailable: (String) -> Unit,
        onDismissed: () -> Unit = {}
    ) {
        val ad = rewardedAd
        if (ad == null) {
            onUnavailable("Loading test rewarded ad… please tap again in a moment.")
            loadAd()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Rewarded ad showed fullscreen content.")
                _status.value = RewardedAdStatus.Showing
            }

            override fun onAdImpression() {
                Log.d(TAG, "Rewarded ad recorded an impression.")
            }

            override fun onAdClicked() {
                Log.d(TAG, "Rewarded ad was clicked.")
            }

            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Rewarded ad dismissed fullscreen content.")
                rewardedAd = null
                _status.value = RewardedAdStatus.Idle
                onDismissed()
                // Preload the next test rewarded ad automatically
                loadAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Rewarded ad failed to show: ${adError.message}")
                rewardedAd = null
                _status.value = RewardedAdStatus.Failed(adError.message)
                onUnavailable("Unable to display ad: ${adError.message}")
                loadAd()
            }
        }

        ad.show(activity) { rewardItem ->
            val earned = EarnedReward(
                amount = rewardItem.amount.coerceAtLeast(10),
                type = rewardItem.type.ifBlank { "credits" }
            )
            Log.d(TAG, "User earned reward: ${earned.amount} ${earned.type}")
            onRewardEarned(earned)
        }
    }
}
