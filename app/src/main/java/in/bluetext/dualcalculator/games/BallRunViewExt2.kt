package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.BallRunView.*

internal fun BallRunView.generateRow(index: Int): TrackRow {
    val gaps = BooleanArray(BallRunViewConsts.LANES)
    if (index < 6) {
        return TrackRow(index = index, gaps = gaps)
    }

    val difficulty = min(1f, index / 140f)
    val gapChance = 0.16f + difficulty * 0.24f
    var gapCount = 0
    if (rng.nextFloat() < gapChance) {
        val maxGaps = if (index < 25) 1 else 2
        val target = 1 + rng.nextInt(maxGaps)
        while (gapCount < target) {
            val lane = rng.nextInt(BallRunViewConsts.LANES)
            if (!gaps[lane]) {
                gaps[lane] = true
                gapCount++
            }
        }
    }

    var blockLane = -1
    val blockChance = 0.22f + difficulty * 0.26f
    if (rng.nextFloat() < blockChance) {
        val candidates = (0 until BallRunViewConsts.LANES).filter { !gaps[it] }
        if (candidates.isNotEmpty() && candidates.size > 1) {
            blockLane = candidates[rng.nextInt(candidates.size)]
        }
    }

    val hasSweeper = index >= 61 && blockLane == -1 && rng.nextFloat() < (0.14f + difficulty * 0.16f)
    val sweeperPhase = rng.nextFloat() * (2f * PI.toFloat())
    val sweeperSpeed = 1.4f + rng.nextFloat() * 1.4f

    val freeLanes = (0 until BallRunViewConsts.LANES).filter { !gaps[it] && it != blockLane }
    var gemLane = -1
    var boostLane = -1
    var shieldLane = -1

    if (freeLanes.isNotEmpty()) {
        val roll = rng.nextFloat()
        when {
            roll < 0.34f -> gemLane = freeLanes[rng.nextInt(freeLanes.size)]
            roll < 0.41f -> boostLane = freeLanes[rng.nextInt(freeLanes.size)]
            roll < 0.455f -> shieldLane = freeLanes[rng.nextInt(freeLanes.size)]
        }
    }

    return TrackRow(
        index = index,
        gaps = gaps,
        blockLane = blockLane,
        hasSweeper = hasSweeper,
        sweeperPhase = sweeperPhase,
        sweeperSpeed = sweeperSpeed,
        gemLane = gemLane,
        boostLane = boostLane,
        shieldLane = shieldLane
    )
}

internal fun BallRunView.update(dtRaw: Float) {
    val dt = dtRaw.coerceIn(0f, 0.05f)

    if (shakeTimer > 0f) {
        shakeTimer = max(0f, shakeTimer - dt)
    }

    updateParticles(dt)

    if (hitstopTimer > 0f) {
        hitstopTimer = max(0f, hitstopTimer - dt)
        return
    }

    if (state != GameState.PLAYING) {
        ballRoll += dt * 4f
        return
    }

    elapsed += dt
    if (boostTimer > 0f) boostTimer = max(0f, boostTimer - dt)
    if (zoneBannerTimer > 0f) zoneBannerTimer = max(0f, zoneBannerTimer - dt)

    val speed = currentSpeed()
    gameContext?.audio?.rollingRate(0.55f + speed / BallRunViewConsts.MAX_SPEED)
    val newLevel = 1 + ((min(BallRunViewConsts.MAX_SPEED, BallRunViewConsts.BASE_SPEED + BallRunViewConsts.SPEED_ACCEL * elapsed) - BallRunViewConsts.BASE_SPEED) / 2.2f).toInt()
    if (newLevel != speedLevel) {
        speedLevel = newLevel
        zoneIndex = (speedLevel - 1) % zones.size
        zoneBannerTimer = 2.0f
        playSfx(ToneGenerator.TONE_PROP_BEEP2, 120)
    }

    val moveSpeed = 5.4f
    if (holdLeft) { swipeTargetLane = -1f; bufferedSwipeDir = 0; lanePos -= moveSpeed * dt }
    if (holdRight) { swipeTargetLane = -1f; bufferedSwipeDir = 0; lanePos += moveSpeed * dt }
    if (swipeTargetLane >= 0f) {
        val diff = swipeTargetLane - lanePos
        val step = 11f * dt
        if (abs(diff) <= step) {
            lanePos = swipeTargetLane
            if (bufferedSwipeDir != 0) {
                swipeTargetLane = (lanePos + bufferedSwipeDir).coerceIn(0f, (BallRunViewConsts.LANES - 1).toFloat())
                bufferedSwipeDir = 0
            } else {
                swipeTargetLane = -1f
            }
        } else {
            lanePos += if (diff > 0f) step else -step
        }
    }
    lanePos = lanePos.coerceIn(0f, (BallRunViewConsts.LANES - 1).toFloat())

    pos += speed * dt
    ballRoll += speed * dt * 1.45f

    val minRowKeep = floor(pos).toInt() - 2
    while (rows.isNotEmpty() && rows[0].index < minRowKeep) {
        rows.removeAt(0)
    }
    val neededRow = floor(pos).toInt() + BallRunViewConsts.VISIBLE_ROWS + 6
    while (lastGeneratedRow < neededRow) {
        lastGeneratedRow++
        rows.add(generateRow(lastGeneratedRow))
    }

    juice.update(dt)
    checkCollisions()
    val lvl = `in`.bluetext.dualcalculator.games.core.LevelRegistry.getLevel(gameKey, currentLevelId)
    if (lvl != null && currentScore() >= lvl.target && lvl.target > 0) {
        endGame("STAGE CLEAR!", levelWon = true)
    }
}

internal fun BallRunView.sweeperLaneAt(row: TrackRow): Float {
    val wave = sin(elapsed * row.sweeperSpeed + row.sweeperPhase)
    return ((wave + 1f) * 0.5f) * (BallRunViewConsts.LANES - 1)
}

internal fun BallRunView.finishSwipe(dx: Float, width: Int) {
    if (state != GameState.PLAYING || kotlin.math.abs(dx) <= 36f || kotlin.math.abs(dx) >= width * 0.22f) return
    val dir = if (dx > 0f) 1 else -1
    if (swipeTargetLane >= 0f) bufferedSwipeDir = dir
    else swipeTargetLane = (kotlin.math.floor(lanePos + 0.5f) + dir).coerceIn(0f, (BallRunViewConsts.LANES - 1).toFloat())
}
