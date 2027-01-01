package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.min
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.SudokuView.*

internal fun SudokuView.initView() {
    orientation = VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    setBackgroundColor(Color.parseColor("#0F172A"))
    val pad = dp(12)
    setPadding(pad, pad, pad, pad)

    statusText = TextView(context).apply {
        setTextColor(Color.parseColor("#E2E8F0"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        text = "Sudoku • Tap a cell to begin"
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        }
    }
    addView(statusText)

    boardView = SudokuBoardView(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
            bottomMargin = dp(10)
        }
    }
    addView(boardView)

    val actionRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        }
    }
    actionRow.addView(createActionButton("Erase", "#475569") { eraseSelected() })
    actionRow.addView(createActionButton("Hint", "#0284C7") { applyHint() })
    actionRow.addView(createActionButton("Notes", "#059669") {
        pencil = !pencil
        updateStatus("Hints: $hintsUsed • Mistakes: $mistakes/3")
    })
    actionRow.addView(createActionButton("Pause", "#475569") { session.pauseCard() })
    addView(actionRow)

    val numRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }
    for (digit in 1..9) {
        val btn = Button(context).apply {
            text = digit.toString()
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundColor(Color.parseColor("#1E293B"))
            setPadding(0, dp(8), 0, dp(8))
            minimumWidth = 0
            minimumHeight = 0
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            }
            setOnClickListener { enterDigit(digit) }
        }
        numRow.addView(btn)
    }
    addView(numRow)

}

internal fun SudokuView.createActionButton(label: String, colorHex: String, onClick: () -> Unit): Button {
    return Button(context).apply {
        text = label
        isAllCaps = false
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        typeface = Typeface.DEFAULT_BOLD
        setBackgroundColor(Color.parseColor(colorHex))
        setPadding(dp(8), dp(6), dp(8), dp(6))
        minimumHeight = 0
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(4)
            marginEnd = dp(4)
        }
        setOnClickListener { onClick() }
    }
}

internal fun SudokuView.startNewGame() {
    boardView.juice?.clear()
    boardView.pulseStarted = 0L
    boardView.juiceUntil = 0L
    val base = SudokuViewConsts.BASE_GRIDS.random()
    val perm = (1..9).shuffled()
    val rowBandOrder = listOf(0, 1, 2).shuffled()
    val colBandOrder = listOf(0, 1, 2).shuffled()

    val rowMap = IntArray(9)
    val colMap = IntArray(9)
    var ri = 0
    for (b in rowBandOrder) {
        val inner = listOf(0, 1, 2).shuffled()
        for (r in inner) rowMap[ri++] = b * 3 + r
    }
    var ci = 0
    for (b in colBandOrder) {
        val inner = listOf(0, 1, 2).shuffled()
        for (c in inner) colMap[ci++] = b * 3 + c
    }

    for (r in 0 until 9) {
        for (c in 0 until 9) {
            val value = perm[base[rowMap[r]][colMap[c]] - 1]
            solution[r][c] = value
            board[r][c] = value
            given[r][c] = true
            conflicts[r][c] = false
        }
    }

    SudokuGenerator.removeClues(board, session.level.target, (0 until 81).shuffled())
    for (r in 0..8) for (c in 0..8) given[r][c] = board[r][c] != 0
    notes.forEach { it.fill(0) }
    seconds = 0
    pencil = false

    selectedRow = -1
    selectedCol = -1
    hintsUsed = 0
    mistakes = 0
    solved = false
    updateStatus("Sudoku • Fill all cells with 1–9")
    boardView.invalidate()
    playTone(ToneGenerator.TONE_PROP_BEEP, 60)
}

internal fun SudokuView.enterDigit(digit: Int) {
    if (solved || selectedRow !in 0..8 || selectedCol !in 0..8) return
    if (given[selectedRow][selectedCol]) {
        playTone(ToneGenerator.TONE_PROP_NACK, 60)
        return
    }
    if (pencil && board[selectedRow][selectedCol] == 0) {
        notes[selectedRow][selectedCol] = notes[selectedRow][selectedCol] xor (1 shl digit)
        boardView.invalidate()
        return
    }
    board[selectedRow][selectedCol] = digit
    notes[selectedRow][selectedCol] = 0
    recomputeConflicts()
    if (digit != solution[selectedRow][selectedCol]) {
        conflicts[selectedRow][selectedCol] = true
        mistakes++
        boardView.pulseCell(selectedRow, selectedCol, 0xFFFF5874.toInt(), 10)
        if (mistakes >= 3) { solved = true; session.finish(0, false); return }
        playTone(ToneGenerator.TONE_SUP_ERROR, 90)
        updateStatus("Conflict detected! • Mistakes: $mistakes")
    } else {
        boardView.pulseCell(selectedRow, selectedCol, 0xFF63E6C3.toInt(), 7)
        playTone(ToneGenerator.TONE_PROP_ACK, 45)
        updateStatus("Hints: $hintsUsed • Mistakes: $mistakes")
    }
    boardView.invalidate()
    checkWin()
}

internal fun SudokuView.eraseSelected() {
    if (solved || selectedRow !in 0..8 || selectedCol !in 0..8) return
    if (given[selectedRow][selectedCol]) return
    board[selectedRow][selectedCol] = 0
    notes[selectedRow][selectedCol] = 0
    recomputeConflicts()
    playTone(ToneGenerator.TONE_PROP_BEEP, 40)
    updateStatus("Hints: $hintsUsed • Mistakes: $mistakes")
    boardView.invalidate()
}
