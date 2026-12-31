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
import `in`.bluetext.dualcalculator.games.BallRunView.*

internal fun BallRunView.gamecanvasview_onDrawImpl(view: GameCanvasView, canvas: Canvas) = with(view) {
    val now = SystemClock.uptimeMillis()
    val dt = if (lastFrameMs == 0L) 0.016f else (now - lastFrameMs) / 1000f
    lastFrameMs = now
    update(dt)

    val scaleX = width / BallRunViewConsts.LOGICAL_W
    val scaleY = height / BallRunViewConsts.LOGICAL_H
    val scale = min(scaleX, scaleY)
    val offsetX = (width - BallRunViewConsts.LOGICAL_W * scale) * 0.5f
    val offsetY = (height - BallRunViewConsts.LOGICAL_H * scale) * 0.5f

    val palette = zones[zoneIndex]
    ensureShaders(palette)

    canvas.save()
    canvas.translate(offsetX, offsetY)
    canvas.scale(scale, scale)

    if (shakeTimer > 0f) {
        val mag = shakeIntensity * (shakeTimer / 0.35f).coerceIn(0f, 1f)
        val sx = (rng.nextFloat() * 2f - 1f) * mag
        val sy = (rng.nextFloat() * 2f - 1f) * mag
        canvas.translate(sx, sy)
    }

    canvas.clipRect(0f, 0f, BallRunViewConsts.LOGICAL_W, BallRunViewConsts.LOGICAL_H)
    drawSky(canvas, palette)
    drawTrack(canvas, palette)
    drawBall(canvas)
    drawParticles(canvas)
    drawHud(canvas, palette)

    if (state == GameState.READY) {
        drawOverlay(canvas, "BALL RUN", "DRAG OR HOLD ◀ ▶ TO DODGE", "TAP TO START")
    } else if (state == GameState.GAME_OVER) {
        drawOverlay(
            canvas,
            gameOverReason.ifEmpty { "GAME OVER" },
            "SCORE ${currentScore()}   BEST $bestScore",
            "TAP TO RESTART"
        )
    }

    canvas.restore()
    if (!pausedByHost) postInvalidateOnAnimation()
}
