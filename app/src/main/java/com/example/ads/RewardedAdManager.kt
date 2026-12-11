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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AdLoadState {
    data object Idle : AdLoadState
    data object Loading : AdLoadState
    data object Ready : AdLoadState
    data class Unavailable(val reason: String) : AdLoadState
    data object Showing : AdLoadState
}

/**
 * Wraps the official Google Mobile Ads SDK RewardedAd API.
 * Strictly requires OnUserEarnedRewardListener verification before invoking onRewardVerified().
 */
class RewardedAdManager(private val appContext: Context) {

    private var initialized = false
    private var rewardedAd: RewardedAd? = null
    private var currentAdUnitId: String = DEFAULT_TEST_REWARDED_AD_UNIT

    private val _adState = MutableStateFlow<AdLoadState>(AdLoadState.Idle)
    val adState: StateFlow<AdLoadState> = _adState.asStateFlow()

    fun initialize(adUnitId: String = DEFAULT_TEST_REWARDED_AD_UNIT) {
        currentAdUnitId = adUnitId.ifBlank { DEFAULT_TEST_REWARDED_AD_UNIT }
        if (!initialized) {
            try {
                MobileAds.initialize(appContext) {
                    initialized = true
                    loadRewardedAd(currentAdUnitId)
                }
            } catch (e: Throwable) {
                Log.w(TAG, "MobileAds init failed: ${e.message}")
                _adState.value = AdLoadState.Unavailable("Ad SDK unavailable on this device")
            }
        } else {
            loadRewardedAd(currentAdUnitId)
        }
    }

    fun loadRewardedAd(adUnitId: String = currentAdUnitId) {
        currentAdUnitId = adUnitId.ifBlank { DEFAULT_TEST_REWARDED_AD_UNIT }
        if (rewardedAd != null) {
            _adState.value = AdLoadState.Ready
            return
        }
        _adState.value = AdLoadState.Loading
        try {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                currentAdUnitId,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _adState.value = AdLoadState.Ready
                        Log.d(TAG, "RewardedAd loaded")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        _adState.value = AdLoadState.Unavailable(
                            "Ad unavailable right now (${error.message})"
                        )
                        Log.w(TAG, "RewardedAd failed to load: ${error.code} - ${error.message}")
                    }
                }
            )
        } catch (e: Throwable) {
            rewardedAd = null
            _adState.value = AdLoadState.Unavailable("Ad service unavailable (${e.localizedMessage})")
        }
    }

    /**
     * Shows a real RewardedAd and ONLY triggers onRewardVerified when the SDK fires
     * OnUserEarnedRewardListener. Never awards rewards merely on button tap.
     */
    fun showRewardedAd(
        activity: Activity?,
        onRewardVerified: (rewardType: String, rewardAmount: Int) -> Unit,
        onAdDismissedWithoutReward: () -> Unit,
        onAdUnavailable: (String) -> Unit
    ) {
        val ad = rewardedAd
        if (activity == null || ad == null) {
            val reason = (_adState.value as? AdLoadState.Unavailable)?.reason
                ?: "Rewarded ad is not loaded yet. Try reloading or use the alternative option."
            onAdUnavailable(reason)
            loadRewardedAd(currentAdUnitId)
            return
        }

        var rewardEarned = false
        var earnedType = "coins"
        var earnedAmount = 1

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _adState.value = AdLoadState.Showing
            }

            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _adState.value = AdLoadState.Idle
                if (rewardEarned) {
                    onRewardVerified(earnedType, earnedAmount)
                } else {
                    onAdDismissedWithoutReward()
                }
                loadRewardedAd(currentAdUnitId)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                _adState.value = AdLoadState.Unavailable("Failed to display ad: ${adError.message}")
                onAdUnavailable("Ad could not be shown: ${adError.message}")
                loadRewardedAd(currentAdUnitId)
            }
        }

        ad.show(activity) { rewardItem ->
            rewardEarned = true
            earnedType = rewardItem.type
            earnedAmount = rewardItem.amount
            Log.d(TAG, "SDK verified reward: ${rewardItem.amount} ${rewardItem.type}")
        }
    }

    companion object {
        private const val TAG = "RewardedAdManager"
        const val DEFAULT_TEST_REWARDED_AD_UNIT = "ca-app-pub-3940256099942544/5224354917"
    }
}
