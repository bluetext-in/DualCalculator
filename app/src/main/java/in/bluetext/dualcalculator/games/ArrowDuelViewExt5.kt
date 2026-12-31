package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.ArrowDuelView.*

internal fun ArrowDuelView.duelcanvasview_onDrawImpl(view: DuelCanvasView, canvas: Canvas) = with(view) {
    val now = SystemClock.uptimeMillis()
    val dt = ((now - lastFrameMs) / 1000f).coerceIn(0f, 0.05f)
    lastFrameMs = now
    update(dt)

    val vw = width.toFloat()
    val vh = height.toFloat()
    if (vw <= 0f || vh <= 0f) return@with

    scaleFactor = min(vw / worldW, vh / worldH)
    offsetX = (vw - worldW * scaleFactor) / 2f
    offsetY = (vh - worldH * scaleFactor) / 2f

    canvas.drawColor(Color.parseColor("#0f172a"))
    canvas.save()
    canvas.translate(offsetX, offsetY)
    canvas.scale(scaleFactor, scaleFactor)
    canvas.clipRect(0f, 0f, worldW, worldH)

    drawBackground(canvas)
    drawArcher(canvas, leftArcher)
    drawArcher(canvas, rightArcher)
    if (phase == Phase.PLAYER_AIM && isDragging && leftArcher.aimPower > 0.1f) {
        drawAimPreview(canvas)
    }
    if (arrow.active) {
        drawArrow(canvas)
    }
    drawFloatingTexts(canvas)
    drawHud(canvas)

    canvas.restore()
    if (!pausedByHost) postInvalidateOnAnimation()
}
