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

internal fun ConnectFourView.onDiscLanded(row: Int, col: Int, player: Int) {
    val win = findWinningFour(player)
    if (win.isNotEmpty()) {
        winningCells = win
        gameOver = true
        if (player == ConnectFourViewConsts.PLAYER_1) {
            player1Wins++
            onScore(gameKey, player1Wins)
            playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180)
        } else {
            playTone(ToneGenerator.TONE_PROP_NACK, 180)
        }
        updateStatus()
        boardView.invalidate()
        return
    }

    if (isBoardFull()) {
        gameOver = true
        playTone(ToneGenerator.TONE_PROP_BEEP2, 120)
        updateStatus()
        boardView.invalidate()
        return
    }

    currentPlayer = if (player == ConnectFourViewConsts.PLAYER_1) ConnectFourViewConsts.PLAYER_2 else ConnectFourViewConsts.PLAYER_1
    updateStatus()
    boardView.invalidate()

    if (vsAi && currentPlayer == ConnectFourViewConsts.PLAYER_2) {
        aiThinking = true
        postDelayed(aiRunnable, 260L)
    }
}

internal fun ConnectFourView.isBoardFull(): Boolean {
    for (c in 0 until ConnectFourViewConsts.COLS) {
        if (board[0][c] == ConnectFourViewConsts.EMPTY) return false
    }
    return true
}

internal fun ConnectFourView.findWinningFour(player: Int): List<Cell> {
    val dirs = arrayOf(
        intArrayOf(0, 1),
        intArrayOf(1, 0),
        intArrayOf(1, 1),
        intArrayOf(1, -1)
    )
    for (r in 0 until ConnectFourViewConsts.ROWS) {
        for (c in 0 until ConnectFourViewConsts.COLS) {
            if (board[r][c] != player) continue
            for (d in dirs) {
                val dr = d[0]
                val dc = d[1]
                val cells = mutableListOf(Cell(r, c))
                for (step in 1..3) {
                    val nr = r + dr * step
                    val nc = c + dc * step
                    if (nr in 0 until ConnectFourViewConsts.ROWS && nc in 0 until ConnectFourViewConsts.COLS && board[nr][nc] == player) {
                        cells.add(Cell(nr, nc))
                    } else {
                        break
                    }
                }
                if (cells.size == 4) return cells
            }
        }
    }
    return emptyList()
}

internal fun ConnectFourView.chooseAiColumn(): Int {
    // 1. Take winning move if available
    for (c in 0 until ConnectFourViewConsts.COLS) {
        val r = findOpenRow(c)
        if (r < 0) continue
        board[r][c] = ConnectFourViewConsts.PLAYER_2
        val wins = findWinningFour(ConnectFourViewConsts.PLAYER_2).isNotEmpty()
        board[r][c] = ConnectFourViewConsts.EMPTY
        if (wins) return c
    }

    // 2. Block player 1's winning move
    for (c in 0 until ConnectFourViewConsts.COLS) {
        val r = findOpenRow(c)
        if (r < 0) continue
        board[r][c] = ConnectFourViewConsts.PLAYER_1
        val blocks = findWinningFour(ConnectFourViewConsts.PLAYER_1).isNotEmpty()
        board[r][c] = ConnectFourViewConsts.EMPTY
        if (blocks) return c
    }

    // 3. Prefer center column, then outward
    val order = intArrayOf(3, 2, 4, 1, 5, 0, 6)
    for (c in order) {
        if (findOpenRow(c) >= 0) return c
    }
    return -1
}
