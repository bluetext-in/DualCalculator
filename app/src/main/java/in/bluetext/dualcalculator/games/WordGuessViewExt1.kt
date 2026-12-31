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
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.WordGuessView.*

internal fun WordGuessView.initToneGenerator() {
    toneGenerator = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (_: Exception) {
        null
    }
}

internal fun WordGuessView.playTone(tone: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(tone, durationMs)
    } catch (_: Exception) {
        // Ignore audio hardware failures.
    }
}

internal fun WordGuessView.buildUi() {
    // HUD row
    val hudRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        }
    }

    scoreText = TextView(context).apply {
        setTextColor(WordGuessViewConsts.COLOR_TEXT)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Typeface.DEFAULT_BOLD
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
    }

    streakText = TextView(context).apply {
        setTextColor(WordGuessViewConsts.COLOR_PRESENT)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
    }

    val newWordBtn = Button(context).apply {
        text = "New Word"
        isAllCaps = false
        setTextColor(WordGuessViewConsts.COLOR_TEXT)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        background = roundedBg(WordGuessViewConsts.COLOR_KEY_DEFAULT, 8f)
        setPadding(dp(12), dp(6), dp(12), dp(6))
        minHeight = 0
        minimumHeight = 0
        setOnClickListener {
            playTone(ToneGenerator.TONE_PROP_BEEP, 40)
            session.restart()
        }
    }

    hudRow.addView(scoreText)
    hudRow.addView(streakText)
    hudRow.addView(newWordBtn)
    addView(hudRow)

    // Status message
    statusText = TextView(context).apply {
        setTextColor(WordGuessViewConsts.COLOR_MUTED)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        }
    }
    addView(statusText)

    // 6x5 Board
    val boardContainer = LinearLayout(context).apply {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, 0, 1f)
    }

    for (r in 0 until WordGuessViewConsts.MAX_ROWS) {
        val rowLayout = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
        }
        for (c in 0 until WordGuessViewConsts.WORD_LENGTH) {
            val tile = TextView(context).apply {
                gravity = Gravity.CENTER
                setTextColor(WordGuessViewConsts.COLOR_TEXT)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
                typeface = Typeface.DEFAULT_BOLD
                background = tileBg(WordGuessViewConsts.COLOR_TILE_EMPTY, WordGuessViewConsts.COLOR_TILE_BORDER)
                layoutParams = LayoutParams(dp(48), dp(48)).apply {
                    if (c < WordGuessViewConsts.WORD_LENGTH - 1) marginEnd = dp(6)
                }
            }
            tiles[r][c] = tile
            rowLayout.addView(tile)
        }
        boardContainer.addView(rowLayout)
    }
    addView(boardContainer)

    // On-screen QWERTY Keyboard
    val keyboard = LinearLayout(context).apply {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        }
    }

    WordGuessViewConsts.KEY_ROWS.forEach { rowKeys ->
        val keyRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(5)
            }
        }
        rowKeys.forEach { label ->
            val isAction = label == "ENTER" || label == "⌫"
            val weight = if (isAction) 1.5f else 1f
            val btn = Button(context).apply {
                text = label
                isAllCaps = false
                setTextColor(WordGuessViewConsts.COLOR_TEXT)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (label == "ENTER") 11f else 13f)
                typeface = Typeface.DEFAULT_BOLD
                background = roundedBg(WordGuessViewConsts.COLOR_KEY_DEFAULT, 6f)
                setPadding(dp(2), dp(2), dp(2), dp(2))
                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0
                layoutParams = LayoutParams(0, dp(42), weight).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                setOnClickListener { onKeyPress(label) }
            }
            if (label.length == 1 && label[0] in 'A'..'Z') {
                keyButtons[label[0]] = btn
            }
            keyRow.addView(btn)
        }
        keyboard.addView(keyRow)
    }
    addView(keyboard)
}
