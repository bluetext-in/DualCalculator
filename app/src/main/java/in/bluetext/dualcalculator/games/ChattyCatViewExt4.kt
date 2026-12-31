package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ChattyCatView.*

internal fun ChattyCatView.petcanvasview_drawFishMiniGame(view: PetCanvasView, canvas: Canvas) = with(view) {
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = 42f
    for (item in fallingItems) {
        val glyph = when (item.kind) {
            0 -> "🐟"
            1 -> "🐠"
            else -> "👢"
        }
        canvas.drawText(glyph, item.x, item.y, paint)
    }

    // Basket
    paint.color = Color.parseColor("#8D6E63")
    rect.set(basketX - 54f, 505f, basketX + 54f, 550f)
    canvas.drawRoundRect(rect, 14f, 14f, paint)
    paint.color = Color.parseColor("#D7CCC8")
    paint.textSize = 20f
    canvas.drawText("BASKET", basketX, 535f, paint)
}

internal fun ChattyCatView.petcanvasview_drawParticles(view: PetCanvasView, canvas: Canvas) = with(view) {
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = 32f
    for (p in particles) {
        paint.color = p.color
        paint.alpha = (p.life.coerceIn(0f, 1f) * 255).toInt()
        canvas.drawText(p.symbol, p.x, p.y, paint)
    }
    paint.alpha = 255
}
