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

internal object TriviaQuizViewConsts {

    const val QUESTIONS_PER_ROUND = 10
    const val BASE_POINTS = 100
    const val ADVANCE_DELAY_MS = 950L

    val BG_COLOR = Color.parseColor("#080B14")
    val CARD_COLOR = Color.parseColor("#172235")
    val BUTTON_DEFAULT_COLOR = Color.parseColor("#1D2C40")
    val BUTTON_BORDER_COLOR = Color.parseColor("#455A70")
    val CORRECT_COLOR = Color.parseColor("#43B784")
    val WRONG_COLOR = Color.parseColor("#A94E61")
    val ACCENT_COLOR = Color.parseColor("#80D8E6")
    val STREAK_COLOR = Color.parseColor("#B6E3C6")
    val TEXT_PRIMARY = Color.parseColor("#F4F7FC")
    val TEXT_SECONDARY = Color.parseColor("#92A4B8")
}
