package `in`.bluetext.dualcalculator.games
import android.graphics.Color
import kotlin.random.Random
import android.view.animation.OvershootInterpolator
import `in`.bluetext.dualcalculator.games.WordGuessView.*

internal fun WordGuessView.startNewRound() {
    targetWord = WordGuessViewConsts.WORDS[Random.nextInt(WordGuessViewConsts.WORDS.size)]
    currentRow = 0
    currentCol = 0
    gameOver = false
    keyStates.clear()

    for (r in 0 until WordGuessViewConsts.MAX_ROWS) {
        for (c in 0 until WordGuessViewConsts.WORD_LENGTH) {
            guesses[r][c] = ' '
            tiles[r][c]?.apply {
                animate().cancel()
                text = ""
                background = tileBg(WordGuessViewConsts.COLOR_TILE_EMPTY, WordGuessViewConsts.COLOR_TILE_BORDER)
                rotationY = 0f
                scaleX = 1f
                scaleY = 1f
            }
        }
    }
    keyButtons.values.forEach { btn ->
        btn.background = roundedBg(WordGuessViewConsts.COLOR_KEY_DEFAULT, 6f)
    }
    updateHud()
    statusText.text = "GUESS THE 5-LETTER WORD"
    statusText.setTextColor(WordGuessViewConsts.COLOR_MUTED)
}

internal fun WordGuessView.updateHud() {
    scoreText.text = "Score: $score"
    streakText.text = "Streak: $streak"
}

internal fun WordGuessView.onKeyPress(label: String) {
    if (gameOver) return
    when (label) {
        "⌫" -> handleBackspace()
        "ENTER" -> handleEnter()
        else -> handleLetter(label[0])
    }
}

internal fun WordGuessView.handleLetter(ch: Char) {
    if (currentCol >= WordGuessViewConsts.WORD_LENGTH) return
    guesses[currentRow][currentCol] = ch
    tiles[currentRow][currentCol]?.apply {
        text = ch.toString()
        background = tileBg(WordGuessViewConsts.COLOR_SURFACE, WordGuessViewConsts.COLOR_TILE_ACTIVE_BORDER)
        animate().cancel()
        scaleX = 0.92f
        scaleY = 0.92f
        animate().scaleX(1f).scaleY(1f).setDuration(150).setInterpolator(OvershootInterpolator(2.2f)).start()
    }
    currentCol++
    ctx.audio.playMaterial("card", 0.55f)
    ctx.haptics.light()
}

internal fun WordGuessView.handleBackspace() {
    if (currentCol <= 0) return
    currentCol--
    guesses[currentRow][currentCol] = ' '
    tiles[currentRow][currentCol]?.apply {
        text = ""
        background = tileBg(WordGuessViewConsts.COLOR_TILE_EMPTY, WordGuessViewConsts.COLOR_TILE_BORDER)
    }
    ctx.audio.playSfx("click")
    ctx.haptics.light()
}

internal fun WordGuessView.handleEnter() {
    if (currentCol < WordGuessViewConsts.WORD_LENGTH) {
        statusText.text = "Need ${WordGuessViewConsts.WORD_LENGTH} letters"
        statusText.setTextColor(WordGuessViewConsts.COLOR_PRESENT)
        ctx.audio.playSfx("over")
        ctx.haptics.error()
        return
    }

    val guess = String(guesses[currentRow])
    val result = evaluateGuess(guess, targetWord)

    for (c in 0 until WordGuessViewConsts.WORD_LENGTH) {
        val state = result[c]
        val color = stateColor(state)
        tiles[currentRow][c]?.apply {
            background = tileBg(color, color)
            rotationY = 0f
            animate().rotationY(360f).setStartDelay(c * 42L).setDuration(240).start()
        }
        updateKeyColor(guess[c], state)
    }

    if (guess == targetWord) {
        gameOver = true
        val roundPoints = (WordGuessViewConsts.MAX_ROWS - currentRow) * 100
        score += roundPoints
        streak++
        updateHud()
        statusText.text = "Solved! +$roundPoints pts"
        statusText.setTextColor(WordGuessViewConsts.COLOR_EXACT)
        ctx.haptics.success()
        session.finish(currentRow + 1, true, title = "Solved in ${currentRow + 1}")
        return
    }

    currentRow++
    currentCol = 0

    if (currentRow >= WordGuessViewConsts.MAX_ROWS) {
        gameOver = true
        streak = 0
        updateHud()
        statusText.text = "Word was $targetWord"
        session.finish(0, false, title = "Word: $targetWord")
        statusText.setTextColor(Color.parseColor("#F87171"))
        ctx.haptics.error()
    } else {
        statusText.text = "${WordGuessViewConsts.MAX_ROWS - currentRow} tries left"
        statusText.setTextColor(WordGuessViewConsts.COLOR_MUTED)
        ctx.audio.playSfx("move")
        ctx.haptics.light()
    }
}

internal fun WordGuessView.evaluateGuess(guess: String, target: String): Array<LetterState> {
    val result = Array(WordGuessViewConsts.WORD_LENGTH) { LetterState.ABSENT }
    val remainingCounts = IntArray(26)

    for (i in 0 until WordGuessViewConsts.WORD_LENGTH) {
        if (guess[i] == target[i]) {
            result[i] = LetterState.EXACT
        } else {
            remainingCounts[target[i] - 'A']++
        }
    }
    for (i in 0 until WordGuessViewConsts.WORD_LENGTH) {
        if (result[i] == LetterState.EXACT) continue
        val idx = guess[i] - 'A'
        if (idx in 0..25 && remainingCounts[idx] > 0) {
            result[i] = LetterState.PRESENT
            remainingCounts[idx]--
        }
    }
    return result
}

internal fun WordGuessView.updateKeyColor(ch: Char, newState: LetterState) {
    val prev = keyStates[ch] ?: LetterState.UNUSED
    if (newState.priority > prev.priority) {
        keyStates[ch] = newState
        keyButtons[ch]?.background = roundedBg(stateColor(newState), 6f)
    }
}

internal fun WordGuessView.stateColor(state: LetterState): Int = when (state) {
    LetterState.EXACT -> WordGuessViewConsts.COLOR_EXACT
    LetterState.PRESENT -> WordGuessViewConsts.COLOR_PRESENT
    LetterState.ABSENT -> WordGuessViewConsts.COLOR_ABSENT
    LetterState.UNUSED -> WordGuessViewConsts.COLOR_KEY_DEFAULT
}
