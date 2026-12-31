package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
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

    val BG_COLOR = Color.parseColor("#0F172A")
    val CARD_COLOR = Color.parseColor("#1E293B")
    val BUTTON_DEFAULT_COLOR = Color.parseColor("#334155")
    val BUTTON_BORDER_COLOR = Color.parseColor("#475569")
    val CORRECT_COLOR = Color.parseColor("#16A34A")
    val WRONG_COLOR = Color.parseColor("#DC2626")
    val ACCENT_COLOR = Color.parseColor("#38BDF8")
    val STREAK_COLOR = Color.parseColor("#F59E0B")
    val TEXT_PRIMARY = Color.parseColor("#F8FAFC")
    val TEXT_SECONDARY = Color.parseColor("#94A3B8")
}
