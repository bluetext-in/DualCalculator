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

internal fun BallRunView.gamecanvasview_ensureShaders(view: GameCanvasView, palette: ZonePalette) = with(view) {
    if (lastZoneShaderIndex == zoneIndex && skyShader != null && sunShader != null) return@with
    lastZoneShaderIndex = zoneIndex
    skyShader = skyShaders[zoneIndex]
    sunShader = sunShaders[zoneIndex]
}

internal fun BallRunView.gamecanvasview_drawSky(view: GameCanvasView, canvas: Canvas, palette: ZonePalette) = with(view) {
    paint.shader = skyShader
    canvas.drawRect(0f, 0f, BallRunViewConsts.LOGICAL_W, BallRunViewConsts.LOGICAL_H, paint)
    paint.shader = null

    // Retro sunset sun
    paint.shader = sunShader
    canvas.drawCircle(BallRunViewConsts.LOGICAL_W * 0.5f, BallRunViewConsts.HORIZON_Y - 26f, 52f, paint)
    paint.shader = null

    // Sun stripe cutouts
    paint.color = palette.skyMid
    for (i in 0..4) {
        val y = BallRunViewConsts.HORIZON_Y - 12f + i * 7.5f
        canvas.drawRect(BallRunViewConsts.LOGICAL_W * 0.5f - 56f, y, BallRunViewConsts.LOGICAL_W * 0.5f + 56f, y + 2.5f, paint)
    }

    // Ground plane below horizon
    paint.color = 0xFF0C0716.toInt()
    canvas.drawRect(0f, BallRunViewConsts.HORIZON_Y, BallRunViewConsts.LOGICAL_W, BallRunViewConsts.LOGICAL_H, paint)
    visuals.drawHorizon(canvas, elapsed)

    // Horizon glow line
    strokePaint.color = palette.horizonGlow
    strokePaint.strokeWidth = 3f
    canvas.drawLine(0f, BallRunViewConsts.HORIZON_Y, BallRunViewConsts.LOGICAL_W, BallRunViewConsts.HORIZON_Y, strokePaint)
}

internal fun BallRunView.gamecanvasview_drawTrack(view: GameCanvasView, canvas: Canvas, palette: ZonePalette) = with(view) {
    // Draw back to front
    for (i in rows.size - 1 downTo 0) {
        val row = rows[i]
        val zFar = row.index + 1f - pos
        val zNear = row.index - pos
        if (zFar < 0f || zNear > BallRunViewConsts.VISIBLE_ROWS) continue
        val z0 = max(0f, zNear)
        val z1 = min(BallRunViewConsts.VISIBLE_ROWS.toFloat(), zFar)

        val yNear = depthToY(z0)
        val yFar = depthToY(z1)
        val hwNear = halfWidthAt(z0)
        val hwFar = halfWidthAt(z1)
        val cx = BallRunViewConsts.LOGICAL_W * 0.5f

        for (lane in 0 until BallRunViewConsts.LANES) {
            if (row.gaps[lane]) continue
            val t0 = lane / BallRunViewConsts.LANES.toFloat() * 2f - 1f
            val t1 = (lane + 1) / BallRunViewConsts.LANES.toFloat() * 2f - 1f
            val xNL = cx + t0 * hwNear
            val xNR = cx + t1 * hwNear
            val xFL = cx + t0 * hwFar
            val xFR = cx + t1 * hwFar

            paint.color = if ((row.index + lane) % 2 == 0) palette.tileA else palette.tileB
            path.reset()
            path.moveTo(xNL, yNear)
            path.lineTo(xNR, yNear)
            path.lineTo(xFR, yFar)
            path.lineTo(xFL, yFar)
            path.close()
            canvas.drawPath(path, paint)
            strokePaint.color = 0x25FFFFFF
            strokePaint.strokeWidth = max(0.8f, 1.2f * depthRatio(z0))
            canvas.drawLine((xNL + xNR) * 0.5f, yNear, (xFL + xFR) * 0.5f, yFar, strokePaint)

            if (!row.boostUsed && row.boostLane == lane) {
                paint.color = 0xFF22C55E.toInt()
                canvas.drawPath(path, paint)
                strokePaint.color = 0xFFBBF7D0.toInt()
                strokePaint.strokeWidth = max(1f, 2f * depthRatio(z0))
                canvas.drawPath(path, strokePaint)
            }
        }

        // Side neon rails
        strokePaint.color = palette.rail
        strokePaint.alpha = 65
        strokePaint.strokeWidth = max(3f, 7f * depthRatio(z0))
        canvas.drawLine(cx - hwNear, yNear, cx - hwFar, yFar, strokePaint)
        canvas.drawLine(cx + hwNear, yNear, cx + hwFar, yFar, strokePaint)
        strokePaint.alpha = 255
        strokePaint.strokeWidth = max(1.2f, 3.2f * depthRatio(z0))
        canvas.drawLine(cx - hwNear, yNear, cx - hwFar, yFar, strokePaint)
        canvas.drawLine(cx + hwNear, yNear, cx + hwFar, yFar, strokePaint)

        val zMid = (z0 + z1) * 0.5f
        val pMid = depthRatio(zMid)
        val yMid = depthToY(zMid)

        if (row.blockLane >= 0) {
            drawBlock3D(
                canvas,
                row.blockLane.toFloat(),
                zMid,
                0xFFFF4D9D.toInt(),
                0xFFBE185D.toInt()
            )
        }

        if (row.hasSweeper) {
            drawBlock3D(
                canvas,
                sweeperLaneAt(row),
                zMid,
                0xFFFB923C.toInt(),
                0xFFC2410C.toInt()
            )
        }

        if (!row.gemCollected && row.gemLane >= 0) {
            val gx = laneToX(row.gemLane.toFloat(), zMid)
            val r = max(2.5f, 10f * pMid)
            val bob = sin(elapsed * 5f + row.index) * 3f * pMid
            paint.color = 0xFFFFD700.toInt()
            path.reset()
            path.moveTo(gx, yMid - r * 1.4f + bob)
            path.lineTo(gx + r * 0.9f, yMid - r * 0.3f + bob)
            path.lineTo(gx, yMid + r * 0.8f + bob)
            path.lineTo(gx - r * 0.9f, yMid - r * 0.3f + bob)
            path.close()
            canvas.drawPath(path, paint)
            strokePaint.color = 0xFFFFFBEB.toInt()
            strokePaint.strokeWidth = max(0.8f, 1.5f * pMid)
            canvas.drawPath(path, strokePaint)
        }

        if (!row.shieldCollected && row.shieldLane >= 0) {
            val sx = laneToX(row.shieldLane.toFloat(), zMid)
            val r = max(3f, 11f * pMid)
            val bob = sin(elapsed * 4.5f + row.index) * 3f * pMid
            paint.color = 0xFF38BDF8.toInt()
            canvas.drawCircle(sx, yMid - r * 0.4f + bob, r, paint)
            strokePaint.color = 0xFFE0F2FE.toInt()
            strokePaint.strokeWidth = max(1f, 2f * pMid)
            canvas.drawCircle(sx, yMid - r * 0.4f + bob, r * 1.15f, strokePaint)
        }
    }
}
