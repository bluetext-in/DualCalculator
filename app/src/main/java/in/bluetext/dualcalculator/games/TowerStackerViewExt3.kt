package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import `in`.bluetext.dualcalculator.games.TowerStackerView.*

internal fun TowerStackerView.stackercanvas_onSizeChangedImpl(view: StackerCanvas, w: Int, h: Int, oldw: Int, oldh: Int) = with(view) {
    if (w > 0 && h > 0) {
        viewport.updateSize(w, h)
        val lw = 1080f; val lh = 1920f
        blockHeight = 76f
        baseY = lh * 0.78f
        perfectTolerance = 24f
        bgPaint.shader = LinearGradient(0f, 0f, 0f, lh, Color.parseColor("#0F172A"), Color.parseColor("#1E293B"), Shader.TileMode.CLAMP)
        if (visuals == null) visuals = TowerStackerVisuals(palette)
        if (!initialized) {
            resetGame()
            initialized = true
        }
        if (onEndCallback == null) startLoop()
    }
}

internal fun TowerStackerView.stackercanvas_onDrawImpl(view: StackerCanvas, canvas: Canvas) = with(view) {
    val lw = 1080f; val lh = 1920f
    viewport.beginFrame(canvas, 0xFF0F172A.toInt(), 0xFF1E293B.toInt())
    canvas.save()
    canvas.translate(juice.shakeX, juice.shakeY)
    canvas.drawRect(0f, 0f, lw, lh, bgPaint)
    visuals?.drawSkyline(canvas, skylineX, skylineW, skylineH, cameraY, elapsedTime, lh)

    for (i in blocks.indices) {
        val b = blocks[i]
        val y = blockScreenY(b.level)
        if (y > lh + blockHeight || y + blockHeight < -blockHeight) continue
        val expand = b.popScale * 10f
        val bounceHeight = blockHeight * (1f + b.popScale * 0.08f)
        drawBlock(canvas, b.left - expand, y - (bounceHeight - blockHeight) * 0.5f, b.right + expand, bounceHeight, b.colorTop, b.colorBottom)
    }

    activeBlock?.let { a -> drawBlock(canvas, a.left, blockScreenY(a.level), a.right, blockHeight, a.colorTop, a.colorBottom) }

    for (i in slices.indices) {
        val s = slices[i]
        val sy = s.y + cameraY
        val scx = (s.left + s.right) * 0.5f
        val scy = sy + blockHeight * 0.5f
        canvas.save()
        canvas.rotate(s.angle, scx, scy)
        drawBlock(canvas, s.left, sy, s.right, blockHeight, s.colorTop, s.colorBottom, (s.alpha * 255).toInt())
        canvas.restore()
    }

    for (r in popRings) {
        ringPaint.alpha = (r.alpha * 220).toInt()
        rect.set(r.cx - r.halfWidth - r.expand, r.cy - blockHeight / 2f - r.expand * 0.4f, r.cx + r.halfWidth + r.expand, r.cy + blockHeight / 2f + r.expand * 0.4f)
        canvas.drawRoundRect(rect, 14f, 14f, ringPaint)
    }

    if (feedbackAlpha > 0f && feedbackText.isNotEmpty()) {
        textPaint.textSize = 62f; textPaint.alpha = (feedbackAlpha * 255).toInt()
        canvas.drawText(feedbackText, lw / 2f, lh * 0.22f, textPaint)
        textPaint.alpha = 255
    }

    if (currentLevelId >= 3) {
        subTextPaint.textSize = 30f
        val label = if (materialName() == "glass") "GLASS · WIND" else "STEEL · WIND"
        canvas.drawText(label, lw / 2f, lh * 0.11f, subTextPaint)
    }
    if (blocks.size == 1 && !isGameOver) {
        subTextPaint.textSize = 40f
        canvas.drawText("Tap anywhere to drop", lw / 2f, lh * 0.16f, subTextPaint)
    }

    juice.draw(canvas, lw, lh)
    canvas.restore()
    viewport.endFrame(canvas)

    if (onEndCallback == null && isGameOver) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
        textPaint.textSize = max(30f, width * 0.08f)
        canvas.drawText("GAME OVER", width / 2f, height * 0.42f, textPaint)
        subTextPaint.textSize = max(18f, width * 0.048f)
        canvas.drawText(endScoreText, width / 2f, height * 0.49f, subTextPaint)
        canvas.drawText(endBestText, width / 2f, height * 0.54f, subTextPaint)
        subTextPaint.textSize = max(14f, width * 0.038f)
        canvas.drawText("Tap to stack again", width / 2f, height * 0.60f, subTextPaint)
    }
}
