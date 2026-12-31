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

internal fun MinesweeperView.initView() {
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
        text = "Pause"
        isAllCaps = false
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(6)
        }
        setOnClickListener {
            session.pauseCard()
            playTone(ToneGenerator.TONE_PROP_BEEP, 50)
        }
    }

    controlsRow.addView(modeButton)
    controlsRow.addView(restartButton)
    addView(controlsRow)

    zoom = MineZoom(context)
    addView(zoom, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
}

internal fun MinesweeperView.buildMineGrid() {
    zoom.removeAllViews()
    zoom.reset(side == 16)
    boardGrid = GridLayout(context).apply {
        rowCount = side
        columnCount = side
        setBackgroundColor(Color.parseColor("#90A4AE"))
        val border = dp(2)
        setPadding(border, border, border, border)
    }

    val cellSize = ((minOf(zoom.width, zoom.height) - dp(4)) / side - 2 * dp(1)).coerceAtLeast(1)
    val cellMargin = dp(1)

    for (r in 0 until side) {
        for (c in 0 until side) {
            val cellView = TextView(context).apply {
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_PX, cellSize * 0.55f)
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
                setOnLongClickListener { onCellTapped(r, c, true); true }
            }
            cellButtons[r][c] = cellView
            boardGrid.addView(cellView)
        }
    }

    zoom.addView(boardGrid, android.widget.FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
    resetGame()
}

internal fun MinesweeperView.resetGame() {
    timerHandler.removeCallbacks(timerRunnable)
    minesPlaced = false
    gameOver = false
    gameWon = false
    flagMode = false
    elapsedSeconds = 0

    for (r in 0 until side) {
        for (c in 0 until side) {
            grid[r][c] = CellState()
        }
    }

    statusText.text = "Playing"
    statusText.setTextColor(Color.parseColor("#37474F"))
    updateModeButton()
    updateHud()
    renderBoard()
}

internal fun MinesweeperView.updateModeButton() {
    modeButton.text = if (flagMode) "Flag" else "Reveal"
}

internal fun MinesweeperView.updateHud() {
    var flagged = 0
    for (r in 0 until side) {
        for (c in 0 until side) {
            if (grid[r][c].isFlagged) flagged++
        }
    }
    val minesLeft = session.level.target - flagged
    minesText.text = "Mines: $minesLeft"
    timerText.text = "Time: ${elapsedSeconds}s"
}
