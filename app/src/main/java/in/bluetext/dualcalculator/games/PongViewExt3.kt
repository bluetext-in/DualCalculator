package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.PongView.*

internal fun PongView.pongcanvasview_onSizeChangedImpl(view: PongCanvasView, w: Int, h: Int, oldw: Int, oldh: Int) = with(view) {
    if (w <= 0 || h <= 0) return@with
    paddleWidth = max(dp(72).toFloat(), w * 0.24f)
    paddleHeight = dp(12).toFloat()
    paddleMargin = dp(22).toFloat()
    ballRadius = dp(9).toFloat()
    baseSpeed = max(dp(5).toFloat(), h * 0.0115f)
    maxSpeed = baseSpeed * 2.25f

    if (!initialized) {
        initialized = true
        resetBoard(serveTowardPlayer = true)
    } else {
        topPaddleX = topPaddleX.coerceIn(0f, w - paddleWidth)
        bottomPaddleX = bottomPaddleX.coerceIn(0f, w - paddleWidth)
        ballX = ballX.coerceIn(ballRadius, w - ballRadius)
        ballY = ballY.coerceIn(ballRadius, h - ballRadius)
    }
}

internal fun PongView.pongcanvasview_onDrawImpl(view: PongCanvasView, canvas: Canvas) = with(view) {
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return@with

    canvas.drawRect(0f, 0f, w, h, bgPaint)
    canvas.drawRect(1f, 1f, w - 1f, h - 1f, borderPaint)
    canvas.drawLine(0f, h / 2f, w, h / 2f, centerLinePaint)

    updatePaddleRects()
    val corner = dp(6).toFloat()
    canvas.drawRoundRect(topPaddleRect, corner, corner, opponentPaddlePaint)
    canvas.drawRoundRect(bottomPaddleRect, corner, corner, playerPaddlePaint)

    canvas.drawCircle(ballX, ballY, ballRadius * 1.6f, ballGlowPaint)
    canvas.drawCircle(ballX, ballY, ballRadius, ballPaint)

    if (gameOver && winnerText.isNotEmpty()) {
        canvas.drawText(winnerText, w / 2f, h / 2f, overlayTextPaint)
    }
}
