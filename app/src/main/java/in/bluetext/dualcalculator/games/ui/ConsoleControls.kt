package `in`.bluetext.dualcalculator.games.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import `in`.bluetext.dualcalculator.GamesActivity
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal open class ConsoleButton(
    ctx: Context, label: String, val accent: Int = T.Cyan, primary: Boolean = false,
    private val glyph: Glyph? = null, private val iconOnly: Boolean = false,
    click: () -> Unit
) : TextView(ctx) {
    init {
        setWillNotDraw(false)
        background = StateListDrawable().apply {
            val lit = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(T.mix(accent,T.Ink,.28f),accent)).apply {
                cornerRadius = ctx.dp(T.SmallRadius).toFloat()
                setStroke(ctx.dp(1), T.tint(T.Ink,120))
            }
            addState(intArrayOf(android.R.attr.state_selected),lit)
            addState(intArrayOf(android.R.attr.state_focused),T.surface(ctx,T.tint(accent,54),accent))
            addState(intArrayOf(android.R.attr.state_pressed),T.surface(ctx,T.tint(accent,68),accent))
            addState(intArrayOf(),T.surface(ctx))
        }
        text = if (iconOnly) "" else label
        if (iconOnly) contentDescription = label
        minHeight = ctx.dp(48)
        minWidth = ctx.dp(44)
        gravity = Gravity.CENTER
        setSingleLine()
        ellipsize = TextUtils.TruncateAt.END
        textSize = 14f
        typeface = T.bold
        setPadding(ctx.dp(if (glyph != null && !iconOnly) 28 else 6),0,ctx.dp(6),0)
        isFocusable = true
        isSelected = primary
        setTextColor(if (primary) T.Night else T.Ink)
        if (glyph != null) {
            val shape = ConsoleIcon.drawable(glyph,currentTextColor)
            background = LayerDrawable(arrayOf(background,shape)).apply {
                setLayerSize(1,ctx.dp(22),ctx.dp(22))
                setLayerGravity(1,if (iconOnly) Gravity.CENTER else Gravity.START or Gravity.CENTER_VERTICAL)
                if (!iconOnly) setLayerInsetStart(1,ctx.dp(12))
            }
        }
        setOnClickListener {
            (ctx as? GamesActivity)?.audioEngine?.playSfx("click")
            click()
        }
    }

    override fun setPressed(pressed: Boolean) {
        if (isPressed != pressed && isEnabled) T.press(this, pressed)
        super.setPressed(pressed)
    }
}

internal class Chip(ctx: Context, label: String, accent: Int, selected: Boolean, click: () -> Unit) :
    ConsoleButton(ctx, label, accent, selected, click = click) {
    init { setPadding(ctx.dp(16),0,ctx.dp(16),0); textSize = 13f }
}

internal class Segmented(ctx: Context, options: List<String>, active: Int, change: (Int) -> Unit) : LinearLayout(ctx) {
    init {
        orientation = HORIZONTAL
        options.forEachIndexed { i, option ->
            val button = ConsoleButton(ctx,option,primary = i == active) {
                for (j in 0 until childCount) {
                    val other = getChildAt(j) as ConsoleButton
                    other.isSelected = i == j
                    other.setTextColor(if (i == j) T.Night else T.Ink)
                }
                change(i)
            }
            addView(button,LayoutParams(0,ctx.dp(48),1f).apply { if (i > 0) marginStart = ctx.dp(4) })
        }
    }
}

internal class StarRow(ctx: Context, private val stars: Int) : View(ctx) {
    init {
        contentDescription = "$stars of 3 stars"
        layoutParams = LinearLayout.LayoutParams(-1,ctx.dp(48))
        scaleX = .72f
        scaleY = .72f
        animate().scaleX(1f).scaleY(1f).setDuration(T.Motion).setInterpolator(T.settle)
    }
    override fun onDraw(canvas: Canvas) {
        val s = context.dp(32).toFloat()
        for (i in 0..2) ConsoleIcon.draw(canvas,Glyph.STAR,width/2f+(i-1)*s*1.25f,height/2f,s,
            if (i < stars) T.Amber else T.Muted, i < stars)
    }
}

internal class CoinXpPill(ctx: Context, coins: Int, xp: Int) : LinearLayout(ctx) {
    init {
        gravity = Gravity.CENTER_VERTICAL
        background = T.surface(ctx)
        setPadding(ctx.dp(8),0,ctx.dp(16),0)
        addView(IconView(ctx,Glyph.COIN,T.Amber),ctx.dp(32),ctx.dp(36))
        addView(ctx.gameText("$coins   ·   $xp XP",13))
    }
}

internal class ModalCard(ctx: Context) : LinearLayout(ctx) {
    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = T.surface(ctx,T.Panel,T.Border,T.LargeRadius)
        setPadding(ctx.dp(16),ctx.dp(16),ctx.dp(16),ctx.dp(16))
        layoutParams = FrameLayout.LayoutParams(minOf(ctx.dp(376),resources.displayMetrics.widthPixels-ctx.dp(32)),
            LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        T.elevate(this,T.Cyan,true)
    }
}

internal class HudBar(ctx: Context) : LinearLayout(ctx) {
    val title = ctx.gameText("",22)
    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundColor(T.Deep)
        setPadding(ctx.dp(12),0,ctx.dp(12),0)
        layoutParams = LayoutParams(-1,ctx.dp(56))
    }
    fun heading() = addView(title,LayoutParams(0,-2,1f).apply { marginStart = context.dp(12) })
}

internal fun GamesActivity.consoleToast(message: String) {
    val view = gameText(message,14).apply {
        background = T.surface(context,T.Panel,T.tint(T.Cyan,110))
        setPadding(dp(18),dp(12),dp(18),dp(12))
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        translationY = dp(16).toFloat()
        alpha = 0f
    }
    content.addView(view,FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
        bottomMargin = dp(136)
    })
    view.animate().alpha(1f).translationY(0f).setDuration(T.Motion).setInterpolator(T.settle)
    view.postDelayed({ content.removeView(view) },2000)
}
