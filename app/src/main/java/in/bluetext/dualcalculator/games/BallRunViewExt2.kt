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

internal fun BallRunView.generateRow(index: Int, row: TrackRow) {
    row.reset(index)
    if (index < 6) return
    val difficulty = min(1f, index / 140f)
    if (rng.nextFloat() < 0.16f + difficulty * 0.24f) {
        val target = 1 + rng.nextInt(if (index < 25) 1 else 2)
        var count = 0
        while (count < target) {
            val lane = rng.nextInt(BallRunViewConsts.LANES)
            if (!row.gaps[lane]) { row.gaps[lane] = true; count++ }
        }
    }
    var candidates = 0
    for (lane in 0 until BallRunViewConsts.LANES) if (!row.gaps[lane]) candidates++
    if (candidates > 1 && rng.nextFloat() < 0.22f + difficulty * 0.26f) {
        var pick = rng.nextInt(candidates)
        for (lane in 0 until BallRunViewConsts.LANES) {
            if (row.gaps[lane]) continue
            if (pick-- == 0) { row.blockLane = lane; break }
        }
    }
    row.hasSweeper = index >= 61 && row.blockLane == -1 && rng.nextFloat() < 0.14f + difficulty * 0.16f
    row.sweeperPhase = rng.nextFloat() * (2f * PI.toFloat())
    row.sweeperSpeed = 1.4f + rng.nextFloat() * 1.4f
    candidates = 0
    for (lane in 0 until BallRunViewConsts.LANES) {
        if (!row.gaps[lane] && lane != row.blockLane) candidates++
    }
    if (candidates > 0) {
        val roll = rng.nextFloat()
        if (roll < 0.455f) {
            var pick = rng.nextInt(candidates)
            for (lane in 0 until BallRunViewConsts.LANES) {
                if (row.gaps[lane] || lane == row.blockLane) continue
                if (pick-- == 0) {
                    if (roll < 0.34f) row.gemLane = lane
                    else if (roll < 0.41f) row.boostLane = lane
                    else row.shieldLane = lane
                    break
                }
            }
        }
    }
}

internal fun BallRunView.update(dtRaw: Float) {
    val dt = dtRaw.coerceIn(0f, 0.05f)
    val simDt = juice.update(dt)

    if (shakeTimer > 0f) {
        shakeTimer = max(0f, shakeTimer - dt)
    }

    updateParticles(simDt)

    if (hitstopTimer > 0f) {
        hitstopTimer = max(0f, hitstopTimer - dt)
        return
    }

    if (state != GameState.PLAYING) {
        ballRoll += simDt * 4f
        return
    }
    ballSquash = max(0f, ballSquash - simDt * 3f)

    elapsed += simDt
    if (boostTimer > 0f) boostTimer = max(0f, boostTimer - simDt)
    if (zoneBannerTimer > 0f) zoneBannerTimer = max(0f, zoneBannerTimer - simDt)

    val speed = currentSpeed()
    gameContext?.audio?.rollingRate(0.55f + speed / BallRunViewConsts.MAX_SPEED)
    val newLevel = 1 + ((min(BallRunViewConsts.MAX_SPEED, BallRunViewConsts.BASE_SPEED + BallRunViewConsts.SPEED_ACCEL * elapsed) - BallRunViewConsts.BASE_SPEED) / 2.2f).toInt()
    if (newLevel != speedLevel) {
        speedLevel = newLevel
        zoneIndex = (speedLevel - 1) % zones.size
        zoneBannerTimer = 2.0f
        gameContext?.audio?.playSfx("level", speedLevel) ?: playSfx(ToneGenerator.TONE_PROP_BEEP2, 120)
    }

    val previousLane = lanePos
    val moveSpeed = 5.4f
    if (holdLeft) { swipeTargetLane = -1f; bufferedSwipeDir = 0; lanePos -= moveSpeed * simDt }
    if (holdRight) { swipeTargetLane = -1f; bufferedSwipeDir = 0; lanePos += moveSpeed * simDt }
    if (swipeTargetLane >= 0f) {
        val diff = swipeTargetLane - lanePos
        val step = 11f * simDt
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
    ballSquash = max(ballSquash, min(0.45f, abs(lanePos - previousLane) * 0.35f))

    pos += speed * simDt
    ballRoll += speed * simDt * 1.45f

    val minRowKeep = floor(pos).toInt() - 2
    val neededRow = floor(pos).toInt() + BallRunViewConsts.VISIBLE_ROWS + 6
    while (rows.isNotEmpty() && rows[0].index < minRowKeep && lastGeneratedRow < neededRow) {
        val recycled = rows.removeAt(0)
        lastGeneratedRow++
        generateRow(lastGeneratedRow, recycled)
        rows.add(recycled)
    }
    while (lastGeneratedRow < neededRow) {
        val recycled = if (rowPoolUsed < rowPool.size) rowPool[rowPoolUsed++] else rows.removeAt(0)
        lastGeneratedRow++
        generateRow(lastGeneratedRow, recycled)
        rows.add(recycled)
    }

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
    gameContext?.audio?.playSfx("move")
    gameContext?.haptics?.light()
}
