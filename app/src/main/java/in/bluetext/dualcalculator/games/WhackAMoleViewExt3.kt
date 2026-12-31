package `in`.bluetext.dualcalculator.games
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.WhackAMoleView.*

internal fun WhackAMoleView.moleboardview_onDrawImpl(view: MoleBoardView, canvas: Canvas) = with(view) {
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return@with

    if (viewport.viewWidth != w || viewport.viewHeight != h) viewport.updateSize(width, height)
    val boardSize = viewport.scale
    val left = (w - boardSize) / 2f
    val top = (h - boardSize) / 2f
    val cellSize = boardSize / 3f

    fieldRect.set(left, top, left + boardSize, top + boardSize)
    canvas.drawRoundRect(fieldRect, 28f, 28f, fieldPaint)

    for (row in 0 until 3) {
        for (col in 0 until 3) {
            val idx = row * 3 + col
            val cx = left + col * cellSize + cellSize / 2f
            val cy = top + row * cellSize + cellSize * 0.62f
            val rx = cellSize * 0.34f
            val ry = cellSize * 0.16f

            holeRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
            canvas.drawOval(holeRect, holePaint)
            canvas.drawOval(holeRect, holeRimPaint)

            val slot = slots[idx]
            if (slot.kind != MoleKind.NONE && slot.progress > 0f) {
                val popHeight = cellSize * 0.42f * slot.progress
                val mw = cellSize * 0.24f
                val mTop = cy - popHeight
                moleRect.set(cx - mw, mTop, cx + mw, cy + ry * 0.25f)

                canvas.save()
                val stretch = 0.16f * kotlin.math.sin(slot.progress * 3.14159f)
                canvas.scale(1f - stretch, 1f + stretch, cx, cy)
                canvas.clipRect(cx - cellSize * 0.4f, top + row * cellSize, cx + cellSize * 0.4f, cy + ry * 0.35f)
                when (slot.kind) {
                    MoleKind.BROWN -> {
                        canvas.drawRoundRect(moleRect, mw, mw, brownMolePaint)
                        drawMoleFace(canvas, cx, mTop + mw * 0.65f, mw)
                    }
                    MoleKind.GOLDEN -> {
                        canvas.drawRoundRect(moleRect, mw, mw, goldenMolePaint)
                        drawMoleFace(canvas, cx, mTop + mw * 0.65f, mw)
                    }
                    MoleKind.BOMB -> {
                        val r = mw * 0.92f
                        val by = mTop + r
                        canvas.drawCircle(cx, by, r, bombPaint)
                        canvas.drawCircle(cx + r * 0.25f, by - r - 6f, 8f, bombSparkPaint)
                    }
                    MoleKind.NONE -> Unit
                }
                canvas.restore()
            }
        }
    }

    juice.draw(canvas, w, h)
    if (swing > 0f) {
        canvas.save()
        canvas.translate(hammerX, hammerY)
        canvas.rotate(-60f * kotlin.math.abs(swing * 2f - 1f), cellSize * 0.32f, cellSize * 0.32f)
        canvas.rotate(-40f)
        val unit = cellSize * 0.1f
        canvas.drawRect(-unit * 0.3f, 0f, unit * 0.3f, unit * 5f, brownMolePaint)
        canvas.drawRect(-unit * 1.8f, -unit, unit * 1.8f, unit, bombPaint)
        canvas.restore()
    }
    for (i in popups.indices) {
        val popup = popups[i]
        val frac = (popup.ageMs.toFloat() / popup.maxAgeMs.toFloat()).coerceIn(0f, 1f)
        popupPaint.color = popup.color
        popupPaint.alpha = ((1f - frac) * 255f).toInt()
        canvas.drawText(popup.text, popup.x, popup.y - frac * 70f, popupPaint)
    }

    if (gameOver) {
        canvas.drawRoundRect(fieldRect, 28f, 28f, overlayPaint)
        overlayTextPaint.textSize = cellSize * 0.22f
        canvas.drawText("Time's Up!", fieldRect.centerX(), fieldRect.centerY() - 24f, overlayTextPaint)
        overlayTextPaint.textSize = cellSize * 0.16f
        canvas.drawText("Score: $score", fieldRect.centerX(), fieldRect.centerY() + 36f, overlayTextPaint)
    }
}
