package `in`.bluetext.dualcalculator.games.core

import android.app.Activity
import android.content.SharedPreferences
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import `in`.bluetext.dualcalculator.R

/**
 * Game Center ads service wrapping Google Mobile Ads Interstitial & Rewarded ads.
 * Does NOT initialize MobileAds (already initialized once at app startup).
 */
class AdsService(
    private val activity: Activity,
    private val prefs: SharedPreferences,
    private val onFullScreenStart: () -> Unit,
    private val onFullScreenEnd: () -> Unit,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) : GameAdsPort {

    private val cap = InterstitialCapPolicy(
        initialLastShownMs = prefs.getLong(KEY_LAST_INTERSTITIAL_MS, 0L),
        initialRoundsSinceShown = prefs.getInt(KEY_ROUNDS_SINCE_INTERSTITIAL, 0)
    )
    private var rewardedAd: RewardedAd? = null
    private var interstitialAd: InterstitialAd? = null
    private var loadingRewarded = false
    private var loadingInterstitial = false

    fun isRemoveAdsEnabled(): Boolean = prefs.getBoolean(KEY_REMOVE_ADS, false)

    fun setRemoveAdsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REMOVE_ADS, enabled).apply()
        if (enabled) interstitialAd = null else loadInterstitial()
        Log.i(TAG, "remove_ads=$enabled")
    }

    fun preloadAll() {
        loadRewarded()
        if (!isRemoveAdsEnabled()) loadInterstitial()
    }

    override fun isRewardedReady(): Boolean = rewardedAd != null

    private fun loadRewarded() {
        if (loadingRewarded || rewardedAd != null) return
        loadingRewarded = true
        val unitId = activity.getString(R.string.admob_rewarded_unit_id)
        RewardedAd.load(
            activity,
            unitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loadingRewarded = false
                    rewardedAd = ad
                    Log.i(TAG, "rewarded loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingRewarded = false
                    rewardedAd = null
                    Log.w(TAG, "rewarded load failed code=${error.code} msg=${error.message}")
                }
            }
        )
    }

    private fun loadInterstitial() {
        if (loadingInterstitial || interstitialAd != null || isRemoveAdsEnabled()) return
        loadingInterstitial = true
        val unitId = activity.getString(R.string.admob_interstitial_unit_id)
        InterstitialAd.load(
            activity,
            unitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    loadingInterstitial = false
                    interstitialAd = ad
                    Log.i(TAG, "interstitial loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingInterstitial = false
                    interstitialAd = null
                    Log.w(TAG, "interstitial load failed code=${error.code} msg=${error.message}")
                }
            }
        )
    }

    override fun showRewarded(placement: String, onReward: () -> Unit, onClosed: () -> Unit) {
        val ad = rewardedAd
        if (ad == null) {
            loadRewarded()
            onClosed()
            return
        }
        rewardedAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.i(TAG, "rewarded dismissed placement=$placement")
                onFullScreenEnd()
                loadRewarded()
                onClosed()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "rewarded show failed code=${error.code} msg=${error.message}")
                onFullScreenEnd()
                loadRewarded()
                onClosed()
            }
        }
        onFullScreenStart()
        ad.show(activity) {
            Log.i(TAG, "rewarded earned placement=$placement")
            onReward()
        }
    }

    override fun maybeShowInterstitial(roundCompleted: Boolean, onClosed: () -> Unit) {
        if (roundCompleted) {
            cap.recordRoundCompleted()
            persistCap()
        }
        val now = clockMs()
        val ad = interstitialAd
        if (!cap.shouldShow(now, isRemoveAdsEnabled()) || ad == null) {
            if (!isRemoveAdsEnabled()) loadInterstitial()
            onClosed()
            return
        }
        interstitialAd = null
        cap.recordShown(now)
        persistCap()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.i(TAG, "interstitial dismissed")
                onFullScreenEnd()
                loadInterstitial()
                onClosed()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "interstitial show failed code=${error.code} msg=${error.message}")
                onFullScreenEnd()
                loadInterstitial()
                onClosed()
            }
        }
        onFullScreenStart()
        ad.show(activity)
    }

    private fun persistCap() {
        prefs.edit()
            .putLong(KEY_LAST_INTERSTITIAL_MS, cap.lastShownMs)
            .putInt(KEY_ROUNDS_SINCE_INTERSTITIAL, cap.roundsSinceShown)
            .apply()
    }

    companion object {
        const val TAG = "DCAds"
        const val KEY_REMOVE_ADS = "remove_ads"
        const val KEY_LAST_INTERSTITIAL_MS = "last_interstitial_ms"
        const val KEY_ROUNDS_SINCE_INTERSTITIAL = "rounds_since_interstitial"
    }
}
