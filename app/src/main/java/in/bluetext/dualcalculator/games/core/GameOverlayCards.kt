package `in`.bluetext.dualcalculator.games.core

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

internal object GameOverlayTheme {
    const val SCRIM = 0xB8090E1A.toInt()
    const val SURFACE = 0xFFFAF8F4.toInt()
    const val CARD = 0xFFEBF5F0.toInt()
    const val PRIMARY = 0xFF6750A4.toInt()
    const val SECONDARY = 0xFF0F766E.toInt()
    const val GOLD = 0xFFF59E0B.toInt()
    const val ON_SURFACE = 0xFF14211E.toInt()
    const val MUTED = 0xFF475569.toInt()
    const val STROKE = 0xFFC8D8D2.toInt()

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()

    fun rounded(fill: Int, radiusPx: Float, strokeColor: Int = 0, strokeW: Int = 0) = GradientDrawable().apply {
        cornerRadius = radiusPx
        setColor(fill)
        if (strokeW > 0) setStroke(strokeW, strokeColor)
    }

    fun backdrop(ctx: Context): FrameLayout = FrameLayout(ctx).apply {
        setBackgroundColor(SCRIM)
        isClickable = true
        isFocusable = true
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }

    fun cardBox(ctx: Context): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        val p = dp(ctx, 22)
        setPadding(p, p, p, p)
        background = rounded(SURFACE, dp(ctx, 28).toFloat(), STROKE, dp(ctx, 1))
        layoutParams = FrameLayout.LayoutParams(
            dp(ctx, 320).coerceAtMost((ctx.resources.displayMetrics.widthPixels - dp(ctx, 36))),
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        )
    }

    fun pillButton(
        ctx: Context,
        label: String,
        primary: Boolean = true,
        bgColor: Int = if (primary) PRIMARY else CARD,
        fgColor: Int = if (primary) Color.WHITE else ON_SURFACE,
        onClick: () -> Unit
    ): TextView = TextView(ctx).apply {
        text = label
        textSize = 14f
        setTypeface(null, Typeface.BOLD)
        setTextColor(fgColor)
        gravity = Gravity.CENTER
        minHeight = dp(ctx, 48)
        setPadding(dp(ctx, 18), dp(ctx, 12), dp(ctx, 18), dp(ctx, 12))
        background = rounded(bgColor, dp(ctx, 24).toFloat(), if (primary) 0 else STROKE, if (primary) 0 else dp(ctx, 1))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(ctx, 8) }
        setOnClickListener { onClick() }
    }

    fun rowButton(
        ctx: Context,
        label: String,
        primary: Boolean,
        weight: Float = 1f,
        endMarginDp: Int = 0,
        onClick: () -> Unit
    ): TextView = TextView(ctx).apply {
        text = label
        textSize = 13.5f
        setTypeface(null, Typeface.BOLD)
        setTextColor(if (primary) Color.WHITE else ON_SURFACE)
        gravity = Gravity.CENTER
        minHeight = dp(ctx, 48)
        background = rounded(
            if (primary) PRIMARY else CARD,
            dp(ctx, 24).toFloat(),
            if (primary) 0 else STROKE,
            if (primary) 0 else dp(ctx, 1)
        )
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight).apply {
            if (endMarginDp > 0) marginEnd = dp(ctx, endMarginDp)
        }
        setOnClickListener { onClick() }
    }

    fun howToRow(ctx: Context, icon: String, text: String): View = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(ctx, 12), dp(ctx, 6), dp(ctx, 12), dp(ctx, 6))
        background = rounded(CARD, dp(ctx, 14).toFloat())
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(ctx, 6) }
        addView(TextView(ctx).apply {
            this.text = icon; textSize = 16f
            setPadding(0, 0, dp(ctx, 10), 0)
        })
        addView(TextView(ctx).apply {
            this.text = text; textSize = 12.5f; setTextColor(ON_SURFACE)
        })
    }

    fun doubleCoinsButton(
        ctx: Context,
        coinsEarned: Int,
        ads: GameAdsPort?,
        rewardTv: TextView,
        xpEarned: Int,
        onEarned: ((Int) -> Unit)?
    ): View? {
        if (ads == null || !ads.isRewardedReady() || coinsEarned <= 0 || onEarned == null) return null
        var claimed = false
        var btn: TextView? = null
        btn = pillButton(
            ctx,
            "🎬  Double coins (+$coinsEarned 🪙)",
            primary = true,
            bgColor = GOLD,
            fgColor = ON_SURFACE
        ) {
            if (claimed) return@pillButton
            btn?.isEnabled = false
            ads.showRewarded(
                placement = "double_coins",
                onReward = {
                    if (!claimed) {
                        claimed = true
                        onEarned(coinsEarned)
                        rewardTv.text = "+${coinsEarned * 2} 🪙 (2x!)   ·   +$xpEarned XP"
                        btn?.text = "✓ Coins doubled!"
                        btn?.alpha = 0.7f
                    }
                },
                onClosed = {
                    if (!claimed) btn?.isEnabled = true
                }
            )
        }
        return btn
    }
}
