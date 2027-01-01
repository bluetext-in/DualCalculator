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
import android.view.animation.CycleInterpolator
import android.view.animation.OvershootInterpolator
import `in`.bluetext.dualcalculator.games.HangmanView.*

internal fun HangmanView.onLetterPressed(ch: Char) {
    if (gameOver || ch in guessedLetters) return
    guessedLetters.add(ch)

    val btn = letterButtons[ch]
    btn?.isEnabled = false

    if (ch in currentEntry.word) {
        btn?.background = roundedBg(HangmanViewConsts.KEY_HIT, 6f)
        ctx.audio.playMaterial("pencil", 0.6f)
        ctx.haptics.light()
    } else {
        btn?.background = roundedBg(HangmanViewConsts.KEY_MISS, 6f)
        wrongGuesses++
        ctx.audio.playMaterial("wood")
        ctx.haptics.medium()
        gallowsView.animate().cancel()
        gallowsView.animate().translationXBy(dp(4).toFloat())
            .setInterpolator(CycleInterpolator(3f)).setDuration(240)
            .withEndAction { gallowsView.translationX = 0f }.start()
    }
    btn?.animate()?.cancel()
    btn?.scaleX = 0.9f
    btn?.scaleY = 0.9f
    btn?.animate()?.scaleX(1f)?.scaleY(1f)?.setDuration(170)
        ?.setInterpolator(OvershootInterpolator(2f))?.start()

    val won = currentEntry.word.all { it in guessedLetters }
    if (won) {
        gameOver = true
        streak++
        val roundPoints = (HangmanViewConsts.MAX_WRONG - wrongGuesses + 1) * 10
        score += roundPoints
        statusText.text = "You win! +$roundPoints pts"
        statusText.setTextColor(HangmanViewConsts.COLOR_ACCENT)
        session.finish(1, true, HangmanViewConsts.MAX_WRONG - wrongGuesses, currentEntry.word)
    } else if (wrongGuesses >= HangmanViewConsts.MAX_WRONG) {
        gameOver = true
        streak = 0
        statusText.text = "Game over! Word: ${currentEntry.word}"
        session.finish(0, false, title = "Word: ${currentEntry.word}")
        statusText.setTextColor(Color.parseColor("#F09090"))
    } else {
        val left = HangmanViewConsts.MAX_WRONG - wrongGuesses
        statusText.text = "$left wrong ${if (left == 1) "guess" else "guesses"} left"
        statusText.setTextColor(HangmanViewConsts.COLOR_MUTED)
    }

    updateUi()
}

internal fun HangmanView.updateUi() {
    hudText.text = "Score: $score  |  Streak: $streak"
    categoryText.text = "Category: ${currentEntry.category}"
    val masked = StringBuilder(currentEntry.word.length * 2)
    for (ch in currentEntry.word) {
        if (masked.isNotEmpty()) masked.append(' ')
        masked.append(if (ch in guessedLetters || gameOver) ch else '_')
    }
    wordText.text = masked
    gallowsView.setWrongCount(wrongGuesses)
}

internal fun HangmanView.roundedBg(hexColor: String, radiusDp: Float): GradientDrawable {
    return GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusDp * resources.displayMetrics.density
        orientation = GradientDrawable.Orientation.TL_BR
        val fill = Color.parseColor(hexColor)
        setColors(intArrayOf(
            Color.rgb((Color.red(fill) * 1.13f).toInt().coerceAtMost(255),
                (Color.green(fill) * 1.13f).toInt().coerceAtMost(255),
                (Color.blue(fill) * 1.13f).toInt().coerceAtMost(255)), fill
        ))
        setStroke(dp(1), Color.parseColor(HangmanViewConsts.KEY_STROKE))
    }
}
