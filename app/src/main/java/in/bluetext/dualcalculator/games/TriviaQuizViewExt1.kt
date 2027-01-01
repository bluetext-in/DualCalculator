package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.TriviaQuizView.*

internal fun TriviaQuizView.dp(value: Int): Int =
    TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

internal fun TriviaQuizView.roundedBg(fillColor: Int, radiusDp: Int, strokeColor: Int? = null, strokeDp: Int = 1): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp).toFloat()
        orientation = GradientDrawable.Orientation.TL_BR
        setColors(intArrayOf(
            Color.rgb((Color.red(fillColor) * 1.13f).toInt().coerceAtMost(255),
                (Color.green(fillColor) * 1.13f).toInt().coerceAtMost(255),
                (Color.blue(fillColor) * 1.13f).toInt().coerceAtMost(255)),
            fillColor
        ))
        if (strokeColor != null) {
            setStroke(dp(strokeDp), strokeColor)
        }
    }
