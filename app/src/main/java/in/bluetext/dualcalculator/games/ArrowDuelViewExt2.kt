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
        } else {
            rightArcher.roundsWon++
            roundBanner = "CPU WINS ROUND $roundNumber"
            playTone(ToneGenerator.TONE_PROP_NACK, 260)
        }

        if (leftArcher.roundsWon >= 2 || rightArcher.roundsWon >= 2) {
            phase = Phase.MATCH_OVER
            phaseTimer = 0f
            if (leftArcher.roundsWon >= 2) {
                roundBanner = "VICTORY! TAP TO REPLAY"
                onScore(gameKey, matchScore)
            } else {
                roundBanner = "DEFEAT! TAP TO REPLAY"
                onScore(gameKey, matchScore)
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
    // Clouds drift
    for (c in clouds) {
        c.x += (c.speed + wind * 0.18f) * dt
        if (c.x > worldW + 90f) c.x = -90f
        if (c.x < -90f) c.x = worldW + 90f
    }

    // Hit flash decay
    if (leftArcher.hitFlash > 0f) leftArcher.hitFlash = max(0f, leftArcher.hitFlash - dt * 3f)
    if (rightArcher.hitFlash > 0f) rightArcher.hitFlash = max(0f, rightArcher.hitFlash - dt * 3f)

    // Floating texts
    val iter = floatingTexts.iterator()
    while (iter.hasNext()) {
        val ft = iter.next()
        ft.life -= dt
        ft.y -= 28f * dt
        if (ft.life <= 0f) iter.remove()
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

internal fun ArrowDuelView.duelcanvasview_updateArrow(view: DuelCanvasView, dt: Float) = with(view) {
    if (!arrow.active) return@with
    arrow.vx += wind * dt
    arrow.vy += gravity * dt
    arrow.x += arrow.vx * dt
    arrow.y += arrow.vy * dt

    arrow.trail.add(Pair(arrow.x, arrow.y))
    if (arrow.trail.size > 18) arrow.trail.removeAt(0)

    // Check hit against target archer
    val target = if (arrow.ownerLeft) rightArcher else leftArcher
    val headHit = target.headRect().contains(arrow.x, arrow.y)
    val bodyHit = target.bodyRect().contains(arrow.x, arrow.y)
    val legHit = target.legRect().contains(arrow.x, arrow.y)

    if (headHit || bodyHit || legHit) {
        val (dmg, label, color) = when {
            headHit -> Triple(50, "HEADSHOT -50", Color.parseColor("#facc15"))
            bodyHit -> Triple(30, "-30", Color.parseColor("#fb923c"))
            else -> Triple(15, "LEG -15", Color.parseColor("#f87171"))
        }
        target.hp = max(0, target.hp - dmg)
        target.hitFlash = 1f
        if (arrow.ownerLeft) matchScore += dmg * (if (headHit) 2 else 1)
        spawnText(label, target.x, target.groundY - 82f, color, 1.15f)
        playTone(
            if (headHit) ToneGenerator.TONE_SUP_PIP else ToneGenerator.TONE_PROP_BEEP2,
            if (headHit) 180 else 110
        )
        arrow.active = false
        onTurnFinished()
        return@with
    }

    // Out of bounds or ground hit
    if (arrow.x < -30f || arrow.x > worldW + 30f || arrow.y > worldH + 30f) {
        arrow.active = false
        onTurnFinished()
        return@with
    }
    if (arrow.x in 0f..worldW && arrow.y >= getGroundY(arrow.x)) {
        arrow.active = false
        spawnText("MISS", arrow.x, arrow.y - 18f, Color.WHITE, 0.8f)
        onTurnFinished()
    }
}
