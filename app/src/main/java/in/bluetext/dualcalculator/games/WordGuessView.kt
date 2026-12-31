package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random

class WordGuessView(
    context: Context,
    internal val gameKey: String = "word_guess",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {
    enum class LetterState(val priority: Int) {
        UNUSED(0),
        ABSENT(1),
        PRESENT(2),
        EXACT(3)
    }
    internal var toneGenerator: ToneGenerator? = null
    internal var targetWord: String = ""
    internal var currentRow: Int = 0
    internal var currentCol: Int = 0
    internal var score: Int = 0
    internal var streak: Int = 0
    internal var gameOver: Boolean = false
    internal val guesses = Array(WordGuessViewConsts.MAX_ROWS) { CharArray(WordGuessViewConsts.WORD_LENGTH) { ' ' } }
    internal val tiles = Array(WordGuessViewConsts.MAX_ROWS) { arrayOfNulls<TextView>(WordGuessViewConsts.WORD_LENGTH) }
    internal val keyButtons = mutableMapOf<Char, Button>()
    internal val keyStates = mutableMapOf<Char, LetterState>()
    internal lateinit var scoreText: TextView
    internal lateinit var streakText: TextView
    internal lateinit var statusText: TextView
    init {
        orientation = VERTICAL
        setBackgroundColor(WordGuessViewConsts.COLOR_BG)
        setPadding(dp(12), dp(12), dp(12), dp(12))
        gravity = Gravity.CENTER_HORIZONTAL

        initToneGenerator()
        buildUi()
        startNewRound()
    }
    internal fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
    override fun onDetachedFromWindow() {
        toneGenerator?.release()
        toneGenerator = null
        super.onDetachedFromWindow()
    }
}
