package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.graphics.drawable.GradientDrawable

internal fun WordGuessView.tileBg(fillColor: Int, strokeColor: Int): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(6).toFloat()
        orientation = GradientDrawable.Orientation.TL_BR
        setColors(intArrayOf(lighter(fillColor), fillColor))
        setStroke(dp(2), strokeColor)
    }

internal fun WordGuessView.roundedBg(fillColor: Int, radiusDp: Float): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusDp * resources.displayMetrics.density
        orientation = GradientDrawable.Orientation.TL_BR
        setColors(intArrayOf(lighter(fillColor), fillColor))
    }

private fun lighter(color: Int): Int = Color.rgb(
    (Color.red(color) * 1.13f).toInt().coerceAtMost(255),
    (Color.green(color) * 1.13f).toInt().coerceAtMost(255),
    (Color.blue(color) * 1.13f).toInt().coerceAtMost(255)
)
