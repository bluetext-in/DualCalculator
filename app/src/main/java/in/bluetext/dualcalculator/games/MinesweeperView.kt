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

private data class CellState(
    var isMine: Boolean = false,
    var isRevealed: Boolean = false,
    var isFlagged: Boolean = false,
    var adjacentMines: Int = 0
)

class MinesweeperView(
    context: Context,
    private val gameKey: String = "minesweeper",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    companion object {
        private const val ROWS = 9
        private const val COLS = 9
        private const val MINE_COUNT = 10
    }

    private val grid = Array(ROWS) { Array(COLS) { CellState() } }
    private val cellButtons = Array(ROWS) { arrayOfNulls<TextView>(COLS) }

    private var minesPlaced = false
    private var gameOver = false
    private var gameWon = false
    private var flagMode = false
    private var elapsedSeconds = 0

    private val minesText: TextView
    private val statusText: TextView
    private val timerText: TextView
    private val modeButton: Button
    private val restartButton: Button
    private val boardGrid: GridLayout

    private val timerHandler = Handler(Looper.getMainLooper())
    private val timerRunnable = object : Runnable {
        override fun run() {
            if (!gameOver && !gameWon && minesPlaced) {
                elapsedSeconds++
                updateHud()
                timerHandler.postDelayed(this, 1000L)
            }
        }
    }

    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (_: RuntimeException) {
        null
    }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.parseColor("#ECEFF1"))
        val pad = dp(12)
        setPadding(pad, pad, pad, pad)

        // HUD Row
        val hudRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }

        minesText = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#263238"))
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        statusText = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#37474F"))
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.2f)
        }

        timerText = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END
            setTextColor(Color.parseColor("#263238"))
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        hudRow.addView(minesText)
        hudRow.addView(statusText)
        hudRow.addView(timerText)
        addView(hudRow)

        // Controls Row
        val controlsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
        }

        modeButton = Button(context).apply {
            text = "Reveal"
            isAllCaps = false
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
            setOnClickListener {
                flagMode = !flagMode
                updateModeButton()
                playTone(ToneGenerator.TONE_PROP_BEEP, 40)
            }
        }

        restartButton = Button(context).apply {
            text = "Restart"
            isAllCaps = false
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6)
            }
            setOnClickListener {
                resetGame()
                playTone(ToneGenerator.TONE_PROP_BEEP, 50)
            }
        }

        controlsRow.addView(modeButton)
        controlsRow.addView(restartButton)
        addView(controlsRow)

        // Board Grid
        boardGrid = GridLayout(context).apply {
            rowCount = ROWS
            columnCount = COLS
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            setBackgroundColor(Color.parseColor("#90A4AE"))
            val border = dp(2)
            setPadding(border, border, border, border)
        }

        val cellSize = dp(36)
        val cellMargin = dp(1)

        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                val cellView = TextView(context).apply {
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    typeface = Typeface.DEFAULT_BOLD
                    layoutParams = GridLayout.LayoutParams(
                        GridLayout.spec(r),
                        GridLayout.spec(c)
                    ).apply {
                        width = cellSize
                        height = cellSize
                        setMargins(cellMargin, cellMargin, cellMargin, cellMargin)
                    }
                    setOnClickListener { onCellTapped(r, c) }
                }
                cellButtons[r][c] = cellView
                boardGrid.addView(cellView)
            }
        }

        addView(boardGrid)
        resetGame()
    }

    private fun resetGame() {
        timerHandler.removeCallbacks(timerRunnable)
        minesPlaced = false
        gameOver = false
        gameWon = false
        flagMode = false
        elapsedSeconds = 0

        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                grid[r][c] = CellState()
            }
        }

        statusText.text = "Playing"
        statusText.setTextColor(Color.parseColor("#37474F"))
        updateModeButton()
        updateHud()
        renderBoard()
    }

    private fun updateModeButton() {
        modeButton.text = if (flagMode) "Flag" else "Reveal"
    }

    private fun updateHud() {
        var flagged = 0
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                if (grid[r][c].isFlagged) flagged++
            }
        }
        val minesLeft = MINE_COUNT - flagged
        minesText.text = "Mines: $minesLeft"
        timerText.text = "Time: ${elapsedSeconds}s"
    }

    private fun placeMines(safeRow: Int, safeCol: Int) {
        val candidates = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                if (r == safeRow && c == safeCol) continue
                candidates.add(r to c)
            }
        }
        candidates.shuffle(Random.Default)
        for (i in 0 until MINE_COUNT) {
            val (mr, mc) = candidates[i]
            grid[mr][mc].isMine = true
        }
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                if (!grid[r][c].isMine) {
                    grid[r][c].adjacentMines = countAdjacentMines(r, c)
                }
            }
        }
        minesPlaced = true
        timerHandler.removeCallbacks(timerRunnable)
        timerHandler.postDelayed(timerRunnable, 1000L)
    }

    private fun countAdjacentMines(row: Int, col: Int): Int {
        var count = 0
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = row + dr
                val nc = col + dc
                if (nr in 0 until ROWS && nc in 0 until COLS && grid[nr][nc].isMine) {
                    count++
                }
            }
        }
        return count
    }

    private fun onCellTapped(row: Int, col: Int) {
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

    private fun revealFloodFill(startRow: Int, startCol: Int) {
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
                        if (nr in 0 until ROWS && nc in 0 until COLS) {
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

    private fun checkWin(): Boolean {
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                val cell = grid[r][c]
                if (!cell.isMine && !cell.isRevealed) return false
            }
        }
        return true
    }

    private fun handleWin() {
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

    private fun handleLose() {
        gameOver = true
        timerHandler.removeCallbacks(timerRunnable)
        statusText.text = "Game Over"
        statusText.setTextColor(Color.parseColor("#C62828"))
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                if (grid[r][c].isMine) {
                    grid[r][c].isRevealed = true
                }
            }
        }
        playTone(ToneGenerator.TONE_SUP_ERROR, 250)
        updateHud()
        renderBoard()
    }

    private fun renderBoard() {
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                renderCell(r, c)
            }
        }
    }

    private fun renderCell(r: Int, c: Int) {
        val view = cellButtons[r][c] ?: return
        val cell = grid[r][c]

        val bg = GradientDrawable()
        if (cell.isRevealed) {
            if (cell.isMine) {
                bg.setColor(Color.parseColor("#EF9A9A"))
                view.text = "*"
                view.setTextColor(Color.BLACK)
            } else {
                bg.setColor(Color.parseColor("#CFD8DC"))
                if (cell.adjacentMines > 0) {
                    view.text = cell.adjacentMines.toString()
                    view.setTextColor(numberColor(cell.adjacentMines))
                } else {
                    view.text = ""
                }
            }
        } else {
            bg.setColor(Color.parseColor("#B0BEC5"))
            bg.setStroke(dp(1), Color.parseColor("#78909C"))
            if (cell.isFlagged) {
                view.text = "F"
                view.setTextColor(Color.parseColor("#D32F2F"))
            } else {
                view.text = ""
            }
        }
        view.background = bg
    }

    private fun numberColor(count: Int): Int = when (count) {
        1 -> Color.BLUE
        2 -> Color.parseColor("#008000")
        3 -> Color.RED
        4 -> Color.parseColor("#000080")
        5 -> Color.parseColor("#800000")
        6 -> Color.parseColor("#008080")
        7 -> Color.BLACK
        else -> Color.DKGRAY
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        if (isSoundOn()) {
            toneGenerator?.startTone(toneType, durationMs)
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        timerHandler.removeCallbacks(timerRunnable)
        toneGenerator?.release()
        toneGenerator = null
    }
}
