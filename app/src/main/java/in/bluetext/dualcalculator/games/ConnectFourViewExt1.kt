package `in`.bluetext.dualcalculator.games
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.BounceInterpolator
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ConnectFourView.*

internal fun ConnectFourView.initView() {
    orientation = VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    val pad = dp(12)
    setPadding(pad, pad, pad, pad)

    statusText = TextView(context).apply {
        textSize = 18f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        setPadding(0, dp(4), 0, dp(10))
    }
    addView(
        statusText,
        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    )

    boardView = BoardView(context)
    addView(
        boardView,
        LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
    )

    val controlsRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(0, dp(12), 0, dp(4))
    }

    modeButton = Button(context).apply {
        text = "vs AI"
        setOnClickListener {
            vsAi = !vsAi
            text = if (vsAi) "vs AI" else "2P"
            playTone(ToneGenerator.TONE_PROP_BEEP, 40)
            restart()
        }
    }
    controlsRow.addView(
        modeButton,
        LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(8)
        }
    )

    restartButton = Button(context).apply {
        text = "Restart"
        setOnClickListener {
            playTone(ToneGenerator.TONE_PROP_BEEP2, 40)
            restart()
        }
    }
    controlsRow.addView(
        restartButton,
        LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(8)
        }
    )

    addView(
        controlsRow,
        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    )

    updateStatus()
}

internal fun ConnectFourView.dp(value: Int): Int {
    return (value * resources.displayMetrics.density).toInt()
}

internal fun ConnectFourView.playTone(tone: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(tone, durationMs)
    } catch (_: Exception) {
        // Ignore audio errors on devices without audio sink
    }
}

internal fun ConnectFourView.restart() {
    removeCallbacks(aiRunnable)
    dropAnimator?.cancel()
    dropAnimator = null
    fallingDisc = null
    isAnimating = false
    aiThinking = false
    gameOver = false
    winningCells = emptyList()
    currentPlayer = ConnectFourViewConsts.PLAYER_1
    for (r in 0 until ConnectFourViewConsts.ROWS) {
        for (c in 0 until ConnectFourViewConsts.COLS) {
            board[r][c] = ConnectFourViewConsts.EMPTY
        }
    }
    updateStatus()
    boardView.invalidate()
}

internal fun ConnectFourView.updateStatus() {
    statusText.text = when {
        gameOver && winningCells.isNotEmpty() -> {
            val winner = board[winningCells[0].row][winningCells[0].col]
            if (winner == ConnectFourViewConsts.PLAYER_1) {
                "Red Wins!"
            } else {
                if (vsAi) "AI (Yellow) Wins!" else "Yellow Wins!"
            }
        }
        gameOver -> "Draw!"
        currentPlayer == ConnectFourViewConsts.PLAYER_1 -> "Red's Turn"
        vsAi -> "AI Thinking..."
        else -> "Yellow's Turn"
    }
}

internal fun ConnectFourView.findOpenRow(col: Int): Int {
    for (r in ConnectFourViewConsts.ROWS - 1 downTo 0) {
        if (board[r][col] == ConnectFourViewConsts.EMPTY) return r
    }
    return -1
}

internal fun ConnectFourView.dropInColumn(col: Int) {
    if (col !in 0 until ConnectFourViewConsts.COLS || gameOver || isAnimating) return
    val targetRow = findOpenRow(col)
    if (targetRow < 0) return

    val player = currentPlayer
    isAnimating = true
    val disc = FallingDisc(col = col, targetRow = targetRow, player = player, currentRow = -0.6f)
    fallingDisc = disc
    playTone(ToneGenerator.TONE_PROP_ACK, 35)

    dropAnimator?.cancel()
    val duration = (160L + targetRow * 45L)
    dropAnimator = ValueAnimator.ofFloat(-0.6f, targetRow.toFloat()).apply {
        this.duration = duration
        interpolator = BounceInterpolator()
        addUpdateListener { anim ->
            disc.currentRow = anim.animatedValue as Float
            boardView.invalidate()
        }
        addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (fallingDisc !== disc) return
                fallingDisc = null
                isAnimating = false
                board[targetRow][col] = player
                onDiscLanded(targetRow, col, player)
            }
        })
        start()
    }
}
