package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.HangmanView.*

internal fun HangmanView.initView() {
    orientation = VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    background = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.parseColor("#132235"), HangmanViewConsts.COLOR_BG)
    )
    val pad = dp(12)
    setPadding(pad, pad, pad, pad)

    // Top HUD row
    val hudRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    hudText = TextView(context).apply {
        setTextColor(HangmanViewConsts.COLOR_INK)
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
        elevation = dp(3).toFloat()
        setPadding(dp(12), dp(6), dp(12), dp(6))
        minHeight = 0
        minimumHeight = 0
        setOnClickListener {
            ctx.audio.playSfx("click")
            ctx.haptics.light()
            session.restart()
        }
    }

    hudRow.addView(hudText)
    hudRow.addView(newWordBtn)
    addView(hudRow)

    // Category hint
    categoryText = TextView(context).apply {
        setTextColor(HangmanViewConsts.COLOR_ACCENT)
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setPadding(0, dp(8), 0, dp(4))
    }
    addView(categoryText)

    // Gallows Canvas
    gallowsView = GallowsView(context).apply {
        elevation = dp(4).toFloat()
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(180)).apply {
            topMargin = dp(4)
            bottomMargin = dp(8)
        }
    }
    addView(gallowsView)

    // Masked word display
    wordText = TextView(context).apply {
        setTextColor(HangmanViewConsts.COLOR_INK)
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
                setTextColor(HangmanViewConsts.COLOR_INK)
                background = roundedBg(HangmanViewConsts.KEY_IDLE, 6f)
                elevation = dp(2).toFloat()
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

}

internal fun HangmanView.startNewWord() {
    val next = HangmanViewConsts.WORDS[Random.nextInt(HangmanViewConsts.WORDS.size)]
    currentEntry = if (HangmanViewConsts.WORDS.size > 1 && next == currentEntry) {
        HangmanViewConsts.WORDS[(HangmanViewConsts.WORDS.indexOf(next) + 1) % HangmanViewConsts.WORDS.size]
    } else {
        next
    }
    guessedLetters.clear()
    wrongGuesses = 0
    gameOver = false

    letterButtons.values.forEach { btn ->
        btn.isEnabled = true
        btn.setTextColor(Color.WHITE)
        btn.background = roundedBg(HangmanViewConsts.KEY_IDLE, 6f)
    }

    statusText.text = "Guess a letter (${HangmanViewConsts.MAX_WRONG} left)"
    statusText.setTextColor(HangmanViewConsts.COLOR_MUTED)
    updateUi()
}
