package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.media.ToneGenerator
import kotlin.math.max
import `in`.bluetext.dualcalculator.games.ArrowDuelView.*

internal fun ArrowDuelView.duelcanvasview_updateArrow(view: DuelCanvasView, dt: Float) = with(view) {
    if (!arrow.active) return@with
    arrow.vx += wind * dt; arrow.vy += gravity * dt
    arrow.x += arrow.vx * dt; arrow.y += arrow.vy * dt
    arrow.trailX[arrow.trailNext] = arrow.x; arrow.trailY[arrow.trailNext] = arrow.y
    arrow.trailNext = (arrow.trailNext + 1) % arrow.trailX.size
    arrow.trailCount = (arrow.trailCount + 1).coerceAtMost(arrow.trailX.size)
    val target = if (arrow.ownerLeft) rightArcher else leftArcher
    headRect.set(target.x - 12f, target.groundY - 73f, target.x + 12f, target.groundY - 50f)
    bodyRect.set(target.x - 13f, target.groundY - 50f, target.x + 13f, target.groundY - 24f)
    legRect.set(target.x - 14f, target.groundY - 24f, target.x + 14f, target.groundY)
    val headHit = headRect.contains(arrow.x, arrow.y)
    val bodyHit = bodyRect.contains(arrow.x, arrow.y)
    val legHit = legRect.contains(arrow.x, arrow.y)
    if (headHit || bodyHit || legHit) {
        val dmg = if (headHit) 50 else if (bodyHit) 30 else 15
        val label = if (headHit) "HEADSHOT -50" else if (bodyHit) "-30" else "LEG -15"
        val color = if (headHit) Color.rgb(250, 204, 21) else if (bodyHit) Color.rgb(251, 146, 60) else Color.rgb(248, 113, 113)
        target.hp = max(0, target.hp - dmg); target.hitFlash = 1f
        if (arrow.ownerLeft) matchScore += dmg * if (headHit) 2 else 1
        spawnText(label, target.x, target.groundY - 82f, color, 1.15f)
        feedbackLabel = if (headHit) "PERFECT HIT" else "HIT"; feedbackTimer = 0.42f
        hitstopTimer = if (headHit) 0.07f else 0.045f; shakeTimer = if (headHit) 0.16f else 0.1f
        gameCanvas.performHapticFeedback(if (headHit) android.view.HapticFeedbackConstants.CONFIRM else android.view.HapticFeedbackConstants.KEYBOARD_TAP)
        playTone(if (headHit) ToneGenerator.TONE_SUP_PIP else ToneGenerator.TONE_PROP_BEEP2, if (headHit) 180 else 110)
        arrow.active = false; onTurnFinished(); return@with
    }
    if (arrow.x < -30f || arrow.x > worldW + 30f || arrow.y > worldH + 30f) {
        arrow.active = false; onTurnFinished(); return@with
    }
    if (arrow.x in 0f..worldW && arrow.y >= getGroundY(arrow.x)) {
        arrow.active = false; spawnText("MISS", arrow.x, arrow.y - 18f, Color.WHITE, 0.8f); onTurnFinished()
    }
}
