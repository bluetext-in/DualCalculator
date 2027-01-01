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

internal fun ArrowDuelView.duelcanvasview_releaseResources(view: DuelCanvasView) = with(view) {
    try {
        toneGen?.release()
    } catch (_: Exception) {
    }
    toneGen = null
}

internal fun ArrowDuelView.duelcanvasview_playTone(view: DuelCanvasView, tone: Int, durationMs: Int) = with(view) {
    if (!isSoundOn()) return@with
    try {
        toneGen?.startTone(tone, durationMs)
    } catch (_: Exception) {
    }
}

internal fun ArrowDuelView.duelcanvasview_initClouds(view: DuelCanvasView) = with(view) {
    clouds.clear()
    clouds.add(DuelCloud(110f, 80f, 1.0f, 14f))
    clouds.add(DuelCloud(320f, 60f, 0.85f, 10f))
    clouds.add(DuelCloud(540f, 95f, 1.2f, 18f))
    clouds.add(DuelCloud(740f, 70f, 0.9f, 12f))
    clouds.add(DuelCloud(880f, 110f, 0.75f, 16f))
}

internal fun ArrowDuelView.duelcanvasview_generateTerrain(view: DuelCanvasView) = with(view) {
    val baseLeft = 365f + Random.nextFloat() * 45f
    val baseRight = 365f + Random.nextFloat() * 45f
    val valleyDepth = 55f + Random.nextFloat() * 60f
    val valleyCenter = 430f + Random.nextFloat() * 100f
    val valleyWidth = 150f + Random.nextFloat() * 80f

    for (i in 0..worldW.toInt()) {
        val x = i.toFloat()
        val t = x / worldW
        val base = baseLeft * (1f - t) + baseRight * t
        val dist = (x - valleyCenter) / valleyWidth
        val dip = valleyDepth * kotlin.math.exp(-dist * dist * 2.2f)
        val ripple = sin(x * 0.025f) * 4f
        terrainY[i] = (base + dip + ripple).coerceIn(330f, 505f)
    }

    terrainPath.reset()
    terrainPath.moveTo(0f, worldH)
    for (i in 0..worldW.toInt() step 4) {
        terrainPath.lineTo(i.toFloat(), terrainY[i])
    }
    terrainPath.lineTo(worldW, terrainY[worldW.toInt()])
    terrainPath.lineTo(worldW, worldH)
    terrainPath.close()

    farHillsPath.reset()
    farHillsPath.moveTo(0f, worldH)
    val hillSeed = Random.nextFloat() * 6f
    for (i in 0..worldW.toInt() step 16) {
        val x = i.toFloat()
        val y = 315f - sin(x * 0.008f + hillSeed) * 42f - cos(x * 0.017f) * 18f
        farHillsPath.lineTo(x, y)
    }
    farHillsPath.lineTo(worldW, worldH)
    farHillsPath.close()

    leftArcher.x = 120f + Random.nextFloat() * 45f
    rightArcher.x = 795f + Random.nextFloat() * 45f
    leftArcher.groundY = getGroundY(leftArcher.x)
    rightArcher.groundY = getGroundY(rightArcher.x)
}

internal fun ArrowDuelView.duelcanvasview_getGroundY(view: DuelCanvasView, x: Float): Float = with(view) {
    val idx = x.toInt().coerceIn(0, worldW.toInt())
    return@with terrainY[idx]
}

internal fun ArrowDuelView.duelcanvasview_startNewRound(view: DuelCanvasView) = with(view) {
    leftArcher.hp = 100
    rightArcher.hp = 100
    leftArcher.hitFlash = 0f
    rightArcher.hitFlash = 0f
    leftArcher.aimAngle = -0.55f
    leftArcher.aimPower = 0f
    rightArcher.aimAngle = (PI + 0.55).toFloat()
    rightArcher.aimPower = 0f
    arrow.active = false
    arrow.trailCount = 0
    arrow.trailNext = 0
    floatingTexts.clear()
    generateTerrain()
    shiftWind()
    currentTurnLeft = (roundNumber % 2 == 1)
    if (currentTurnLeft) {
        phase = Phase.PLAYER_AIM
    } else {
        phase = Phase.AI_THINK
        phaseTimer = 0.7f
    }
}

internal fun ArrowDuelView.duelcanvasview_restartMatch(view: DuelCanvasView) = with(view) {
    if (opponent > 10 || runComplete) {
        opponent = 1
        ladderWins = 0
        matchScore = 0
        resultSubmitted = false
        runComplete = false
    }
    if (phase == Phase.MATCH_OVER && opponent <= 10 && !runComplete && resultLabel.startsWith("DEFEATED")) {
        resultSubmitted = false
        matchScore = 0
    }
    leftArcher.roundsWon = 0
    rightArcher.roundsWon = 0
    roundNumber = 1
    shotCount = 0
    resultLabel = ""
    roundBanner = "OPPONENT $opponent / 10"
    startNewRound()
}

internal fun ArrowDuelView.duelcanvasview_fireArrow(view: DuelCanvasView, fromLeft: Boolean, angle: Float, power: Float) = with(view) {
    val shooter = if (fromLeft) leftArcher else rightArcher
    val speed = maxArrowSpeed * power.coerceIn(0.18f, 1f)
    arrow.x = shooter.bowX
    arrow.y = shooter.bowY
    arrow.vx = cos(angle) * speed
    arrow.vy = sin(angle) * speed
    arrow.ownerLeft = fromLeft
    arrow.active = true
    arrow.trailCount = 0
    arrow.trailNext = 0
    phase = Phase.ARROW_FLYING
    shotCount++
    playTone(ToneGenerator.TONE_PROP_BEEP, 80)
    gameCanvas.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
}

internal fun ArrowDuelView.duelcanvasview_beginAiTurn(view: DuelCanvasView) = with(view) {
    phase = Phase.AI_THINK
    phaseTimer = 0.7f
    aiStartAngle = rightArcher.aimAngle
    aiStartPower = 0.45f
}

internal fun ArrowDuelView.duelcanvasview_computeAiShot(view: DuelCanvasView) = with(view) {
    val dx = leftArcher.x - rightArcher.bowX // negative
    val dy = (leftArcher.groundY - 40f) - rightArcher.bowY
    val dist = abs(dx)
    val accuracy = (opponent - 1) / 9f
    val elev = (36f + Random.nextFloat() * (14f - accuracy * 7f)) * (PI / 180.0).toFloat()
    // Approximate ballistic speed ignoring wind slightly, then small wind nudge
    val sin2 = max(0.35f, sin(2f * elev))
    var speed = sqrt((gravity * dist) / sin2)
    // Adjust lightly for height difference and wind
    speed += dy * 0.25f
    speed += wind * 0.35f // wind pushes right when positive, so shooting left needs more speed
    // Human-like inaccuracy
    val angleErr = (Random.nextFloat() - 0.5f) * (0.12f - accuracy * 0.07f)
    val powerErr = (Random.nextFloat() - 0.5f) * (0.16f - accuracy * 0.1f)

    aiTargetAngle = (PI.toFloat() + elev) + angleErr
    aiTargetPower = (speed / maxArrowSpeed + powerErr).coerceIn(0.4f, 0.96f)
}
