package `in`.bluetext.dualcalculator

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import `in`.bluetext.dualcalculator.games.ui.ConsoleButton
import `in`.bluetext.dualcalculator.games.ui.GameTheme
import android.widget.TextView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import `in`.bluetext.dualcalculator.games.core.AdsService

/**
 * Builds a fixed-height reserved AdMob banner slot for the Game Center hub only.
 * Never shown during active gameplay or inside the Vault/Locker.
 */
internal fun GamesActivity.buildReservedHubBanner(dp: (Int) -> Int): FrameLayout {
    hubBannerView?.destroy()
    hubBannerView = null
    val slot = FrameLayout(this).apply {
        setBackgroundColor(GamesHubColors.BG)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            if (adsService.isRemoveAdsEnabled()) 0 else dp(50)
        )
        visibility = if (adsService.isRemoveAdsEnabled()) View.GONE else View.VISIBLE
    }
    if (!adsService.isRemoveAdsEnabled()) {
        val adView = AdView(this).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = getString(R.string.admob_banner_unit_id)
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    Log.i(AdsService.TAG, "hub banner loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(AdsService.TAG, "hub banner failed code=${error.code} msg=${error.message}")
                }
            }
            loadAd(AdRequest.Builder().build())
        }
        hubBannerView = adView
        slot.addView(
            adView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
    }
    return slot
}

/**
 * Placeholder "Remove ads" toggle stored in dc_native_games prefs (no billing yet).
 * Hides banner and interstitials while keeping opt-in rewarded ads available.
 */
internal fun GamesActivity.buildRemoveAdsRow(dp: (Int) -> Int): LinearLayout {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(10), dp(14), dp(10))
        background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(GamesHubColors.CARD)
            setStroke(dp(1), GamesHubColors.STROKE)
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(dp(16), dp(4), dp(16), dp(8)) }
    }
    val textCol = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }
    textCol.addView(TextView(this).apply {
        text = "Remove ads (placeholder)"
        textSize = 13.5f
        setTypeface(null, Typeface.BOLD)
        setTextColor(GameTheme.Ink)
    })
    textCol.addView(TextView(this).apply {
        text = "Hides banner & interstitials; rewarded stays optional"
        textSize = 11f
        setTextColor(GameTheme.Muted)
    })
    row.addView(textCol)
    val removed = adsService.isRemoveAdsEnabled()
    row.addView(ConsoleButton(this,if (removed) "On" else "Off",primary = removed) {
        adsService.setRemoveAdsEnabled(!removed)
        showHub()
    },dp(68),dp(48))
    return row
}
