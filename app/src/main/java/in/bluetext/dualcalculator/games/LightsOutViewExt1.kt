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
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.LightsOutView.*

internal fun LightsOutView.initView() {
    orientation = VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    setBackgroundColor(Color.parseColor("#0B1020"))
    val pad = dp(16)
    setPadding(pad, pad, pad, pad)

    toneGenerator = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: RuntimeException) {
        null
    }

    val hudRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        }
    }

    levelText = createHudText("Level 1", Color.parseColor("#5EF2FF"))
    movesText = createHudText("Moves 0", Color.parseColor("#FFCA58")).apply {
        gravity = Gravity.END
    }

    hudRow.addView(levelText, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    hudRow.addView(movesText, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    addView(hudRow)

    statusText = TextView(context).apply {
        text = "Turn off all lights"
        textSize = 14f
        setTextColor(Color.parseColor("#A7B6D6"))
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(12)
        }
    }
    addView(statusText)

    boardView = LightsOutBoardView(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
            bottomMargin = dp(12)
        }
    }
    addView(boardView)

    val buttonRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    restartButton = createActionButton("Restart", "#1E2942", "#E2ECFF").apply {
        setOnClickListener { generateLevel(level) }
    }
    nextLevelButton = createActionButton("Hint", "#0EA5B7", "#06131A").apply {
        setOnClickListener { this@initView.hint = remaining.countTrailingZeroBits(); boardView.invalidate() }
    }

    buttonRow.addView(
        restartButton,
        LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(8) }
    )
    buttonRow.addView(
        nextLevelButton,
        LayoutParams(0, dp(46), 1f).apply { marginStart = dp(8) }
    )
    addView(buttonRow)

    buttonRow.addView(createActionButton("Pause", "#1E2942", "#E2ECFF").apply {
        setOnClickListener { session.pauseCard() }
    }, LayoutParams(0, dp(46), 1f))
}

internal fun LightsOutView.createHudText(label: String, color: Int): TextView =
    TextView(context).apply {
        text = label
        textSize = 18f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(color)
    }

internal fun LightsOutView.createActionButton(label: String, bgHex: String, textHex: String): Button =
    Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.parseColor(textHex))
        background = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.parseColor(bgHex))
        }
    }

internal fun LightsOutView.generateLevel(targetLevel: Int) {
    level = targetLevel
    moves = 0
    levelSolved = false

    for (r in 0 until gridSize) {
        for (c in 0 until gridSize) {
            board[r][c] = false
        }
    }

    remaining = 0L; hint = -1; ripple = -1
    val rng = Random(targetLevel)
    val scrambleMoves = session.level.target
    repeat(scrambleMoves) {
        val r = rng.nextInt(gridSize)
        val c = rng.nextInt(gridSize)
        toggleCross(board, r, c)
        remaining = remaining xor (1L shl (r * gridSize + c))
    }

    // Ensure at least one tile is lit.
    if (isAllOff(board)) {
        toggleCross(board, gridSize / 2, gridSize / 2)
        remaining = 1L shl (gridSize / 2 * gridSize + gridSize / 2)
    }

    for (r in 0 until gridSize) {
        System.arraycopy(board[r], 0, initialBoard[r], 0, gridSize)
    }

    updateHud()
    boardView.invalidate()
}

internal fun LightsOutView.restartLevel() {
    moves = 0
    levelSolved = false
    for (r in 0 until gridSize) {
        System.arraycopy(initialBoard[r], 0, board[r], 0, gridSize)
    }
    playTone(ToneGenerator.TONE_PROP_ACK, 70)
    updateHud()
    boardView.invalidate()
}

internal fun LightsOutView.nextLevel() {
    playTone(ToneGenerator.TONE_PROP_BEEP2, 90)
    generateLevel(level + 1)
}

internal fun LightsOutView.toggleCross(target: Array<BooleanArray>, row: Int, col: Int) {
    val deltas = arrayOf(
        intArrayOf(0, 0),
        intArrayOf(-1, 0),
        intArrayOf(1, 0),
        intArrayOf(0, -1),
        intArrayOf(0, 1)
    )
    for (d in deltas) {
        val nr = row + d[0]
        val nc = col + d[1]
        if (nr in 0 until gridSize && nc in 0 until gridSize) {
            target[nr][nc] = !target[nr][nc]
        }
    }
}
