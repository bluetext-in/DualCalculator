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
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ArrowDuelView.*

internal fun ArrowDuelView.duelcanvasview_drawHud(view: DuelCanvasView, canvas: Canvas) = with(view) {
    // Left health bar
    drawHealthBar(canvas, 28f, 22f, 260f, 22f, leftArcher, true)
    // Right health bar
    drawHealthBar(canvas, worldW - 288f, 22f, 260f, 22f, rightArcher, false)

    if (shownOpponent != opponent) {
        shownOpponent = opponent
        opponentLabel = "OPPONENT $opponent / 10"
    }
    textPaint.color = Color.argb(190, 232, 243, 255)
    textPaint.textSize = 13f
    canvas.drawText(opponentLabel, worldW / 2f, 76f, textPaint)

    // Wind panel in center
    val wx = worldW / 2f - 78f
    canvas.drawRoundRect(wx, 18f, wx + 156f, 56f, 12f, 12f, hudBgPaint)
    textPaint.color = Color.WHITE
    textPaint.textSize = 14f
    canvas.drawText(windLabel, worldW / 2f, 42f, textPaint)

    // Round pips
    drawRoundPips(canvas, 28f, 56f, leftArcher.roundsWon, leftArcher.color, true)
    drawRoundPips(canvas, worldW - 28f, 56f, rightArcher.roundsWon, rightArcher.color, false)

    // Status / banners
    if (phase == Phase.PLAYER_AIM && !isDragging) {
        textPaint.color = Color.argb(220, 255, 255, 255)
        textPaint.textSize = 16f
        canvas.drawText("Drag back anywhere to aim & release to shoot", worldW / 2f, worldH - 22f, textPaint)
    } else if (phase == Phase.ROUND_OVER || phase == Phase.MATCH_OVER) {
        canvas.drawRoundRect(worldW / 2f - 210f, worldH / 2f - 44f, worldW / 2f + 210f, worldH / 2f + 44f, 16f, 16f, hudBgPaint)
        textPaint.color = Color.WHITE
        textPaint.textSize = 26f
        canvas.drawText(roundBanner, worldW / 2f, worldH / 2f + 9f, textPaint)
        textPaint.textSize = 15f
        canvas.drawText(resultLabel, worldW / 2f, worldH / 2f + 33f, textPaint)
    }
}

internal fun ArrowDuelView.duelcanvasview_drawHealthBar(view: DuelCanvasView, canvas: Canvas, x: Float, y: Float, w: Float, h: Float, a: DuelArcher, alignLeft: Boolean) = with(view) {
    canvas.drawRoundRect(x, y, x + w, y + h, 10f, 10f, hudBgPaint)
    val pct = (a.hp / 100f).coerceIn(0f, 1f)
    val fw = (w - 6f) * pct
    fillPaint.color = a.color
    if (alignLeft) {
        canvas.drawRoundRect(x + 3f, y + 3f, x + 3f + fw, y + h - 3f, 8f, 8f, fillPaint)
    } else {
        canvas.drawRoundRect(x + w - 3f - fw, y + 3f, x + w - 3f, y + h - 3f, 8f, 8f, fillPaint)
    }
    textPaint.color = Color.WHITE
    textPaint.textSize = 13f
    if (alignLeft && shownLeftHp != a.hp) { shownLeftHp = a.hp; leftHpLabel = "YOU  ${a.hp}" }
    if (!alignLeft && shownRightHp != a.hp) { shownRightHp = a.hp; rightHpLabel = "${a.hp}  CPU" }
    val label = if (alignLeft) leftHpLabel else rightHpLabel
    canvas.drawText(label, x + w / 2f, y + 16f, textPaint)
}

internal fun ArrowDuelView.duelcanvasview_drawRoundPips(view: DuelCanvasView, canvas: Canvas, startX: Float, y: Float, won: Int, color: Int, alignLeft: Boolean) = with(view) {
    for (i in 0 until 2) {
        val cx = if (alignLeft) startX + 12f + i * 24f else startX - 12f - i * 24f
        fillPaint.color = if (i < won) color else Color.argb(120, 255, 255, 255)
        canvas.drawCircle(cx, y, 7f, fillPaint)
        strokePaint.color = Color.argb(180, 15, 23, 42)
        strokePaint.strokeWidth = 2f
        canvas.drawCircle(cx, y, 7f, strokePaint)
    }
}
