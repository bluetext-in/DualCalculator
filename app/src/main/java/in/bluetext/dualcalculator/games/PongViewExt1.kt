package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.PongView.*
import `in`.bluetext.dualcalculator.games.core.ProgressionService

internal fun PongView.initView() {
    orientation = VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    setBackgroundColor(Color.parseColor(PongViewConsts.BG_COLOR))
    val pad = dp(12)
    setPadding(pad, pad, pad, pad)
    androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val safe = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars() or
            androidx.core.view.WindowInsetsCompat.Type.displayCutout())
        v.setPadding(pad + safe.left, pad + safe.top, pad + safe.right, pad + safe.bottom)
        insets
    }

    scoreText = TextView(context).apply {
        text = formatScore()
        textSize = 22f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        setTextColor(Color.parseColor(PongViewConsts.NEON_CYAN))
        gravity = Gravity.CENTER
        setPadding(0, dp(4), 0, dp(2))
    }
    addView(scoreText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    statusText = TextView(context).apply {
        text = "Tap to select opponent and difficulty"
        setOnClickListener { showPicker() }
        textSize = 13f
        setTextColor(Color.parseColor(PongViewConsts.MUTED_TEXT))
        gravity = Gravity.CENTER
        setPadding(0, 0, 0, dp(8))
    }
    addView(statusText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    boardView = PongCanvasView(context)
    addView(
        boardView,
        LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
            setMargins(0, 0, 0, dp(10))
        }
    )

    val controls = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
    }

    modeButton = createStyledButton("Mode: vs AI", PongViewConsts.NEON_PINK).apply {
        setOnClickListener {
            vsAi = !vsAi
            text = if (vsAi) "Mode: vs AI" else "Mode: 2P"
            restartGame()
        }
    }
    restartButton = createStyledButton("Pause", PongViewConsts.NEON_CYAN).apply {
        setOnClickListener { showPongPause() }
    }

    controls.addView(
        modeButton,
        LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(6)
        }
    )
    controls.addView(
        restartButton,
        LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(6)
        }
    )
    addView(controls, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
}

internal fun PongView.restartGame() {
    loop.stop()
    juice.clear()
    boardView.courtArt.setSkin(
        (ctx.progression as? ProgressionService)?.selectedSkin("ball") ?: "default"
    )
    boardView.activePointers.clear()
    playerScore = 0
    opponentScore = 0
    gameOver = false
    winnerText = ""
    scoreText.text = formatScore()
    statusText.text = if (vsAi) "${rivals[rival]} · ${difficulties[difficulty]} · Tap to change" else "2P: Drag top & bottom paddles"
    boardView.resetBoard(serveTowardPlayer = true)
    loop.start()
}

internal fun PongView.formatScore(): String {
    val topLabel = if (vsAi) rivals[rival] else "P2"
    return "$topLabel $opponentScore  :  $playerScore P1"
}

internal fun PongView.handlePointScored(scoredByPlayer: Boolean) {
    juice.shake(dp(5).toFloat(), 0.18f)
    juice.hitStop(65L)
    juice.flash(if (scoredByPlayer) Color.CYAN else Color.MAGENTA, 0.42f)
    juice.burst(boardView.ballX, boardView.ballY, if (scoredByPlayer) Color.CYAN else Color.MAGENTA, 18)
    ctx.haptics.medium()
    if (scoredByPlayer) {
        playerScore++
        ctx.audio.playSfx("coin", boardView.rally)
    } else {
        opponentScore++
        ctx.audio.playSfx("hit", boardView.rally)
    }
    scoreText.text = formatScore()

    if (playerScore >= PongViewConsts.WIN_SCORE || opponentScore >= PongViewConsts.WIN_SCORE) {
        gameOver = true
        val playerWon = playerScore >= PongViewConsts.WIN_SCORE
        winnerText = when {
            playerWon -> "P1 WINS!"
            vsAi -> "AI WINS!"
            else -> "P2 WINS!"
        }
        statusText.text = if (vsAi) "$winnerText · Tap to change opponent" else "$winnerText • Score: ${playerScore * 10}"
        loop.stop()
        finishPong(playerWon)
    } else {
        boardView.resetBall(serveTowardPlayer = !scoredByPlayer)
    }
    boardView.invalidate()
}

internal fun PongView.createStyledButton(label: String, strokeHex: String): Button {
    return Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 14f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply {
            setColor(Color.parseColor(PongViewConsts.SURFACE_DARK))
            cornerRadius = dp(10).toFloat()
            setStroke(dp(1), Color.parseColor(strokeHex))
        }
        setPadding(dp(12), dp(10), dp(12), dp(10))
    }
}

internal fun PongView.dp(value: Int): Int {
    return (value * context.resources.displayMetrics.density).toInt()
}

internal fun PongView.pongcanvasview_resetBoard(view: PongCanvasView, serveTowardPlayer: Boolean) = with(view) {
    if (width <= 0 || height <= 0) return@with
    topPaddleX = (width - paddleWidth) / 2f
    bottomPaddleX = (width - paddleWidth) / 2f
    resetBall(serveTowardPlayer)
    invalidate()
}
