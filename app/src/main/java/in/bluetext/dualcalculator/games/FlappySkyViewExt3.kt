package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.FlappySkyView.*

internal fun FlappySkyView.flappycanvasview_onSizeChangedImpl(view: FlappyCanvasView, w: Int, h: Int, oldw: Int, oldh: Int) = with(view) {
    if (w <= 0 || h <= 0) return@with

    skyPaint.shader = LinearGradient(
        0f, 0f, 0f, h.toFloat(),
        Color.parseColor("#38BDF8"),
        Color.parseColor("#BAE6FD"),
        Shader.TileMode.CLAMP
    )

    groundHeight = max(56f, h * 0.11f)
    birdRadius = (min(w, h) * 0.036f).coerceIn(18f, 34f)
    birdX = w * 0.28f
    pipeWidth = (w * 0.16f).coerceIn(76f, 130f)
    pipeSpacing = max(pipeWidth * 3.3f, w * 0.56f)
    pipeSpeed = (w * 0.38f).coerceIn(220f, 460f)
    gravity = (h * 1.45f).coerceIn(1100f, 2200f)
    flapImpulse = -(h * 0.52f).coerceIn(380f, 760f)

    scorePaint.textSize = (min(w, h) * 0.09f).coerceIn(40f, 84f)
    titlePaint.textSize = (min(w, h) * 0.068f).coerceIn(30f, 60f)
    subtitlePaint.textSize = (min(w, h) * 0.036f).coerceIn(18f, 34f)
    ctaPaint.textSize = (min(w, h) * 0.042f).coerceIn(22f, 40f)

    if (clouds.isEmpty()) {
        initClouds(w, h)
    }
    if (state == GameState.READY) {
        resetWorld()
    }
}

internal fun FlappySkyView.flappycanvasview_onDrawImpl(view: FlappyCanvasView, canvas: Canvas) = with(view) {
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return@with

    val playableH = h - groundHeight

    // Sky gradient
    canvas.save()
    canvas.translate(juice.shakeX, juice.shakeY)
    canvas.drawRect(0f, 0f, w, h, skyPaint)

    // Drifting clouds
    for (cloud in clouds) {
        drawCloud(canvas, cloud)
    }

    // Pipes
    for (pipe in pipes) {
        drawPipe(canvas, pipe, playableH)
    }

    // Ground
    canvas.drawRect(0f, playableH, w, playableH + groundHeight * 0.28f, groundPaint)
    var sx = -groundOffset
    while (sx < w + 48f) {
        canvas.drawRect(sx, playableH, sx + 24f, playableH + groundHeight * 0.28f, groundStripePaint)
        sx += 48f
    }
    canvas.drawRect(0f, playableH + groundHeight * 0.28f, w, h, dirtPaint)

    // Bird
    drawBird(canvas)

    // Score HUD during active play
    if (state == GameState.PLAYING) {
        canvas.drawText(score.toString(), w * 0.5f, h * 0.14f, scorePaint)
    }

    juice.draw(canvas, w, h)
    canvas.restore()

    // Overlays (legacy canvas card suppressed when shared overlay host manages them)
    if (onEndCallback == null && state == GameState.READY) {
        drawOverlayCard(canvas, w, h, "Flappy Sky", "Tap anywhere to flap", "TAP TO START")
    } else if (onEndCallback == null && state == GameState.GAME_OVER) {
        drawOverlayCard(canvas, w, h, "Game Over", "Score: $score   Best: $bestScore", "TAP TO RETRY")
    }
}
