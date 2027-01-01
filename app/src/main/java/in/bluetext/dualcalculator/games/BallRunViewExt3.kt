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

internal fun BallRunView.checkCollisions() {
    val ballRow = pos + BallRunViewConsts.BALL_Z
    val rowIdx = floor(ballRow).toInt()
    if (rows.isEmpty()) return
    val rowOffset = rowIdx - rows[0].index
    if (rowOffset !in rows.indices) return
    val row = rows[rowOffset]
    val nearestLane = floor(lanePos + 0.5f).toInt().coerceIn(0, BallRunViewConsts.LANES - 1)
    val ballX = laneToX(lanePos, BallRunViewConsts.BALL_Z)
    val ballY = depthToY(BallRunViewConsts.BALL_Z)

    if (row.gaps[nearestLane] && abs(lanePos - nearestLane) < 0.34f) {
        val zFrac = ballRow - rowIdx
        if (zFrac in 0.25f..0.75f) {
            coyoteTimer += 0.016f
            if (coyoteTimer >= 0.14f) { endGame("FELL IN GAP"); return }
        }
    } else {
        coyoteTimer = 0f
    }

    if (row.blockLane >= 0) {
        val dxBlock = abs(lanePos - row.blockLane)
        val zFrac = ballRow - rowIdx
        if (zFrac in 0.22f..0.72f && dxBlock < 0.44f) {
            if (hasShield) {
                hasShield = false
                hitstopTimer = 0.05f
                juice.hitStop(48L)
                shakeTimer = 0.2f
                shakeIntensity = 6f
                spawnBurst(ballX, ballY, Color.parseColor("#38BDF8"), 16)
                gameContext?.audio?.playMaterial("metal")
                gameContext?.audio?.playSfx("hit") ?: playSfx(ToneGenerator.TONE_PROP_NACK, 120)
                gameContext?.haptics?.medium()
                consumeBlock(rowIdx)
            } else {
                endGame("HIT BLOCK")
                return
            }
        } else if (zFrac in 0.55f..0.85f && dxBlock in 0.44f..0.95f && nearMissRow != rowIdx) {
            nearMissRow = rowIdx
            bonus += 5
            juice.slowMotion(0.72f, 0.28f)
            juice.popup("CLOSE +5", ballX, ballY - 24f, 0xFFFDE047.toInt())
            gameContext?.audio?.playSfx("combo", 1)
            gameContext?.haptics?.light()
            `in`.bluetext.dualcalculator.games.core.AchievementRegistry.recordEvent(
                context.getSharedPreferences(`in`.bluetext.dualcalculator.games.core.ProgressionService.PREFS_NAME, Context.MODE_PRIVATE),
                "ballrun_nearmiss"
            )
        }
    }

    if (row.hasSweeper) {
        val sLane = sweeperLaneAt(row)
        val zFrac = ballRow - rowIdx
        if (zFrac in 0.22f..0.72f && abs(lanePos - sLane) < 0.48f) {
            if (hasShield) {
                hasShield = false
                hitstopTimer = 0.05f
                juice.hitStop(48L)
                shakeTimer = 0.2f
                shakeIntensity = 6f
                spawnBurst(ballX, ballY, Color.parseColor("#38BDF8"), 16)
                gameContext?.audio?.playSfx("hit") ?: playSfx(ToneGenerator.TONE_PROP_NACK, 120)
                consumeSweeper(rowIdx)
            } else {
                endGame("HIT SWEEPER")
                return
            }
        }
    }

    if (!row.gemCollected && row.gemLane >= 0 && abs(lanePos - row.gemLane) < 0.5f) {
        row.gemCollected = true
        gems++
        spawnBurst(ballX, ballY, Color.parseColor("#FFD700"), 10)
        juice.popup("+10", ballX, ballY - 20f, 0xFFFDE047.toInt())
        gameContext?.audio?.playMaterial("glass")
        gameContext?.audio?.playSfx("coin") ?: playSfx(ToneGenerator.TONE_PROP_BEEP, 55)
        gameContext?.haptics?.light()
    }

    if (!row.boostUsed && row.boostLane >= 0 && abs(lanePos - row.boostLane) < 0.5f) {
        row.boostUsed = true
        bonus += 25
        boostTimer = 2.4f
        ballSquash = 0.8f
        shakeTimer = 0.14f
        shakeIntensity = 3.5f
        spawnBurst(ballX, ballY, Color.parseColor("#22C55E"), 14)
        juice.popup("BOOST!", ballX, ballY - 28f, 0xFF4ADE80.toInt())
        gameContext?.audio?.playMaterial("laser")
        gameContext?.audio?.playSfx("level") ?: playSfx(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 110)
        gameContext?.haptics?.medium()
    }

    if (!row.shieldCollected && row.shieldLane >= 0 && abs(lanePos - row.shieldLane) < 0.5f) {
        row.shieldCollected = true
        hasShield = true
        spawnBurst(ballX, ballY, Color.parseColor("#38BDF8"), 14)
        juice.popup("SHIELD", ballX, ballY - 28f, 0xFF38BDF8.toInt())
        gameContext?.audio?.playMaterial("metal")
        gameContext?.audio?.playSfx("coin") ?: playSfx(ToneGenerator.TONE_PROP_ACK, 95)
        gameContext?.haptics?.light()
    }
}

internal fun BallRunView.consumeBlock(rowIdx: Int) {
    if (rows.isEmpty()) return
    val i = rowIdx - rows[0].index
    if (i in rows.indices) rows[i].blockLane = -1
}

internal fun BallRunView.consumeSweeper(rowIdx: Int) {
    if (rows.isEmpty()) return
    val i = rowIdx - rows[0].index
    if (i in rows.indices) rows[i].hasSweeper = false
}
