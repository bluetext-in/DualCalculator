package `in`.bluetext.dualcalculator.games

import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject

internal class RoundClock(private val now: () -> Long = SystemClock::elapsedRealtime) {
    private var elapsed = 0L
    private var started = -1L
    fun reset(ms: Long = 0) { elapsed = ms; started = -1L }
    fun resume() { if (started < 0) started = now() }
    fun millis() = elapsed + if (started < 0) 0 else now() - started
    fun seconds() = ((millis() + 999) / 1000).toInt().coerceAtLeast(1)
    fun pause() = reset(millis())
}

internal fun WordGuessView.bindRound() {
    session.saveRound = {
        JSONObject().put("target", targetWord).put("score", score).put("streak", streak)
            .put("rows", JSONArray(guesses.map { String(it).trimEnd() })).put("row", currentRow).toString()
    }
    session.loadRound = { raw ->
        val state = JSONObject(raw)
        score = state.getInt("score")
        streak = state.getInt("streak")
        startNewRound()
        targetWord = state.getString("target")
        currentRow = state.getInt("row")
        val lines = state.getJSONArray("rows")
        for (r in 0..currentRow) {
            val word = lines.getString(r)
            val result = if (r < currentRow) evaluateGuess(word, targetWord) else null
            for (c in word.indices) {
                guesses[r][c] = word[c]
                tiles[r][c]?.text = word[c].toString()
                if (result != null) {
                    val color = stateColor(result[c])
                    tiles[r][c]?.background = tileBg(color, color)
                    updateKeyColor(word[c], result[c])
                }
            }
        }
        currentCol = lines.getString(currentRow).length
    }
}

internal fun HangmanView.bindRound() {
    session.saveRound = {
        JSONObject().put("word", currentEntry.word).put("letters", guessedLetters.joinToString(""))
            .put("score", score).put("streak", streak).toString()
    }
    session.loadRound = { raw ->
        val state = JSONObject(raw)
        startNewWord()
        currentEntry = HangmanViewConsts.WORDS.first { it.word == state.getString("word") }
        score = state.getInt("score")
        streak = state.getInt("streak")
        for (ch in state.getString("letters")) {
            guessedLetters.add(ch)
            val hit = ch in currentEntry.word
            if (!hit) wrongGuesses++
            letterButtons[ch]?.apply {
                isEnabled = false
                background = roundedBg(
                    if (hit) HangmanViewConsts.KEY_HIT else HangmanViewConsts.KEY_MISS,
                    6f
                )
            }
        }
        statusText.text = "${HangmanViewConsts.MAX_WRONG - wrongGuesses} wrong guesses left"
        updateUi()
    }
}

internal fun WordScrambleView.bindRound() {
    session.saveRound = {
        JSONObject().put("word", currentEntry.word).put("ms", clock.millis()).put("hints", hintsUsed)
            .put("score", score).put("streak", streak).put("used", placedTiles.size)
            .put("letters", (placedTiles + poolTiles).joinToString("") { it.letter.toString() }).toString()
    }
    session.loadRound = { raw ->
        val state = JSONObject(raw)
        currentEntry = words.first { it.word == state.getString("word") }
        clueText.text = "Clue: ${currentEntry.clue}"
        clock.reset(state.getLong("ms"))
        hintsUsed = state.getInt("hints")
        score = state.getInt("score")
        streak = state.getInt("streak")
        poolTiles.clear()
        placedTiles.clear()
        val used = state.getInt("used")
        state.getString("letters").forEachIndexed { i, ch ->
            (if (i < used) placedTiles else poolTiles).add(WordScrambleView.Tile(i, ch))
        }
        updateScoreText()
        renderTiles()
    }
}

internal fun TriviaQuizView.bindRound() {
    session.saveRound = {
        JSONObject().put("questions", JSONArray(roundQuestions.map { questionBank.indexOf(it) }))
            .put("index", currentIndex).put("score", score).put("correct", correctCount)
            .put("streak", streak).put("best", bestStreak).put("answered", answeredCurrent).toString()
    }
    session.loadRound = { raw ->
        val state = JSONObject(raw)
        val ids = state.getJSONArray("questions")
        roundQuestions = List(ids.length()) { questionBank[ids.getInt(it)] }
        currentIndex = state.getInt("index")
        correctCount = state.getInt("correct")
        score = state.getInt("score")
        streak = state.getInt("streak")
        bestStreak = state.getInt("best")
        showQuestion()
        answeredCurrent = state.getBoolean("answered")
        if (answeredCurrent) optionButtons.forEach { it.isEnabled = false }
    }
}
