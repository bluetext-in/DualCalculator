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
    if (!pausedByHost) update(dt)

    val palette = zones[zoneIndex]
    ensureShaders(palette)
    viewport.beginFrame(canvas, palette.skyTop, 0xFF0C0716.toInt())
    canvas.save()
    val sx = if (shakeTimer > 0f) (rng.nextFloat() * 2f - 1f) * shakeIntensity * (shakeTimer / 0.35f).coerceIn(0f, 1f) else 0f
    val sy = if (shakeTimer > 0f) (rng.nextFloat() * 2f - 1f) * shakeIntensity * (shakeTimer / 0.35f).coerceIn(0f, 1f) else 0f
    canvas.translate(sx + juice.shakeX, sy + juice.shakeY)
    drawSky(canvas, palette)
    drawTrack(canvas, palette)
    if (boostTimer > 0f) {
        strokePaint.color = Color.argb(90, 134, 239, 172)
        strokePaint.strokeWidth = 2f
        for (i in 0 until 8) {
            val lx = 24f + i * 44f
            val ly = ((elapsed * 600f + i * 73f) % BallRunViewConsts.LOGICAL_H)
            canvas.drawLine(lx, ly, lx, ly + 42f, strokePaint)
        }
    }
    drawBall(canvas)
    drawParticles(canvas)
    if (state == GameState.PLAYING && zoneBannerTimer > 1.2f) {
        val sweepFrac = (2.0f - zoneBannerTimer) / 0.8f
        val sweepX = -120f + sweepFrac * (BallRunViewConsts.LOGICAL_W + 240f)
        paint.color = Color.argb(((1f - sweepFrac) * 95f).toInt(), 255, 255, 255)
        canvas.save()
        canvas.skew(-0.35f, 0f)
        canvas.drawRect(sweepX, 0f, sweepX + 90f, BallRunViewConsts.LOGICAL_H, paint)
        canvas.restore()
    }
    drawHud(canvas, palette)
    juice.draw(canvas, BallRunViewConsts.LOGICAL_W, BallRunViewConsts.LOGICAL_H)

    if (onEndCallback == null && state == GameState.READY) {
        drawOverlay(canvas, "BALL RUN", "DRAG OR HOLD ◀ ▶ TO DODGE", "TAP TO START")
    } else if (onEndCallback == null && state == GameState.GAME_OVER) {
        drawOverlay(canvas, gameOverReason.ifEmpty { "GAME OVER" }, "SCORE ${currentScore()}   BEST $bestScore", "TAP TO RESTART")
    }

    canvas.restore()
    viewport.endFrame(canvas)
    if (!pausedByHost) postInvalidateOnAnimation()
}
