package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.BubblePopView.*

internal fun BubblePopView.bubblecanvasview_pickAvailableColor(view: BubbleCanvasView): Int = with(view) {
    val present = mutableSetOf<Int>()
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val v = grid[r][c]
            if (v >= 0) present.add(v)
        }
    }
    return@with if (present.isNotEmpty()) present.random() else Random.nextInt(palette.size)
}

internal fun BubblePopView.bubblecanvasview_cellCenter(view: BubbleCanvasView, row: Int, col: Int): Pair<Float, Float> = with(view) {
    val offset = if (row % 2 == 1) bubbleR else 0f
    val x = padX + bubbleR + col * bubbleD + offset
    val y = padY + bubbleR + row * rowH
    return@with x to y
}

internal fun BubblePopView.bubblecanvasview_getNeighbors(view: BubbleCanvasView, row: Int, col: Int): List<GridPos> = with(view) {
    val isOdd = row % 2 == 1
    val deltas = if (isOdd) {
        arrayOf(
            0 to -1, 0 to 1,
            -1 to 0, -1 to 1,
            1 to 0, 1 to 1
        )
    } else {
        arrayOf(
            0 to -1, 0 to 1,
            -1 to -1, -1 to 0,
            1 to -1, 1 to 0
        )
    }
    val result = ArrayList<GridPos>(6)
    for ((dr, dc) in deltas) {
        val nr = row + dr
        val nc = col + dc
        if (nr in 0 until rows && nc in 0 until cols) {
            result.add(GridPos(nr, nc))
        }
    }
    return@with result
}

internal fun BubblePopView.bubblecanvasview_clampAim(view: BubbleCanvasView, angle: Float): Float = with(view) {
    val minA = (-PI + 0.21).toFloat()
    val maxA = (-0.21).toFloat()
    var a = angle
    if (a > 0f) {
        a = if (a > PI / 2) minA else maxA
    }
    return@with a.coerceIn(minA, maxA)
}

internal fun BubblePopView.bubblecanvasview_update(view: BubbleCanvasView, dt: Float) = with(view) {
    visuals.advance(dt)
    if (cascade.busy) cascade.tick(dt)
    if (!cascade.busy && cascade.outcome != 0) {
        val won = cascade.outcome > 0
        cascade.outcome = 0
        if (won && session.level.id == 60) session.event("bubble_final")
        session.finish(score, won, moves + 1)
        return@with
    }
    if (hintTimer > 0f) {
        hintTimer -= dt
        if (hintTimer <= 0f) hintTarget = null
    }

    for (i in particles.lastIndex downTo 0) {
        val p = particles[i]
        p.life -= dt
        if (p.life <= 0f) {
            particles.removeAt(i)
        } else {
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 420f * dt
        }
    }

    if (!flying || gameOver) return@with

    val steps = 8
    val subDt = dt / steps
    for (s in 0 until steps) {
        flyX += flyVx * subDt
        flyY += flyVy * subDt

        if (flyX - bubbleR <= 0f) {
            flyX = bubbleR
            flyVx = abs(flyVx)
            playTone(ToneGenerator.TONE_PROP_BEEP, 20)
        } else if (flyX + bubbleR >= fieldW) {
            flyX = fieldW - bubbleR
            flyVx = -abs(flyVx)
            playTone(ToneGenerator.TONE_PROP_BEEP, 20)
        }

        if (flyY - bubbleR <= padY || hitsAnyBubble(flyX, flyY)) {
            snapAndResolve()
            break
        }
    }
}

internal fun BubblePopView.bubblecanvasview_hitsAnyBubble(view: BubbleCanvasView, x: Float, y: Float): Boolean = with(view) {
    val hitDist = bubbleD * 0.88f
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            if (grid[r][c] == -1) continue
            val (cx, cy) = cellCenter(r, c)
            if (hypot(x - cx, y - cy) <= hitDist) {
                return@with true
            }
        }
    }
    return@with false
}
