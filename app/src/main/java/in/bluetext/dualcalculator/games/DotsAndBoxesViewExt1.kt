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
import `in`.bluetext.dualcalculator.games.DotsAndBoxesView.*

internal fun DotsAndBoxesView.initView() {
    orientation = VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    setBackgroundColor(Color.parseColor("#0F172A"))
    val pad = dp(12)
    setPadding(pad, pad, pad, pad)

    // Top controls row
    val topRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    modeButton = Button(context).apply {
        text = "vs AI"
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        isAllCaps = false
        background = pillDrawable("#1E293B", "#334155")
        setPadding(dp(12), dp(6), dp(12), dp(6))
        minimumHeight = 0
        minHeight = 0
        setOnClickListener {
            vsAi = !vsAi
            text = if (vsAi) "vs AI" else "2P"
            restartGame()
        }
    }

    scoreText = TextView(context).apply {
        setTextColor(Color.parseColor("#E2E8F0"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
    }

    restartButton = Button(context).apply {
        text = "Restart"
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        isAllCaps = false
        background = pillDrawable("#334155", "#475569")
        setPadding(dp(12), dp(6), dp(12), dp(6))
        minimumHeight = 0
        minHeight = 0
        setOnClickListener { restartGame() }
    }

    topRow.addView(modeButton)
    topRow.addView(scoreText)
    topRow.addView(restartButton)
    addView(topRow)

    statusText = TextView(context).apply {
        setTextColor(Color.parseColor("#94A3B8"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
            bottomMargin = dp(8)
        }
    }
    addView(statusText)

    boardView = BoardView(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
    }
    addView(boardView)

    updateHud()
}

internal fun DotsAndBoxesView.dp(value: Int): Int =
    TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

internal fun DotsAndBoxesView.pillDrawable(fillHex: String, strokeHex: String): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(10).toFloat()
        setColor(Color.parseColor(fillHex))
        setStroke(dp(1), Color.parseColor(strokeHex))
    }

internal fun DotsAndBoxesView.playTone(tone: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(tone, durationMs)
    } catch (_: Exception) {
        // Ignore audio errors on restricted devices
    }
}

internal fun DotsAndBoxesView.restartGame() {
    handler.removeCallbacks(aiRunnable)
    for (r in 0 until dotCount) hEdges[r].fill(0)
    for (r in 0 until gridSize) {
        vEdges[r].fill(0)
        boxes[r].fill(0)
    }
    currentPlayer = 1
    gameOver = false
    p1Score = 0
    p2Score = 0
    updateHud()
    boardView.invalidate()
}

internal fun DotsAndBoxesView.updateHud() {
    val p2Label = if (vsAi) "AI" else "P2"
    scoreText.text = "P1: $p1Score  •  $p2Label: $p2Score"
    statusText.text = when {
        gameOver -> when {
            p1Score > p2Score -> "P1 wins!"
            p2Score > p1Score -> "$p2Label wins!"
            else -> "It's a draw!"
        }
        currentPlayer == 1 -> "P1's turn (Blue)"
        else -> "$p2Label's turn (Red)"
    }
}
