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

class HangmanView(
    context: Context,
    private val gameKey: String = "hangman",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    companion object {
        private const val MAX_WRONG = 6

        private val WORDS = listOf(
            // Animals
            WordEntry("TIGER", "Animals"),
            WordEntry("DOLPHIN", "Animals"),
            WordEntry("PENGUIN", "Animals"),
            WordEntry("GIRAFFE", "Animals"),
            WordEntry("ELEPHANT", "Animals"),
            WordEntry("CHEETAH", "Animals"),
            WordEntry("KANGAROO", "Animals"),
            WordEntry("OCTOPUS", "Animals"),
            WordEntry("FLAMINGO", "Animals"),
            // Space
            WordEntry("PLANET", "Space"),
            WordEntry("GALAXY", "Space"),
            WordEntry("COMET", "Space"),
            WordEntry("NEBULA", "Space"),
            WordEntry("ORBIT", "Space"),
            WordEntry("METEOR", "Space"),
            WordEntry("ECLIPSE", "Space"),
            WordEntry("SATURN", "Space"),
            WordEntry("COSMOS", "Space"),
            // Tech
            WordEntry("ANDROID", "Tech"),
            WordEntry("KOTLIN", "Tech"),
            WordEntry("SERVER", "Tech"),
            WordEntry("CIPHER", "Tech"),
            WordEntry("ROUTER", "Tech"),
            WordEntry("PYTHON", "Tech"),
            WordEntry("BINARY", "Tech"),
            WordEntry("WIDGET", "Tech"),
            WordEntry("PIXEL", "Tech"),
            // Food
            WordEntry("PIZZA", "Food"),
            WordEntry("MANGO", "Food"),
            WordEntry("WAFFLE", "Food"),
            WordEntry("NOODLE", "Food"),
            WordEntry("CHEESE", "Food"),
            WordEntry("PRETZEL", "Food"),
            WordEntry("AVOCADO", "Food"),
            WordEntry("COOKIE", "Food"),
            WordEntry("PASTA", "Food"),
            // Nature
            WordEntry("FOREST", "Nature"),
            WordEntry("CANYON", "Nature"),
            WordEntry("GLACIER", "Nature"),
            WordEntry("VOLCANO", "Nature"),
            WordEntry("RIVER", "Nature"),
            WordEntry("MEADOW", "Nature"),
            WordEntry("ISLAND", "Nature"),
            WordEntry("THUNDER", "Nature"),
            WordEntry("DESERT", "Nature")
        )
    }

    private var toneGenerator: ToneGenerator? = null
    private var currentEntry: WordEntry = WORDS.random()
    private val guessedLetters = mutableSetOf<Char>()
    private var wrongGuesses = 0
    private var score = 0
    private var streak = 0
    private var gameOver = false

    private val hudText: TextView
    private val categoryText: TextView
    private val wordText: TextView
    private val statusText: TextView
    private val gallowsView: GallowsView
    private val letterButtons = mutableMapOf<Char, Button>()

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.parseColor("#111827"))
        val pad = dp(12)
        setPadding(pad, pad, pad, pad)

        toneGenerator = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 60)
        } catch (_: RuntimeException) {
            null
        }

        // Top HUD row
        val hudRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        hudText = TextView(context).apply {
            setTextColor(Color.parseColor("#F9FAFB"))
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        val newWordBtn = Button(context).apply {
            text = "New Word"
            isAllCaps = false
            textSize = 13f
            setTextColor(Color.WHITE)
            background = roundedBg("#2563EB", 8f)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            minHeight = 0
            minimumHeight = 0
            setOnClickListener { startNewWord() }
        }

        hudRow.addView(hudText)
        hudRow.addView(newWordBtn)
        addView(hudRow)

        // Category hint
        categoryText = TextView(context).apply {
            setTextColor(Color.parseColor("#93C5FD"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(4))
        }
        addView(categoryText)

        // Gallows Canvas
        gallowsView = GallowsView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(180)).apply {
                topMargin = dp(4)
                bottomMargin = dp(8)
            }
        }
        addView(gallowsView)

        // Masked word display
        wordText = TextView(context).apply {
            setTextColor(Color.WHITE)
            textSize = 26f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            letterSpacing = 0.12f
            setPadding(0, dp(4), 0, dp(6))
        }
        addView(wordText)

        // Status text
        statusText = TextView(context).apply {
            setTextColor(Color.parseColor("#FBBF24"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        }
        addView(statusText)

        // On-screen A–Z keyboard
        val rows = listOf("ABCDEFGHI", "JKLMNOPQR", "STUVWXYZ")
        val keyboardContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        for (rowChars in rows) {
            val rowLayout = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                }
            }
            for (ch in rowChars) {
                val btn = Button(context).apply {
                    text = ch.toString()
                    isAllCaps = true
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    background = roundedBg("#374151", 6f)
                    setPadding(0, 0, 0, 0)
                    minWidth = 0
                    minimumWidth = 0
                    minHeight = 0
                    minimumHeight = 0
                    layoutParams = LayoutParams(0, dp(42), 1f).apply {
                        marginStart = dp(2)
                        marginEnd = dp(2)
                    }
                    setOnClickListener { onLetterPressed(ch) }
                }
                letterButtons[ch] = btn
                rowLayout.addView(btn)
            }
            keyboardContainer.addView(rowLayout)
        }
        addView(keyboardContainer)

        startNewWord()
    }

    private fun startNewWord() {
        val next = WORDS[Random.nextInt(WORDS.size)]
        currentEntry = if (WORDS.size > 1 && next == currentEntry) {
            WORDS[(WORDS.indexOf(next) + 1) % WORDS.size]
        } else {
            next
        }
        guessedLetters.clear()
        wrongGuesses = 0
        gameOver = false

        letterButtons.values.forEach { btn ->
            btn.isEnabled = true
            btn.setTextColor(Color.WHITE)
            btn.background = roundedBg("#374151", 6f)
        }

        statusText.text = "Guess a letter ($MAX_WRONG left)"
        statusText.setTextColor(Color.parseColor("#D1D5DB"))
        updateUi()
    }

    private fun onLetterPressed(ch: Char) {
        if (gameOver || ch in guessedLetters) return
        guessedLetters.add(ch)

        val btn = letterButtons[ch]
        btn?.isEnabled = false

        if (ch in currentEntry.word) {
            btn?.background = roundedBg("#16A34A", 6f)
            playTone(ToneGenerator.TONE_PROP_ACK, 80)
        } else {
            btn?.background = roundedBg("#DC2626", 6f)
            wrongGuesses++
            playTone(ToneGenerator.TONE_PROP_NACK, 120)
        }

        val won = currentEntry.word.all { it in guessedLetters }
        if (won) {
            gameOver = true
            streak++
            val roundPoints = (MAX_WRONG - wrongGuesses + 1) * 10
            score += roundPoints
            statusText.text = "You win! +$roundPoints pts"
            statusText.setTextColor(Color.parseColor("#4ADE80"))
            playTone(ToneGenerator.TONE_PROP_BEEP2, 220)
            onScore(gameKey, score)
        } else if (wrongGuesses >= MAX_WRONG) {
            gameOver = true
            streak = 0
            statusText.text = "Game over! Word: ${currentEntry.word}"
            statusText.setTextColor(Color.parseColor("#F87171"))
            playTone(ToneGenerator.TONE_SUP_ERROR, 260)
        } else {
            val left = MAX_WRONG - wrongGuesses
            statusText.text = "$left wrong ${if (left == 1) "guess" else "guesses"} left"
            statusText.setTextColor(Color.parseColor("#D1D5DB"))
        }

        updateUi()
    }

    private fun updateUi() {
        hudText.text = "Score: $score  |  Streak: $streak"
        categoryText.text = "Category: ${currentEntry.category}"
        wordText.text = currentEntry.word.map { ch ->
            if (ch in guessedLetters || gameOver) ch else '_'
        }.joinToString(" ")
        gallowsView.setWrongCount(wrongGuesses)
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(toneType, durationMs)
        } catch (_: RuntimeException) {
            // Ignore audio failures on restricted devices
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        try {
            toneGenerator?.release()
        } catch (_: RuntimeException) {
            // Ignore release failures
        }
        toneGenerator = null
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun roundedBg(hexColor: String, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * resources.displayMetrics.density
            setColor(Color.parseColor(hexColor))
        }
    }

    private class GallowsView(context: Context) : View(context) {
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
