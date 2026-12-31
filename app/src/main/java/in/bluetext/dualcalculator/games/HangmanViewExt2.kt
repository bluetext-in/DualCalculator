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
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.HangmanView.*

internal fun HangmanView.onLetterPressed(ch: Char) {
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
        val roundPoints = (HangmanViewConsts.MAX_WRONG - wrongGuesses + 1) * 10
        score += roundPoints
        statusText.text = "You win! +$roundPoints pts"
        statusText.setTextColor(Color.parseColor("#4ADE80"))
        playTone(ToneGenerator.TONE_PROP_BEEP2, 220)
        session.finish(1, true, HangmanViewConsts.MAX_WRONG - wrongGuesses, currentEntry.word)
    } else if (wrongGuesses >= HangmanViewConsts.MAX_WRONG) {
        gameOver = true
        streak = 0
        statusText.text = "Game over! Word: ${currentEntry.word}"
        session.finish(0, false, title = "Word: ${currentEntry.word}")
        statusText.setTextColor(Color.parseColor("#F87171"))
        playTone(ToneGenerator.TONE_SUP_ERROR, 260)
    } else {
        val left = HangmanViewConsts.MAX_WRONG - wrongGuesses
        statusText.text = "$left wrong ${if (left == 1) "guess" else "guesses"} left"
        statusText.setTextColor(Color.parseColor("#D1D5DB"))
    }

    updateUi()
}

internal fun HangmanView.updateUi() {
    hudText.text = "Score: $score  |  Streak: $streak"
    categoryText.text = "Category: ${currentEntry.category}"
    wordText.text = currentEntry.word.map { ch ->
        if (ch in guessedLetters || gameOver) ch else '_'
    }.joinToString(" ")
    gallowsView.setWrongCount(wrongGuesses)
}

internal fun HangmanView.playTone(toneType: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(toneType, durationMs)
    } catch (_: RuntimeException) {
        // Ignore audio failures on restricted devices
    }
}

internal fun HangmanView.roundedBg(hexColor: String, radiusDp: Float): GradientDrawable {
    return GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusDp * resources.displayMetrics.density
        setColor(Color.parseColor(hexColor))
    }
}
