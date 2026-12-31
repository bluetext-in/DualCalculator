package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
import `in`.bluetext.dualcalculator.games.CheckersView.*

internal fun CheckersView.initView() {
    orientation = VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    setBackgroundColor(Color.parseColor("#2A1D15"))
    val pad = dp(12)
    setPadding(pad, pad, pad, pad)

    // Title & Status HUD
    val headerRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        }
    }

    statusText = TextView(context).apply {
        setTextColor(Color.parseColor("#F5E6D3"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
        typeface = Typeface.DEFAULT_BOLD
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
    }

    scoreText = TextView(context).apply {
        setTextColor(Color.parseColor("#E3C598"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        gravity = Gravity.END
    }

    headerRow.addView(statusText)
    headerRow.addView(scoreText)
    addView(headerRow)

    // Board Canvas
    boardView = BoardCanvasView(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(4)
            bottomMargin = dp(10)
        }
    }
    addView(boardView)

    // Controls row
    val controlsRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    modeButton = createStyledButton("Mode: vs AI", "#5A3E2B").apply {
        layoutParams = LayoutParams(0, dp(46), 1f).apply {
            marginEnd = dp(8)
        }
        setOnClickListener {
            vsAi = !vsAi
            text = if (vsAi) "Mode: vs AI" else "Mode: 2P"
            playTone(ToneGenerator.TONE_PROP_BEEP, 50)
            resetGame()
        }
    }

    restartButton = createStyledButton("Restart", "#9E3623").apply {
        layoutParams = LayoutParams(0, dp(46), 1f).apply {
            marginStart = dp(8)
        }
        setOnClickListener {
            playTone(ToneGenerator.TONE_PROP_BEEP, 60)
            resetGame()
        }
    }

    controlsRow.addView(modeButton)
    controlsRow.addView(restartButton)
    addView(controlsRow)

    resetGame()
}

internal fun CheckersView.createStyledButton(label: String, colorHex: String): Button {
    return Button(context).apply {
        text = label
        isAllCaps = false
        setTextColor(Color.parseColor("#FFF8EE"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Typeface.DEFAULT_BOLD
        background = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(Color.parseColor(colorHex))
            setStroke(dp(1), Color.parseColor("#C9A277"))
        }
    }
}

internal fun CheckersView.dp(value: Int): Int {
    return (value * resources.displayMetrics.density).toInt()
}

internal fun CheckersView.playTone(tone: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(tone, durationMs)
    } catch (_: Exception) {
    }
}

internal fun CheckersView.resetGame() {
    handler.removeCallbacks(aiRunnable)
    for (r in 0 until boardSize) {
        for (c in 0 until boardSize) {
            board[r][c] = null
        }
    }
    // Black at top (rows 0..2), Red at bottom (rows 5..7)
    for (r in 0..2) {
        for (c in 0 until boardSize) {
            if ((r + c) % 2 == 1) {
                board[r][c] = CheckerPiece(isRed = false, isKing = false)
            }
        }
    }
    for (r in 5..7) {
        for (c in 0 until boardSize) {
            if ((r + c) % 2 == 1) {
                board[r][c] = CheckerPiece(isRed = true, isKing = false)
            }
        }
    }

    isRedTurn = true
    gameOver = false
    winnerText = ""
    selectedRow = -1
    selectedCol = -1
    lockedJumpRow = -1
    lockedJumpCol = -1
    validMoves = emptyList()
    redCapturedCount = 0
    blackCapturedCount = 0

    updateHud()
    boardView.invalidate()
}

internal fun CheckersView.updateHud() {
    statusText.text = when {
        gameOver -> winnerText
        isRedTurn -> if (lockedJumpRow >= 0) "Red: Jump again!" else "Red's turn"
        else -> if (vsAi) "Black (AI) thinking..." else if (lockedJumpRow >= 0) "Black: Jump again!" else "Black's turn"
    }
    val blackLabel = if (vsAi) "AI" else "P2"
    scoreText.text = "Red $redWins  •  $blackLabel $blackWins"
}
