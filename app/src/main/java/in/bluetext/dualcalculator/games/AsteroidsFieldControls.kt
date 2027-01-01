package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import kotlin.math.max
import kotlin.math.min
import `in`.bluetext.dualcalculator.games.AsteroidsFieldView.*

internal fun AsteroidsFieldView.drawFieldControls(view: ArenaView, canvas: Canvas) = with(view) {
    layoutControls(this)
    val w = width.toFloat(); val h = height.toFloat()
    panelPaint.color = Color.rgb(8, 14, 27)
    canvas.drawRoundRect(14f, controlTop + dp(7), w - 14f, h - dp(10), dp(24).toFloat(), dp(24).toFloat(), panelPaint)
    panelPaint.color = Color.rgb(30, 51, 74)
    canvas.drawRoundRect(30f, controlTop + dp(20), w - 30f, controlTop + dp(23), 2f, 2f, panelPaint)
    drawTacticalReadout(canvas)
    drawControl(this, canvas, shieldRect, shieldLabel, Color.rgb(77, 196, 220), shieldsLeft > 0 && !gameOver)
    drawControl(this, canvas, blastRect, blastLabel, Color.rgb(243, 163, 73), blastsLeft > 0 && !gameOver)
    drawControl(this, canvas, startRect, startLabel, Color.rgb(244, 82, 95), true)
    drawControl(this, canvas, leftRect, "ROTATE", Color.rgb(46, 60, 83), true, heldControl == 1)
    drawControl(this, canvas, thrustRect, "THRUST", Color.rgb(48, 196, 124), true, heldControl == 2)
    drawControl(this, canvas, rightRect, "ROTATE", Color.rgb(46, 60, 83), true, heldControl == 3)
    drawControl(this, canvas, fireRect, "FIRE", Color.rgb(219, 87, 185), true, heldControl == 4)
}

private fun AsteroidsFieldView.layoutControls(view: ArenaView) = with(view) {
    val w = width.toFloat(); val h = height.toFloat()
    controlTop = h - min(h * 0.31f, dp(238).toFloat())
    val margin = dp(26).toFloat(); val gap = dp(12).toFloat()
    val top = controlTop + dp(38); val topH = dp(44).toFloat()
    val third = (w - margin * 2f - gap * 2f) / 3f
    shieldRect.set(margin, top, margin + third, top + topH)
    blastRect.set(margin + third + gap, top, margin + third * 2f + gap, top + topH)
    startRect.set(margin + third * 2f + gap * 2f, top, w - margin, top + topH)
    val bottom = controlTop + dp(100); val bottomH = min((h - bottom - dp(18)).coerceAtLeast(dp(44).toFloat()), dp(68).toFloat())
    val quarter = (w - margin * 2f - gap * 3f) / 4f
    leftRect.set(margin, bottom, margin + quarter, bottom + bottomH)
    thrustRect.set(margin + quarter + gap, bottom, margin + quarter * 2f + gap, bottom + bottomH)
    rightRect.set(margin + quarter * 2f + gap * 2f, bottom, margin + quarter * 3f + gap * 2f, bottom + bottomH)
    fireRect.set(margin + quarter * 3f + gap * 3f, bottom, w - margin, bottom + bottomH)
}

