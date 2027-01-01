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
    viewport.updateSize(w, h)
    val lw = 1080f
    val lh = 1920f
    groundHeight = max(140f, lh * 0.11f)
    birdRadius = (min(lw, lh) * 0.036f).coerceIn(32f, 48f)
    birdX = lw * 0.28f
    pipeWidth = (lw * 0.15f).coerceIn(130f, 175f)
    pipeSpacing = max(pipeWidth * 3.3f, lw * 0.56f)
    pipeSpeed = (lw * 0.38f).coerceIn(360f, 520f)
    gravity = (lh * 1.45f).coerceIn(1800f, 2900f)
    flapImpulse = -(lh * 0.44f).coerceIn(680f, 960f)
    scorePaint.textSize = 96f; titlePaint.textSize = 72f; subtitlePaint.textSize = 38f; ctaPaint.textSize = 44f
    if (clouds.size == 0) initClouds(lw.toInt(), lh.toInt())
    val world=FlappyWorlds.forLevel(activeWorldId)
    FlappyWorlds.applyTheme(this,world)
    appliedWorldId=activeWorldId
    if (state == GameState.READY) resetWorld()
}

internal fun FlappySkyView.flappycanvasview_onDrawImpl(view: FlappyCanvasView, canvas: Canvas) = with(view) {
    val w = 1080f
    val h = 1920f
    if (width <= 0 || height <= 0) return@with
    val playableH = h - groundHeight
    val world = FlappyWorlds.forLevel(activeWorldId)
    if (appliedWorldId != activeWorldId) { FlappyWorlds.applyTheme(this, world); appliedWorldId = activeWorldId }
    viewport.beginFrame(canvas, world.skyTop, world.dirt)
    canvas.save()
    canvas.translate(juice.shakeX, juice.shakeY)
    canvas.drawRect(0f, 0f, w, h, skyPaint)
    FlappyAtmosphere.drawParallax(canvas, world, w, playableH, worldScroll, timeSeconds)
    FlappyAtmosphere.drawGodRays(canvas, world, timeSeconds)

    // Drifting clouds
    var ci=0
    while (ci<clouds.size) {
        drawCloud(canvas,clouds[ci++])
    }

    // Pipes
    val alpha=renderInterpolation()
    var pi=0
    while (pi<pipes.size) {
        val pipe=pipes[pi++]
        pipe.renderX=pipe.previousX+(pipe.x-pipe.previousX)*alpha
        pipe.renderGap=pipe.previousGap+(pipe.gapTop-pipe.previousGap)*alpha
        drawPipe(canvas,pipe,playableH)
    }
    FlappyAtmosphere.drawWeather(canvas, world, w, playableH, timeSeconds)

    // Ground
    canvas.drawRect(0f, playableH, w, playableH + groundHeight * 0.28f, groundPaint)
    var sx = -groundOffset
    while (sx < w + 48f) {
        canvas.drawRect(sx, playableH, sx + 24f, playableH + groundHeight * 0.28f, groundStripePaint)
        sx += 48f
    }
    canvas.drawRect(0f, playableH + groundHeight * 0.28f, w, h, dirtPaint)
    canvas.drawRect(0f,playableH,w,playableH+32f,paints.groundSheen)

    // Bird
    renderBirdY=previousBirdY+(birdY-previousBirdY)*alpha
    drawBird(canvas)

    // Score HUD during active play
    if (state == GameState.PLAYING) {
        paints.digits.draw(canvas,score,w*.5f,h*.14f,scorePaint)
        drawFlightStatus(canvas,scorePaint)
    }

    juice.draw(canvas, w, h)
    canvas.restore()
    viewport.endFrame(canvas)

    // Overlays (legacy canvas card suppressed when shared overlay host manages them)
    if (onEndCallback == null && state == GameState.READY) {
        drawOverlayCard(canvas, w, h, "Flappy Sky", "Tap anywhere to flap", "TAP TO START")
    } else if (onEndCallback == null && state == GameState.GAME_OVER) {
        drawOverlayCard(canvas, w, h, "Game Over", "Score: $score   Best: $bestScore", "TAP TO RETRY")
    }
}
