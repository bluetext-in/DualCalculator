package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.DotsAndBoxesView.*

internal fun DotsAndBoxesView.claimEdge(edge: Edge) {
    if (gameOver) return
    val claimed = if (edge.isHorizontal) {
        if (hEdges[edge.row][edge.col] != 0) return
        hEdges[edge.row][edge.col] = currentPlayer
        true
    } else {
        if (vEdges[edge.row][edge.col] != 0) return
        vEdges[edge.row][edge.col] = currentPlayer
        true
    }
    if (!claimed) return

    val boxesCompleted = checkAndFillBoxes()
    if (boxesCompleted > 0) {
        playTone(ToneGenerator.TONE_PROP_ACK, 90)
    } else {
        playTone(ToneGenerator.TONE_PROP_BEEP, 45)
    }

    if (p1Score + p2Score == gridSize * gridSize) {
        gameOver = true
        playTone(ToneGenerator.TONE_PROP_BEEP2, 180)
        updateHud()
        boardView.invalidate()
        onScore(gameKey, p1Score)
        return
    }

    if (boxesCompleted == 0) {
        currentPlayer = if (currentPlayer == 1) 2 else 1
    }
    updateHud()
    boardView.invalidate()

    if (vsAi && currentPlayer == 2 && !gameOver) {
        handler.removeCallbacks(aiRunnable)
        handler.postDelayed(aiRunnable, 320L)
    }
}

internal fun DotsAndBoxesView.checkAndFillBoxes(): Int {
    var gained = 0
    for (r in 0 until gridSize) {
        for (c in 0 until gridSize) {
            if (boxes[r][c] == 0 && countSides(r, c) == 4) {
                boxes[r][c] = currentPlayer
                if (currentPlayer == 1) p1Score++ else p2Score++
                gained++
            }
        }
    }
    return gained
}

internal fun DotsAndBoxesView.countSides(r: Int, c: Int): Int {
    var count = 0
    if (hEdges[r][c] != 0) count++
    if (hEdges[r + 1][c] != 0) count++
    if (vEdges[r][c] != 0) count++
    if (vEdges[r][c + 1] != 0) count++
    return count
}

internal fun DotsAndBoxesView.getAvailableEdges(): List<Edge> {
    val list = ArrayList<Edge>()
    for (r in 0 until dotCount) {
        for (c in 0 until gridSize) {
            if (hEdges[r][c] == 0) list.add(Edge(true, r, c))
        }
    }
    for (r in 0 until gridSize) {
        for (c in 0 until dotCount) {
            if (vEdges[r][c] == 0) list.add(Edge(false, r, c))
        }
    }
    return list
}

internal fun DotsAndBoxesView.adjacentBoxes(edge: Edge): List<Pair<Int, Int>> {
    val result = ArrayList<Pair<Int, Int>>(2)
    if (edge.isHorizontal) {
        if (edge.row > 0) result.add(edge.row - 1 to edge.col)
        if (edge.row < gridSize) result.add(edge.row to edge.col)
    } else {
        if (edge.col > 0) result.add(edge.row to edge.col - 1)
        if (edge.col < gridSize) result.add(edge.row to edge.col)
    }
    return result
}

internal fun DotsAndBoxesView.performAiMove() {
    if (gameOver || !vsAi || currentPlayer != 2) return
    val available = getAvailableEdges()
    if (available.isEmpty()) return

    // 1. Complete any 3-sided box immediately.
    val scoringMoves = available.filter { edge ->
        adjacentBoxes(edge).any { (r, c) -> countSides(r, c) == 3 }
    }
    if (scoringMoves.isNotEmpty()) {
        claimEdge(scoringMoves[Random.nextInt(scoringMoves.size)])
        return
    }

    // 2. Avoid giving away a 3-sided box (moves that leave an adjacent box at 2 sides -> 3).
    val safeMoves = available.filter { edge ->
        adjacentBoxes(edge).none { (r, c) -> countSides(r, c) == 2 }
    }
    val pool = if (safeMoves.isNotEmpty()) safeMoves else available
    claimEdge(pool[Random.nextInt(pool.size)])
}

internal fun DotsAndBoxesView.boardview_onTouchEvent(view: BoardView, event: MotionEvent): Boolean = with(view) {
    if (event.action != MotionEvent.ACTION_UP) return@with true
    if (gameOver || (vsAi && currentPlayer == 2) || cellSize <= 0f) return@with true

    val x = event.x
    val y = event.y
    val threshold = cellSize * 0.34f
    var bestEdge: Edge? = null
    var bestDist = threshold

    // Check horizontal edges
    for (r in 0 until dotCount) {
        val ey = startY + r * cellSize
        val dy = abs(y - ey)
        if (dy >= bestDist) continue
        for (c in 0 until gridSize) {
            if (hEdges[r][c] != 0) continue
            val ex1 = startX + c * cellSize
            val ex2 = ex1 + cellSize
            if (x in (ex1 + dotRadius * 0.5f)..(ex2 - dotRadius * 0.5f) && dy < bestDist) {
                bestDist = dy
                bestEdge = Edge(true, r, c)
            }
        }
    }

    // Check vertical edges
    for (c in 0 until dotCount) {
        val ex = startX + c * cellSize
        val dx = abs(x - ex)
        if (dx >= bestDist) continue
        for (r in 0 until gridSize) {
            if (vEdges[r][c] != 0) continue
            val ey1 = startY + r * cellSize
            val ey2 = ey1 + cellSize
            if (y in (ey1 + dotRadius * 0.5f)..(ey2 - dotRadius * 0.5f) && dx < bestDist) {
                bestDist = dx
                bestEdge = Edge(false, r, c)
            }
        }
    }

    bestEdge?.let { claimEdge(it) }
    return@with true
}
