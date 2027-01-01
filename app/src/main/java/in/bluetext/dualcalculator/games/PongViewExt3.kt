package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import `in`.bluetext.dualcalculator.games.core.GameViewport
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
    viewport = GameViewport(w.toFloat(), h.toFloat()).apply { updateSize(w, h) }
    paddleWidth = max(dp(72).toFloat(), w * 0.24f).coerceAtMost(w * 0.45f)
    paddleHeight = dp(12).toFloat().coerceAtMost(h * 0.05f)
    paddleMargin = dp(22).toFloat().coerceAtMost(h * 0.08f)
    ballRadius = dp(9).toFloat().coerceAtMost(minOf(w, h) * 0.035f)
    val previousSpeed = baseSpeed
    baseSpeed = max(dp(300).toFloat(), h * 0.69f).coerceAtMost(h * 1.2f)
    maxSpeed = baseSpeed * 2.25f

    if (!initialized) {
        initialized = true
        resetBoard(serveTowardPlayer = true)
    } else {
        val ratio = baseSpeed / previousSpeed
        currentSpeed *= ratio
        ballVx *= ratio
        ballVy *= ratio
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

    viewport.beginFrame(canvas, bgPaint.color, bgPaint.color)
    canvas.translate(juice.shakeX, juice.shakeY)
    courtArt.drawCourt(canvas, w, h)
    canvas.drawRect(1f, 1f, w - 1f, h - 1f, borderPaint)
    canvas.drawLine(0f, h / 2f, w, h / 2f, centerLinePaint)

    updatePaddleRects()
    val corner = dp(6).toFloat()
    canvas.save()
    canvas.scale(1f + topSquash, 1f - topSquash, topPaddleRect.centerX(), topPaddleRect.centerY())
    canvas.drawRoundRect(topPaddleRect, corner, corner, opponentPaddlePaint)
    courtArt.drawPaddle(canvas, topPaddleRect, false, corner)
    canvas.restore()
    canvas.save()
    canvas.scale(1f + bottomSquash, 1f - bottomSquash, bottomPaddleRect.centerX(), bottomPaddleRect.centerY())
    canvas.drawRoundRect(bottomPaddleRect, corner, corner, playerPaddlePaint)
    courtArt.drawPaddle(canvas, bottomPaddleRect, true, corner)
    canvas.restore()
    for (i in trailX.indices) {
        val index = (trailHead + i) % trailX.size
        counter.alpha = 12 + i * 12
        canvas.drawCircle(trailX[index], trailY[index], ballRadius * (i + 1) / trailX.size, counter)
    }
    counter.alpha = 255
    var n = rally
    var start = digits.size
    do {
        digits[--start] = '0' + n % 10
        n /= 10
    } while (n > 0)
    canvas.drawText("Rally ", corner, h / 2 - corner, counter)
    canvas.drawText(digits, start, digits.size - start, corner + counter.measureText("Rally "), h / 2 - corner, counter)

    courtArt.drawBall(canvas, ballX, ballY, ballRadius)
    counter.textSize = dp(12).toFloat()
    canvas.drawText("BEST ", w - corner - counter.measureText("BEST 000"), h / 2 - corner, counter)
    var best = bestRally
    var bestStart = digits.size
    do {
        digits[--bestStart] = '0' + best % 10
        best /= 10
    } while (best > 0)
    canvas.drawText(digits, bestStart, digits.size - bestStart,
        w - corner - counter.measureText("000"), h / 2 - corner, counter)
    counter.textSize = dp(16).toFloat()

    if (gameOver && winnerText.isNotEmpty()) {
        canvas.drawText(winnerText, w / 2f, h / 2f, overlayTextPaint)
    }
    juice.draw(canvas, w, h)
    viewport.endFrame(canvas)
}
