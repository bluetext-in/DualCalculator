package `in`.bluetext.dualcalculator.games
import android.content.Context
import `in`.bluetext.dualcalculator.games.core.BubbleStages
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.BubblePopView.*

internal fun BubblePopView.initView() {
    orientation = VERTICAL
    setBackgroundColor(Color.parseColor("#050714"))
    gravity = Gravity.CENTER_HORIZONTAL

    statusText = TextView(context).apply {
        setTextColor(Color.parseColor("#E0E7FF"))
        textSize = 15f
        gravity = Gravity.CENTER
        setPadding(16, 12, 16, 8)
        text = "Score: 0  |  Drop in: 6"
    }
    addView(
        statusText,
        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    )

    gameCanvas = BubbleCanvasView(context)
    addView(
        gameCanvas,
        LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
    )

    val btnRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(8, 8, 8, 12)
    }

    fun makeBtn(label: String, onClick: () -> Unit): Button {
        return Button(context).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1B224A"))
            setOnClickListener { onClick() }
            val lp = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(6, 0, 6, 0)
            }
            layoutParams = lp
        }
    }

    btnRow.addView(makeBtn("Swap") { gameCanvas.swapColors() })
    hintButton = makeBtn("Ad: Hint") {
        if (ctx.ads.isRewardedReady() && !gameCanvas.flying && !gameCanvas.gameOver) {
            hintButton.visibility = android.view.View.GONE
            var earned = false
            ctx.ads.showRewarded("bubble_hint", { earned = true }, {
                if (earned && gameCanvas.isAttachedToWindow) gameCanvas.showHint()
            })
        }
    }
    hintButton.visibility = android.view.View.GONE
    btnRow.addView(hintButton)
    btnRow.addView(makeBtn("Shuffle") { gameCanvas.shuffleBoard() })
    btnRow.addView(makeBtn("Pause") { session.pauseCard() })

    addView(
        btnRow,
        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    )
}

internal fun BubblePopView.playTone(tone: Int, durationMs: Int = 55) {
    ctx.audio.playMaterial(if (tone == ToneGenerator.TONE_PROP_ACK) "bubble" else "click")
}

internal fun BubblePopView.bubblecanvasview_stopLoop(view: BubbleCanvasView) = with(view) {
    running = false
    removeCallbacks(ticker)
}

internal fun BubblePopView.bubblecanvasview_restart(view: BubbleCanvasView) = with(view) {
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            grid[r][c] = -1
        }
    }
    val id = session.level.id
    moves = BubbleStages.moves(id)
    cascade.reset()
    for (c in 0 until cols) for (r in 0 until BubbleStages.depth(id, c))
        grid[r][c] = BubbleStages.color(id, r, c)
    particles.clear()
    score = 0
    shotsUntilDrop = shotsPerDrop
    flying = false
    isAiming = false
    gameOver = false
    hintTarget = null
    hintTimer = 0f
    curColor = pickAvailableColor()
    nextColor = pickAvailableColor()
    aimAngle = (-PI / 2.0).toFloat()
    updateStatus()
    invalidate()
}

internal fun BubblePopView.bubblecanvasview_swapColors(view: BubbleCanvasView) = with(view) {
    if (gameOver || flying) return@with
    val tmp = curColor
    curColor = nextColor
    nextColor = tmp
    hintTarget = null
    playTone(ToneGenerator.TONE_PROP_BEEP, 35)
    invalidate()
}

internal fun BubblePopView.bubblecanvasview_showHint(view: BubbleCanvasView) = with(view) {
    if (gameOver || flying) return@with
    var best: GridPos? = null
    var bestScore = -1
    for (r in 0 until loseRow) {
        for (c in 0 until cols) {
            if (grid[r][c] != -1) continue
            val neighbors = getNeighbors(r, c)
            val touchesFilled = r == 0 || neighbors.any { grid[it.row][it.col] != -1 }
            if (!touchesFilled) continue
            val sameCount = neighbors.count { grid[it.row][it.col] == curColor }
            val scoreVal = sameCount * 10 + (rows - r)
            if (scoreVal > bestScore) {
                bestScore = scoreVal
                best = GridPos(r, c)
            }
        }
    }
    hintTarget = best
    hintTimer = 2.5f
    if (best != null) {
        val (tx, ty) = cellCenter(best.row, best.col)
        val angle = atan2(ty - cannonY, tx - cannonX)
        aimAngle = clampAim(angle)
        playTone(ToneGenerator.TONE_PROP_ACK, 40)
    }
    invalidate()
}

internal fun BubblePopView.bubblecanvasview_shuffleBoard(view: BubbleCanvasView) = with(view) {
    if (gameOver || flying) return@with
    val occupied = mutableListOf<GridPos>()
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            if (grid[r][c] != -1) occupied.add(GridPos(r, c))
        }
    }
    if (occupied.isEmpty()) return@with
    for (pos in occupied) {
        grid[pos.row][pos.col] = Random.nextInt(palette.size)
    }
    hintTarget = null
    curColor = pickAvailableColor()
    nextColor = pickAvailableColor()
    playTone(ToneGenerator.TONE_PROP_BEEP2, 50)
    invalidate()
}

internal fun BubblePopView.bubblecanvasview_updateStatus(view: BubbleCanvasView) = with(view) {
    statusText.text = if (gameOver) {
        "Game Over  |  Score: $score"
    } else {
        "$score / ${session.level.target}  |  Shots: $moves  |  Drop: $shotsUntilDrop"
    }
}
