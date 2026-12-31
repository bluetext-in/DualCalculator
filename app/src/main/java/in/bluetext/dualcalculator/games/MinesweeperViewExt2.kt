package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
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
    for (r in 0 until MinesweeperViewConsts.ROWS) {
        for (c in 0 until MinesweeperViewConsts.COLS) {
            if (r == safeRow && c == safeCol) continue
            candidates.add(r to c)
        }
    }
    candidates.shuffle(Random.Default)
    for (i in 0 until MinesweeperViewConsts.MINE_COUNT) {
        val (mr, mc) = candidates[i]
        grid[mr][mc].isMine = true
    }
    for (r in 0 until MinesweeperViewConsts.ROWS) {
        for (c in 0 until MinesweeperViewConsts.COLS) {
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
            if (nr in 0 until MinesweeperViewConsts.ROWS && nc in 0 until MinesweeperViewConsts.COLS && grid[nr][nc].isMine) {
                count++
            }
        }
    }
    return count
}

internal fun MinesweeperView.onCellTapped(row: Int, col: Int) {
    if (gameOver || gameWon) return
    val cell = grid[row][col]

    if (flagMode) {
        if (cell.isRevealed) return
        cell.isFlagged = !cell.isFlagged
        playTone(ToneGenerator.TONE_PROP_BEEP, 35)
        updateHud()
        renderCell(row, col)
        return
    }

    if (cell.isFlagged || cell.isRevealed) return

    if (!minesPlaced) {
        placeMines(row, col)
    }

    if (cell.isMine) {
        handleLose()
        return
    }

    revealFloodFill(row, col)
    playTone(ToneGenerator.TONE_PROP_ACK, 30)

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
                    if (nr in 0 until MinesweeperViewConsts.ROWS && nc in 0 until MinesweeperViewConsts.COLS) {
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
    for (r in 0 until MinesweeperViewConsts.ROWS) {
        for (c in 0 until MinesweeperViewConsts.COLS) {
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
    statusText.setTextColor(Color.parseColor("#2E7D32"))
    val score = (1000 - elapsedSeconds * 5).coerceAtLeast(100)
    onScore(gameKey, score)
    playTone(ToneGenerator.TONE_PROP_BEEP2, 180)
    updateHud()
    renderBoard()
}

internal fun MinesweeperView.handleLose() {
    gameOver = true
    timerHandler.removeCallbacks(timerRunnable)
    statusText.text = "Game Over"
    statusText.setTextColor(Color.parseColor("#C62828"))
    for (r in 0 until MinesweeperViewConsts.ROWS) {
        for (c in 0 until MinesweeperViewConsts.COLS) {
            if (grid[r][c].isMine) {
                grid[r][c].isRevealed = true
            }
        }
    }
    playTone(ToneGenerator.TONE_SUP_ERROR, 250)
    updateHud()
    renderBoard()
}

internal fun MinesweeperView.renderBoard() {
    for (r in 0 until MinesweeperViewConsts.ROWS) {
        for (c in 0 until MinesweeperViewConsts.COLS) {
            renderCell(r, c)
        }
    }
}
