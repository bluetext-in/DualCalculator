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
    val neighbors = getNeighbors(bestR, bestC).filter { grid[it.row][it.col] >= 0 }
    if (flyColor >= 6) flyColor = neighbors.firstOrNull()?.let { grid[it.row][it.col] } ?: pickAvailableColor()
    grid[bestR][bestC] = flyColor
    hintTarget = null

    val cluster = if (bomb) neighbors + GridPos(bestR, bestC) else findCluster(bestR, bestC, flyColor)
    if (bomb) session.event("bubble_bomb")
    var gained = 0
    if (bomb || cluster.size >= 3) {
        for (pos in cluster) {
            val (cx, cy) = cellCenter(pos.row, pos.col)
            cascade.add(cx, cy, grid[pos.row][pos.col], false)
            grid[pos.row][pos.col] = -1
            gained += 10
        }
        val floating = findFloatingBubbles()
        if (floating.size >= 5) session.event("bubble_drop")
        for (pos in floating) {
            val colorIdx = grid[pos.row][pos.col]
            val (cx, cy) = cellCenter(pos.row, pos.col)
            cascade.add(cx, cy, colorIdx, true)
            grid[pos.row][pos.col] = -1
            gained += 20
        }
        ctx.haptics.light()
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

internal fun BubblePopView.bubblecanvasview_findCluster(view: BubbleCanvasView, startR: Int, startC: Int, color: Int): List<GridPos> = with(view) {
    val visited = HashSet<GridPos>()
    val queue = ArrayDeque<GridPos>()
    val start = GridPos(startR, startC)
    queue.add(start)
    visited.add(start)
    while (queue.isNotEmpty()) {
        val cur = queue.removeFirst()
        for (n in getNeighbors(cur.row, cur.col)) {
            if (n !in visited && grid[n.row][n.col] == color) {
                visited.add(n)
                queue.add(n)
            }
        }
    }
    return@with visited.toList()
}

internal fun BubblePopView.bubblecanvasview_findFloatingBubbles(view: BubbleCanvasView): List<GridPos> = with(view) {
    val anchored = HashSet<GridPos>()
    val queue = ArrayDeque<GridPos>()
    for (c in 0 until cols) {
        if (grid[0][c] != -1) {
            val p = GridPos(0, c)
            anchored.add(p)
            queue.add(p)
        }
    }
    while (queue.isNotEmpty()) {
        val cur = queue.removeFirst()
        for (n in getNeighbors(cur.row, cur.col)) {
            if (n !in anchored && grid[n.row][n.col] != -1) {
                anchored.add(n)
                queue.add(n)
            }
        }
    }
    val floating = mutableListOf<GridPos>()
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            if (grid[r][c] != -1 && GridPos(r, c) !in anchored) {
                floating.add(GridPos(r, c))
            }
        }
    }
    return@with floating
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
        particles.add(
            PopFx(
                x = x,
                y = y,
                vx = cos(ang) * spd,
                vy = sin(ang) * spd - if (drop) 20f else 60f,
                color = color,
                life = 0.45f + Random.nextFloat() * 0.25f,
                radius = if (drop) 6f else 4f
            )
        )
    }
}
