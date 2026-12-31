package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random

data class WordEntry(val word: String, val category: String)

class HangmanView(internal val ctx: `in`.bluetext.dualcalculator.games.core.GameContext) : LinearLayout(ctx.activity) {
    internal val isSoundOn = ctx.isSoundOn
    internal val session = `in`.bluetext.dualcalculator.games.core.StageSession(ctx,
        "Reveal the word before the last stroke. Each wrong letter costs one attempt.", { startNewWord() }, {}, {})
    internal var toneGenerator: ToneGenerator? = null
    internal var currentEntry: WordEntry = HangmanViewConsts.WORDS.random()
    internal val guessedLetters = mutableSetOf<Char>()
    internal var wrongGuesses = 0
    internal var score = 0
    internal var streak = 0
    internal var gameOver = false
    internal lateinit var hudText: TextView
    internal lateinit var categoryText: TextView
    internal lateinit var wordText: TextView
    internal lateinit var statusText: TextView
    internal lateinit var gallowsView: GallowsView
    internal val letterButtons = mutableMapOf<Char, Button>()
    init { initView(); bindRound() }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        try {
            toneGenerator?.release()
        } catch (_: RuntimeException) {
            // Ignore release failures
        }
        toneGenerator = null
    }
    internal fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    internal class GallowsView(context: Context) : View(context) {
        private var wrongCount = 0

        private val gallowsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9CA3AF")
            strokeWidth = 6f * resources.displayMetrics.density
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }

        private val figurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F9FAFB")
            strokeWidth = 4f * resources.displayMetrics.density
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }

        fun setWrongCount(count: Int) {
            wrongCount = count
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            val cx = w * 0.5f
            val baseY = h * 0.90f
            val topY = h * 0.10f
            val postX = cx - h * 0.30f
            val ropeX = cx + h * 0.08f
            val ropeBottomY = h * 0.24f

            // Gallows frame
            canvas.drawLine(postX - h * 0.18f, baseY, postX + h * 0.26f, baseY, gallowsPaint)
            canvas.drawLine(postX, baseY, postX, topY, gallowsPaint)
            canvas.drawLine(postX, topY, ropeX, topY, gallowsPaint)
            canvas.drawLine(ropeX, topY, ropeX, ropeBottomY, gallowsPaint)

            val headRadius = h * 0.09f
            val headCenterY = ropeBottomY + headRadius
            val bodyTopY = headCenterY + headRadius
            val bodyBottomY = bodyTopY + h * 0.24f
            val armY = bodyTopY + h * 0.06f
            val armSpan = h * 0.12f
            val legSpan = h * 0.11f
            val legBottomY = bodyBottomY + h * 0.18f

            if (wrongCount >= 1) {
                canvas.drawCircle(ropeX, headCenterY, headRadius, figurePaint)
            }
            if (wrongCount >= 2) {
                canvas.drawLine(ropeX, bodyTopY, ropeX, bodyBottomY, figurePaint)
            }
            if (wrongCount >= 3) {
                canvas.drawLine(ropeX, armY, ropeX - armSpan, armY + h * 0.09f, figurePaint)
            }
            if (wrongCount >= 4) {
                canvas.drawLine(ropeX, armY, ropeX + armSpan, armY + h * 0.09f, figurePaint)
            }
            if (wrongCount >= 5) {
                canvas.drawLine(ropeX, bodyBottomY, ropeX - legSpan, legBottomY, figurePaint)
            }
            if (wrongCount >= 6) {
                canvas.drawLine(ropeX, bodyBottomY, ropeX + legSpan, legBottomY, figurePaint)
            }
        }
    }
}
