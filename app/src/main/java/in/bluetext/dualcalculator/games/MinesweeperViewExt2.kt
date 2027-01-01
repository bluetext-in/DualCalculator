package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.MinesweeperView.*

internal fun MinesweeperView.placeMines(safeRow: Int, safeCol: Int) {
    val candidates = mutableListOf<Pair<Int, Int>>()
    for (r in 0 until side) {
        for (c in 0 until side) {
            if (kotlin.math.abs(r - safeRow) <= 1 && kotlin.math.abs(c - safeCol) <= 1) continue
            candidates.add(r to c)
        }
    }
    candidates.shuffle(Random.Default)
    for (i in 0 until session.level.target) {
        val (mr, mc) = candidates[i]
        grid[mr][mc].isMine = true
    }
    for (r in 0 until side) {
        for (c in 0 until side) {
            if (!grid[r][c].isMine) {
                grid[r][c].adjacentMines = countAdjacentMines(r, c)
            }
        }
    }
    minesPlaced = true
    timerHandler.removeCallbacks(timerRunnable)
    timerHandler.postDelayed(timerRunnable, 1000L)
}

internal fun MinesweeperView.countAdjacentMines(row: Int, col: Int): Int {
    var count = 0
    for (dr in -1..1) {
        for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val nr = row + dr
            val nc = col + dc
            if (nr in 0 until side && nc in 0 until side && grid[nr][nc].isMine) {
                count++
            }
        }
    }
    return count
}

internal fun MinesweeperView.onCellTapped(row: Int, col: Int, flag: Boolean = flagMode) {
    if (gameOver || gameWon) return
    val cell = grid[row][col]

    if (flag) {
        if (cell.isRevealed) return
        cell.isFlagged = !cell.isFlagged
        playAction("click")
        updateHud()
        renderCell(row, col)
        pulseCell(row, col)
        return
    }

    if (cell.isFlagged) return
    if (cell.isRevealed) {
        val rows = maxOf(0, row - 1)..minOf(side - 1, row + 1)
        val cols = maxOf(0, col - 1)..minOf(side - 1, col + 1)
        if (rows.sumOf { r -> cols.count { c -> grid[r][c].isFlagged } } != cell.adjacentMines) return
        for (r in rows) for (c in cols) {
            if (grid[r][c].isFlagged || grid[r][c].isRevealed) continue
            if (grid[r][c].isMine) { handleLose(); return }
            revealFloodFill(r, c)
        }
        playAction("stone")
        pulseCell(row, col)
        if (checkWin()) handleWin() else renderBoard()
        return
    }

    if (!minesPlaced) {
        placeMines(row, col)
    }

    if (cell.isMine) {
        handleLose()
        return
    }

    revealFloodFill(row, col)
    playAction(if (cell.adjacentMines == 0) "pop" else "stone")
    pulseCell(row, col)

    if (checkWin()) {
        handleWin()
    } else {
        updateHud()
        renderBoard()
    }
}

internal fun MinesweeperView.revealFloodFill(startRow: Int, startCol: Int) {
    val queue = ArrayDeque<Pair<Int, Int>>()
    queue.add(startRow to startCol)

    while (queue.isNotEmpty()) {
        val (r, c) = queue.removeFirst()
        val cell = grid[r][c]
        if (cell.isRevealed || cell.isFlagged || cell.isMine) continue
        cell.isRevealed = true

        if (cell.adjacentMines == 0) {
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0 until side && nc in 0 until side) {
                        val neighbor = grid[nr][nc]
                        if (!neighbor.isRevealed && !neighbor.isFlagged && !neighbor.isMine) {
                            queue.add(nr to nc)
                        }
                    }
                }
            }
        }
    }
}

internal fun MinesweeperView.checkWin(): Boolean {
    for (r in 0 until side) {
        for (c in 0 until side) {
            val cell = grid[r][c]
            if (!cell.isMine && !cell.isRevealed) return false
        }
    }
    return true
}

internal fun MinesweeperView.handleWin() {
    gameWon = true
    timerHandler.removeCallbacks(timerRunnable)
    statusText.text = "You Win!"
    statusText.setTextColor(Color.parseColor("#55E2BB"))
    session.finish(maxOf(1, elapsedSeconds), true)
    playAction("clear")
    statusText.animate().scaleX(1.12f).scaleY(1.12f).setDuration(140)
        .withEndAction { statusText.animate().scaleX(1f).scaleY(1f).setDuration(160).start() }.start()
    updateHud()
    renderBoard()
}

internal fun MinesweeperView.handleLose() {
    gameOver = true
    timerHandler.removeCallbacks(timerRunnable)
    statusText.text = "Game Over"
    statusText.setTextColor(Color.parseColor("#FF7B79"))
    for (r in 0 until side) {
        for (c in 0 until side) {
            if (grid[r][c].isMine) {
                grid[r][c].isRevealed = true
            }
        }
    }
    playAction("hit")
    translationX = -dp(5).toFloat()
    animate().translationX(0f).setDuration(220).start()
    session.finish(0, false)
    updateHud()
    renderBoard()
}

internal fun MinesweeperView.renderBoard() {
    for (r in 0 until side) {
        for (c in 0 until side) {
            renderCell(r, c)
        }
    }
}
