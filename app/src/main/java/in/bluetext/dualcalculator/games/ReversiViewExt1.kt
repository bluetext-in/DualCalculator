package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.min
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ReversiView.*

internal fun ReversiView.initView() {
    orientation = VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    setBackgroundColor(Color.parseColor("#0F172A"))
    val pad = dp(12)
    setPadding(pad, pad, pad, pad)

    toneGenerator = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    }.getOrNull()

    statusText = TextView(context).apply {
        textSize = 16f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        setPadding(0, dp(4), 0, dp(4))
    }
    addView(statusText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    scoreText = TextView(context).apply {
        textSize = 14f
        setTextColor(Color.parseColor("#CBD5E1"))
        gravity = Gravity.CENTER
        setPadding(0, 0, 0, dp(8))
    }
    addView(scoreText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    boardView = BoardView(context)
    val boardParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
        bottomMargin = dp(10)
    }
    addView(boardView, boardParams)

    val controls = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
    }

    modeButton = Button(context).apply {
        text = "vs AI"
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.parseColor("#1E293B"))
        setOnClickListener {
            vsAi = !vsAi
            text = if (vsAi) "vs AI" else "2P"
            restartGame()
        }
    }
    restartButton = Button(context).apply {
        text = "Restart"
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.parseColor("#166534"))
        setOnClickListener { restartGame() }
    }

    controls.addView(modeButton, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
        marginEnd = dp(6)
    })
    controls.addView(restartButton, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
        marginStart = dp(6)
    })
    addView(controls, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    restartGame()
}

internal fun ReversiView.restartGame() {
    handler.removeCallbacksAndMessages(null)
    aiThinking = false
    gameOver = false
    currentPlayer = ReversiViewConsts.BLACK
    for (r in 0 until ReversiViewConsts.SIZE) {
        for (c in 0 until ReversiViewConsts.SIZE) {
            board[r][c] = ReversiViewConsts.EMPTY
        }
    }
    board[3][3] = ReversiViewConsts.WHITE
    board[3][4] = ReversiViewConsts.BLACK
    board[4][3] = ReversiViewConsts.BLACK
    board[4][4] = ReversiViewConsts.WHITE

    updateUi()
    boardView.invalidate()
}

internal fun ReversiView.countDiscs(player: Int): Int {
    var count = 0
    for (r in 0 until ReversiViewConsts.SIZE) {
        for (c in 0 until ReversiViewConsts.SIZE) {
            if (board[r][c] == player) count++
        }
    }
    return count
}

internal fun ReversiView.getFlips(r: Int, c: Int, player: Int): List<Pair<Int, Int>> {
    if (r !in 0 until ReversiViewConsts.SIZE || c !in 0 until ReversiViewConsts.SIZE || board[r][c] != ReversiViewConsts.EMPTY) {
        return emptyList()
    }
    val opp = opponent(player)
    val flips = mutableListOf<Pair<Int, Int>>()
    for (dir in ReversiViewConsts.DIRECTIONS) {
        val dr = dir[0]
        val dc = dir[1]
        var nr = r + dr
        var nc = c + dc
        val line = mutableListOf<Pair<Int, Int>>()
        while (nr in 0 until ReversiViewConsts.SIZE && nc in 0 until ReversiViewConsts.SIZE && board[nr][nc] == opp) {
            line.add(nr to nc)
            nr += dr
            nc += dc
        }
        if (line.isNotEmpty() && nr in 0 until ReversiViewConsts.SIZE && nc in 0 until ReversiViewConsts.SIZE && board[nr][nc] == player) {
            flips.addAll(line)
        }
    }
    return flips
}

internal fun ReversiView.getValidMoves(player: Int): Map<Pair<Int, Int>, List<Pair<Int, Int>>> {
    val moves = mutableMapOf<Pair<Int, Int>, List<Pair<Int, Int>>>()
    for (r in 0 until ReversiViewConsts.SIZE) {
        for (c in 0 until ReversiViewConsts.SIZE) {
            val flips = getFlips(r, c, player)
            if (flips.isNotEmpty()) {
                moves[r to c] = flips
            }
        }
    }
    return moves
}

internal fun ReversiView.makeMove(r: Int, c: Int): Boolean {
    val flips = getFlips(r, c, currentPlayer)
    if (flips.isEmpty()) return false

    board[r][c] = currentPlayer
    for ((fr, fc) in flips) {
        board[fr][fc] = currentPlayer
    }
    playTone(if (currentPlayer == ReversiViewConsts.BLACK) ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_PROP_ACK, 55)

    val next = opponent(currentPlayer)
    val nextMoves = getValidMoves(next)
    if (nextMoves.isNotEmpty()) {
        currentPlayer = next
        updateUi()
    } else {
        val currentMoves = getValidMoves(currentPlayer)
        if (currentMoves.isNotEmpty()) {
            val skipped = if (next == ReversiViewConsts.BLACK) "Black" else "White"
            updateUi("$skipped has no moves — passed")
        } else {
            finishGame()
        }
    }

    boardView.invalidate()
    maybeTriggerAi()
    return true
}