private fun AsteroidsFieldView.drawTacticalReadout(canvas: Canvas) {
    val v = arenaView
    val top = v.arenaBottom + dp(20).toFloat()
    val bottom = v.controlTop - dp(14).toFloat()
    if (bottom - top < dp(90)) return
    val w = v.width.toFloat(); val cx = w / 2f; val cy = (top + bottom) / 2f
    v.panelPaint.color = Color.rgb(13, 23, 39)
    canvas.drawRoundRect(24f, top, w - 24f, bottom, dp(24).toFloat(), dp(24).toFloat(), v.panelPaint)
    v.panelPaint.color = Color.rgb(34, 57, 82)
    canvas.drawRoundRect(42f, top + dp(18), w - 42f, top + dp(20), 2f, 2f, v.panelPaint)
    v.panelPaint.color = Color.argb(54, 66, 176, 226)
    canvas.drawCircle(cx, cy, min((bottom - top) * 0.28f, dp(108).toFloat()), v.panelPaint)
    v.panelPaint.color = Color.rgb(13, 23, 39)
    canvas.drawCircle(cx, cy, min((bottom - top) * 0.24f, dp(92).toFloat()), v.panelPaint)
    v.panelPaint.color = Color.rgb(93, 205, 232)
    v.panelPaint.style = Paint.Style.STROKE; v.panelPaint.strokeWidth = dp(2).toFloat()
    canvas.drawCircle(cx, cy, min((bottom - top) * 0.18f, dp(66).toFloat()), v.panelPaint)
    v.panelPaint.style = Paint.Style.FILL
    v.panelPaint.color = Color.rgb(232, 119, 249); canvas.drawCircle(cx, cy, dp(7).toFloat(), v.panelPaint)
    v.uiPaint.color = Color.rgb(212, 230, 245); v.uiPaint.textAlign = Paint.Align.CENTER; v.uiPaint.textSize = dp(14).toFloat()
    canvas.drawText("DEEP SPACE RADAR", cx, top + dp(44), v.uiPaint)
    v.uiPaint.color = Color.rgb(143, 166, 192); v.uiPaint.textSize = dp(12).toFloat()
    canvas.drawText(tacticalLabel, cx, bottom - dp(18), v.uiPaint)
}

private fun AsteroidsFieldView.drawControl(
    view: ArenaView, canvas: Canvas, rect: android.graphics.RectF, label: String, color: Int,
    enabled: Boolean, pressed: Boolean = false
) {
    view.panelPaint.color = if (!enabled) Color.rgb(30, 41, 58) else if (pressed) Color.rgb(76, 105, 133) else color
    val radius = resources.displayMetrics.density * 14f
    canvas.drawRoundRect(rect, radius, radius, view.panelPaint)
    view.uiPaint.color = if (enabled) Color.WHITE else Color.rgb(122, 139, 160)
    view.uiPaint.textAlign = Paint.Align.CENTER; view.uiPaint.textSize = resources.displayMetrics.density * 13f
    view.uiPaint.typeface = android.graphics.Typeface.DEFAULT_BOLD
    canvas.drawText(label, rect.centerX(), rect.centerY() + resources.displayMetrics.density * 4f, view.uiPaint)
}

internal fun AsteroidsFieldView.handleArenaTouch(view: ArenaView, event: MotionEvent): Boolean = with(view) {
    layoutControls(this)
    when (event.actionMasked) {
        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
            val index = event.actionIndex
            val id = event.getPointerId(index).coerceIn(0, pointerControl.lastIndex)
            val x = event.getX(index); val y = event.getY(index)
            if (y >= controlTop) {
                val control = when {
                    shieldRect.contains(x, y) -> { activateShield(); 0 }
                    blastRect.contains(x, y) -> { activateBlast(); 0 }
                    startRect.contains(x, y) -> { restartRun(); 0 }
                    leftRect.contains(x, y) -> 1
                    thrustRect.contains(x, y) -> 2
                    rightRect.contains(x, y) -> 3
                    fireRect.contains(x, y) -> 4
                    else -> 0
                }
                pointerControl[id] = control
                refreshHeldControls(view)
                if (control > 0) startRun()
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                invalidate()
            } else if (!started) startRun()
            true
        }
        MotionEvent.ACTION_POINTER_UP -> {
            val id = event.getPointerId(event.actionIndex).coerceIn(0, pointerControl.lastIndex)
            pointerControl[id] = 0; refreshHeldControls(view); invalidate(); true
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            pointerControl.fill(0); refreshHeldControls(view); invalidate(); true
        }
        else -> true
    }
}

private fun AsteroidsFieldView.refreshHeldControls(view: ArenaView) {
    rotLeftHeld = false; thrustHeld = false; rotRightHeld = false; fireHeld = false; view.heldControl = 0
    for (control in view.pointerControl) when (control) {
        1 -> { rotLeftHeld = true; view.heldControl = 1 }
        2 -> { thrustHeld = true; view.heldControl = 2 }
        3 -> { rotRightHeld = true; view.heldControl = 3 }
        4 -> { fireHeld = true; view.heldControl = 4 }
    }
}

internal fun AsteroidsFieldView.restartRun() {
    if (session != null) session?.restart() else resetGame()
    started = true
    updateHud()
}
