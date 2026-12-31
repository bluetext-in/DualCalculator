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
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.TowerStackerView.*

internal fun TowerStackerView.stackercanvas_dropActiveBlock(view: StackerCanvas) = with(view) {
    val active = activeBlock ?: return@with
    val prev = blocks.last()
    val diff = active.left - prev.left

    if (abs(diff) <= perfectTolerance) {
        combo++
        val bonus = 10 + combo * 5
        score += bonus
        active.left = prev.left
        active.right = prev.right
        active.popScale = 1f
        blocks.add(active)
        val y = blockScreenY(active.level)
        popRings.add(
            PopRing(
                cx = (active.left + active.right) / 2f,
                cy = y + blockHeight / 2f,
                halfWidth = active.width / 2f
            )
        )
        feedbackText = if (combo > 1) "PERFECT x$combo!" else "PERFECT!"
        feedbackAlpha = 1f
        updateScoreText("+$bonus")
        playTone(ToneGenerator.TONE_PROP_ACK, 90)
        spawnNextBlock()
        return@with
    }

    val overlapLeft = max(active.left, prev.left)
    val overlapRight = min(active.right, prev.right)
    val overlapWidth = overlapRight - overlapLeft

    if (overlapWidth <= 0f) {
        // Complete miss
        val y = blockWorldY(active.level)
        slices.add(
            FallingSlice(
                left = active.left,
                right = active.right,
                y = y,
                vy = 0f,
                vx = direction * width * 0.08f,
                colorTop = active.colorTop,
                colorBottom = active.colorBottom
            )
        )
        activeBlock = null
        isGameOver = true
        playTone(ToneGenerator.TONE_SUP_ERROR, 260)
        onScore(gameKey, score)
        return@with
    }

    // Trim overhang into falling slice
    val y = blockWorldY(active.level)
    if (active.left < prev.left) {
        slices.add(
            FallingSlice(
                left = active.left,
                right = prev.left,
                y = y,
                vy = 0f,
                vx = -width * 0.12f,
                colorTop = active.colorTop,
                colorBottom = active.colorBottom
            )
        )
    } else if (active.right > prev.right) {
        slices.add(
            FallingSlice(
                left = prev.right,
                right = active.right,
                y = y,
                vy = 0f,
                vx = width * 0.12f,
                colorTop = active.colorTop,
                colorBottom = active.colorBottom
            )
        )
    }

    combo = 0
    score += 10
    active.left = overlapLeft
    active.right = overlapRight
    blocks.add(active)
    updateScoreText()
    playTone(ToneGenerator.TONE_PROP_BEEP, 55)
    spawnNextBlock()
}

internal fun TowerStackerView.stackercanvas_update(view: StackerCanvas, dt: Float) = with(view) {
    cameraY += (targetCameraY - cameraY) * min(1f, dt * 6f)

    val active = activeBlock
    if (!isGameOver && active != null) {
        val dx = direction * speed * dt
        active.left += dx
        active.right += dx
        if (active.right >= width + active.width * 0.15f) {
            direction = -1f
        } else if (active.left <= -active.width * 0.15f) {
            direction = 1f
        }
    }

    for (block in blocks) {
        if (block.popScale > 0f) {
            block.popScale = max(0f, block.popScale - dt * 3.5f)
        }
    }

    val gravity = height * 1.9f
    val sliceIt = slices.iterator()
    while (sliceIt.hasNext()) {
        val s = sliceIt.next()
        s.vy += gravity * dt
        s.y += s.vy * dt
        s.left += s.vx * dt
        s.right += s.vx * dt
        s.alpha = max(0f, s.alpha - dt * 0.9f)
        if (s.alpha <= 0f || s.y + cameraY > height + 100f) {
            sliceIt.remove()
        }
    }

    val ringIt = popRings.iterator()
    while (ringIt.hasNext()) {
        val r = ringIt.next()
        r.expand += dt * 42f
        r.alpha = max(0f, r.alpha - dt * 2.2f)
        if (r.alpha <= 0f) ringIt.remove()
    }

    if (feedbackAlpha > 0f) {
        feedbackAlpha = max(0f, feedbackAlpha - dt * 1.4f)
    }
}

internal fun TowerStackerView.stackercanvas_drawBlock(view: StackerCanvas, canvas: Canvas, left: Float, top: Float, right: Float, height: Float, colorTop: Int, colorBottom: Int, alpha: Int = 255) = with(view) {
    blockPaint.shader = LinearGradient(
        left, top, left, top + height,
        colorTop, colorBottom, Shader.TileMode.CLAMP
    )
    blockPaint.alpha = alpha
    rect.set(left, top, right, top + height - 2f)
    canvas.drawRoundRect(rect, 8f, 8f, blockPaint)

    highlightPaint.alpha = (60 * alpha) / 255
    canvas.drawRect(left + 6f, top + 3f, max(left + 6f, right - 6f), top + 7f, highlightPaint)
}
