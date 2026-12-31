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
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.TriviaQuizView.*

internal fun TriviaQuizView.startNewRound() {
    handler.removeCallbacks(advanceRunnable)
    roundQuestions = questionBank.shuffled().take(TriviaQuizViewConsts.QUESTIONS_PER_ROUND)
    currentIndex = 0
    score = 0
    streak = 0
    bestStreak = 0
    correctCount = 0
    answeredCurrent = false

    quizCard.visibility = View.VISIBLE
    summaryCard.visibility = View.GONE
    showQuestion()
}

internal fun TriviaQuizView.updateHud() {
    val displayNum = (currentIndex + 1).coerceAtMost(TriviaQuizViewConsts.QUESTIONS_PER_ROUND)
    progressText.text = "Question $displayNum / ${TriviaQuizViewConsts.QUESTIONS_PER_ROUND}"
    val multiplier = currentMultiplier()
    streakText.text = if (streak > 1) "${streak}x Streak (${multiplier}x pts)" else ""
    scoreText.text = "Score: $score"
}

internal fun TriviaQuizView.currentMultiplier(): Int = when {
    streak >= 5 -> 3
    streak >= 3 -> 2
    else -> 1
}

internal fun TriviaQuizView.showQuestion() {
    answeredCurrent = false
    val q = roundQuestions[currentIndex]
    updateHud()
    categoryBadge.text = q.category.uppercase()
    questionText.text = q.question

    optionButtons.forEachIndexed { idx, btn ->
        btn.text = q.options[idx]
        btn.isEnabled = true
        btn.background = roundedBg(TriviaQuizViewConsts.BUTTON_DEFAULT_COLOR, 12, TriviaQuizViewConsts.BUTTON_BORDER_COLOR, 1)
    }
}

internal fun TriviaQuizView.onOptionSelected(selectedIndex: Int) {
    if (answeredCurrent) return
    answeredCurrent = true

    val q = roundQuestions[currentIndex]
    val isCorrect = selectedIndex == q.correctIndex

    if (isCorrect) {
        streak++
        correctCount++
        if (streak > bestStreak) bestStreak = streak
        score += TriviaQuizViewConsts.BASE_POINTS * currentMultiplier()
        playTone(ToneGenerator.TONE_PROP_ACK, 120)
    } else {
        streak = 0
        playTone(ToneGenerator.TONE_PROP_NACK, 200)
    }

    optionButtons.forEachIndexed { idx, btn ->
        btn.isEnabled = false
        val color = when {
            idx == q.correctIndex -> TriviaQuizViewConsts.CORRECT_COLOR
            idx == selectedIndex && !isCorrect -> TriviaQuizViewConsts.WRONG_COLOR
            else -> TriviaQuizViewConsts.BUTTON_DEFAULT_COLOR
        }
        btn.background = roundedBg(color, 12, if (color == TriviaQuizViewConsts.BUTTON_DEFAULT_COLOR) TriviaQuizViewConsts.BUTTON_BORDER_COLOR else color, 1)
    }

    updateHud()
    handler.postDelayed(advanceRunnable, TriviaQuizViewConsts.ADVANCE_DELAY_MS)
}

internal fun TriviaQuizView.showSummary() {
    quizCard.visibility = View.GONE
    summaryCard.visibility = View.VISIBLE
    progressText.text = "Finished ${TriviaQuizViewConsts.QUESTIONS_PER_ROUND} / ${TriviaQuizViewConsts.QUESTIONS_PER_ROUND}"
    streakText.text = ""
    scoreText.text = "Score: $score"
    summaryScoreText.text = "$score pts"
    summaryStatsText.text = "Correct: $correctCount / ${TriviaQuizViewConsts.QUESTIONS_PER_ROUND}\nBest Streak: $bestStreak"
    playTone(ToneGenerator.TONE_PROP_BEEP2, 180)
    session.finish(score, correctCount >= session.level.target, correctCount, "$correctCount / ${roundQuestions.size} correct")
}

internal fun TriviaQuizView.playTone(toneType: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(toneType, durationMs)
    } catch (_: Exception) {
        // Ignore audio playback errors on devices without tone support.
    }
}
