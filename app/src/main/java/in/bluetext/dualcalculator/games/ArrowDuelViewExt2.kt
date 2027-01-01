package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ArrowDuelView.*

internal fun ArrowDuelView.duelcanvasview_onTurnFinished(view: DuelCanvasView) = with(view) {
    if (shotCount % 4 == 0) {
        shiftWind()
        spawnText("WIND SHIFT!", worldW / 2f, 120f, Color.parseColor("#fef08a"), 1.2f)
    }
    if (leftArcher.hp <= 0 || rightArcher.hp <= 0) {
        val playerWonRound = rightArcher.hp <= 0
        if (playerWonRound) {
            leftArcher.roundsWon++
            matchScore += 100 + leftArcher.hp
            roundBanner = "YOU WIN ROUND $roundNumber"
            playTone(ToneGenerator.TONE_PROP_ACK, 260)
            gameCanvas.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
        } else {
            rightArcher.roundsWon++
            roundBanner = "CPU WINS ROUND $roundNumber"
            playTone(ToneGenerator.TONE_PROP_NACK, 260)
            gameCanvas.performHapticFeedback(android.view.HapticFeedbackConstants.REJECT)
        }

        if (leftArcher.roundsWon >= 2 || rightArcher.roundsWon >= 2) {
            phase = Phase.MATCH_OVER
            phaseTimer = 0f
            if (leftArcher.roundsWon >= 2) {
                ladderWins++
                bestOpponent = max(bestOpponent, opponent)
                if (session != null) {
                    roundBanner = "OPPONENT $opponent DOWN"
                    resultLabel = "Score $matchScore"
                    session?.finish(matchScore, true, metric = matchScore, title = "Opponent defeated")
                } else if (opponent >= 10) {
                    runComplete = true
                    roundBanner = "LADDER COMPLETE"
                    resultLabel = "10 opponents · score $matchScore · tap to replay"
                    if (!resultSubmitted) { resultSubmitted = true; onScore(gameKey, matchScore) }
                } else {
                    opponent++
                    roundBanner = "OPPONENT DOWN"
                    resultLabel = "Tap to challenge opponent $opponent / 10"
                }
            } else {
                roundBanner = "DEFEATED"
                resultLabel = "Opponent $opponent · tap to retry"
                if (session != null) session?.finish(matchScore, false, metric = matchScore, title = "Duel lost")
                else if (!resultSubmitted) { resultSubmitted = true; onScore(gameKey, matchScore) }
            }
        } else {
            phase = Phase.ROUND_OVER
            phaseTimer = 2.0f
        }
        return@with
    }

    currentTurnLeft = !currentTurnLeft
    if (currentTurnLeft) {
        phase = Phase.PLAYER_AIM
    } else {
        beginAiTurn()
    }
}
internal fun ArrowDuelView.duelcanvasview_update(view: DuelCanvasView, dt: Float) = with(view) {
    if (pausedByHost) return@with
    animTime += dt
    if (!started) return@with
    if (shakeTimer > 0f) {
        shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
        shakePhase += dt * 46f
    }
    if (feedbackTimer > 0f) feedbackTimer = (feedbackTimer - dt).coerceAtLeast(0f)
    if (hitstopTimer > 0f) {
        hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
        return@with
    }
    // Clouds drift
    for (i in clouds.indices) {
        val c = clouds[i]
        c.x += (c.speed + wind * 0.18f) * dt
        if (c.x > worldW + 90f) c.x = -90f
        if (c.x < -90f) c.x = worldW + 90f
    }

    // Hit flash decay
    if (leftArcher.hitFlash > 0f) leftArcher.hitFlash = max(0f, leftArcher.hitFlash - dt * 3f)
    if (rightArcher.hitFlash > 0f) rightArcher.hitFlash = max(0f, rightArcher.hitFlash - dt * 3f)

    // Floating texts
    var textIndex = floatingTexts.lastIndex
    while (textIndex >= 0) {
        val ft = floatingTexts[textIndex]
        ft.life -= dt
        ft.y -= 28f * dt
        if (ft.life <= 0f) floatingTexts.removeAt(textIndex)
        textIndex--
    }

    when (phase) {
        Phase.ARROW_FLYING -> updateArrow(dt)
        Phase.AI_THINK -> {
            phaseTimer -= dt
            if (phaseTimer <= 0f) {
                computeAiShot()
                phase = Phase.AI_AIM
                phaseTimer = 0.6f
            }
        }
        Phase.AI_AIM -> {
            phaseTimer -= dt
            val t = (1f - (phaseTimer / 0.6f)).coerceIn(0f, 1f)
            val ease = 1f - (1f - t).pow(3)
            rightArcher.aimAngle = aiStartAngle + (aiTargetAngle - aiStartAngle) * ease
            rightArcher.aimPower = aiStartPower + (aiTargetPower - aiStartPower) * ease
            if (phaseTimer <= 0f) {
                fireArrow(false, aiTargetAngle, aiTargetPower)
            }
        }
        Phase.ROUND_OVER -> {
            phaseTimer -= dt
            if (phaseTimer <= 0f) {
                roundNumber++
                startNewRound()
            }
        }
        else -> {}
        }
}
