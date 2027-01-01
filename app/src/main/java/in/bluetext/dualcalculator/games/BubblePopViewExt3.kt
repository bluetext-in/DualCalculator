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

internal fun BubblePopView.bubblecanvasview_snapAndResolve(view: BubbleCanvasView) = with(view) {
    flying = false
    visuals.hit(flyX, flyY)
    spawnPopFx(flyX, flyY, palette[flyColor % palette.size])
    var bestR = 0
    var bestC = 0
    var bestDist = Float.MAX_VALUE
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            if (grid[r][c] != -1) continue
            val (cx, cy) = cellCenter(r, c)
            val d = hypot(flyX - cx, flyY - cy)
            if (d < bestDist) {
                bestDist = d
                bestR = r
                bestC = c
            }
        }
    }
    val bomb = flyColor == 6
    val start = bestR * cols + bestC
    if (flyColor >= 6) {
        val first = flood.firstNeighbor(start)
        flyColor = if (first < 0) pickAvailableColor() else first
    }
    grid[bestR][bestC] = flyColor
    hintTarget = null

    val cluster = flood.cluster(start, bomb)
    if (bomb) session.event("bubble_bomb")
    var gained = 0
    if (bomb || cluster >= 3) {
        for (pass in 0..1) {
            val falling = pass == 1
            val count = if (falling) flood.floating() else cluster
            if (falling && count >= 5) session.event("bubble_drop")
            for (i in 0 until count) {
                val r = flood.queue[i] / cols
                val c = flood.queue[i] % cols
                val (cx, cy) = cellCenter(r, c)
                cascade.add(cx, cy, grid[r][c], falling)
                grid[r][c] = -1
                gained += if (falling) 20 else 10
            }
        }
        ctx.haptics.medium()
    } else {
        playTone(ToneGenerator.TONE_PROP_BEEP, 30)
    }

    if (gained > 0) {
        score += gained
    }

    moves--
    val won = score >= session.level.target || grid.all { row -> row.all { it < 0 } }
    shotsUntilDrop--
    if (!won && shotsUntilDrop <= 0) {
        shotsUntilDrop = shotsPerDrop
        dropCeiling()
    }

    if (won || moves <= 0 || checkGameOver()) {
        gameOver = true
        cascade.outcome = if (won) 1 else -1
    } else {
        curColor = nextColor
        nextColor = when (moves % 7) {
            1 -> 6
            4 -> 7
            else -> pickAvailableColor()
        }
    }
    updateStatus()
}

internal fun BubblePopView.bubblecanvasview_dropCeiling(view: BubbleCanvasView) = with(view) {
    for (r in rows - 1 downTo 1) {
        for (c in 0 until cols) {
            grid[r][c] = grid[r - 1][c]
        }
    }
    for (c in 0 until cols) {
        grid[0][c] = Random.nextInt(palette.size)
    }
    playTone(ToneGenerator.TONE_PROP_NACK, 65)
}

internal fun BubblePopView.bubblecanvasview_checkGameOver(view: BubbleCanvasView): Boolean = with(view) {
    for (r in loseRow until rows) {
        for (c in 0 until cols) {
            if (grid[r][c] != -1) return@with true
        }
    }
    return@with false
}

internal fun BubblePopView.bubblecanvasview_spawnPopFx(view: BubbleCanvasView, x: Float, y: Float, color: Int, drop: Boolean = false) = with(view) {
    val count = if (drop) 4 else 5
    for (i in 0 until count) {
        val ang = Random.nextFloat() * (2f * PI.toFloat())
        val spd = if (drop) 40f + Random.nextFloat() * 70f else 80f + Random.nextFloat() * 110f
        val particle = particles.acquire()
        particle.x = x
        particle.y = y
        particle.vx = cos(ang) * spd
        particle.vy = sin(ang) * spd - if (drop) 20f else 60f
        particle.color = color
        particle.life = 0.45f + Random.nextFloat() * 0.25f
        particle.radius = if (drop) 6f else 4f
    }
}
