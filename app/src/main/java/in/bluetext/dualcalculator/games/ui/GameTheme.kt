package `in`.bluetext.dualcalculator.games.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.Interpolator
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import `in`.bluetext.dualcalculator.GamesActivity
import kotlin.math.roundToInt

internal object GameTheme {
    const val Night = 0xff05070d.toInt()
    const val Deep = 0xff0b1220.toInt()
    const val Panel = 0xff111b2c.toInt()
    const val Glass = 0x14ffffff
    const val Border = 0x30ffffff
    const val Ink = 0xfff5f8ff.toInt()
    const val Muted = 0xffa7b8d1.toInt()
    const val Amber = 0xffffbd61.toInt()
    const val Cyan = 0xff60deff.toInt()
    const val Lime = 0xffc4f674.toInt()
    const val Emerald = 0xff52ebbe.toInt()
    const val Magenta = 0xffff78cd.toInt()
    const val SmallRadius = 20
    const val LargeRadius = 28
    const val Motion = 180L
    val spacing = intArrayOf(4, 8, 12, 16, 24, 32)
    val black: Typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
    val bold: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
    val medium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    val condensed: Typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    val settle = Interpolator { t -> val v = 1f - t; 1f - v * v * v }

    fun accent(category: String) = when (category) {
        "Board" -> Amber
        "Word" -> Lime
        "Card" -> Emerald
        "Arcade" -> Magenta
        else -> Cyan
    }

    fun tint(color: Int, alpha: Int) = ColorUtils.setAlphaComponent(color, alpha)
    fun mix(a: Int, b: Int, amount: Float) = ColorUtils.blendARGB(a, b, amount)

    fun surface(ctx: Context, fill: Int = Glass, rim: Int = Border, radius: Int = SmallRadius) =
        GradientDrawable().apply {
            setColor(fill)
            setStroke(ctx.dp(1), rim)
            cornerRadius = ctx.dp(radius).toFloat()
        }

    fun press(view: View, down: Boolean, rest: Float = 1f) {
        if (down && (view.context as? GamesActivity)?.isHapticsOn() != false) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
        val scale = if (down) .96f else rest
        view.animate().scaleX(scale).scaleY(scale).setDuration(if (down) 75L else Motion).setInterpolator(settle)
    }

    fun elevate(view: View, accent: Int, focused: Boolean) {
        view.elevation = view.context.dp(if (focused) 12 else 3).toFloat()
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            view.outlineAmbientShadowColor = accent
            view.outlineSpotShadowColor = accent
        }
    }
}

internal fun Context.dp(n: Int) = (resources.displayMetrics.density * n).roundToInt()

internal fun Context.gameText(value: CharSequence, sp: Int = 15, color: Int = GameTheme.Ink) =
    TextView(this).apply {
        text = value
        textSize = sp.toFloat()
        typeface = when {
            sp >= 34 -> GameTheme.black
            sp >= 22 -> GameTheme.bold
            else -> GameTheme.medium
        }
        if (sp == 13) letterSpacing = .08f
        setTextColor(color)
        setSingleLine()
        ellipsize = TextUtils.TruncateAt.END
        includeFontPadding = false
    }
