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

internal fun ChattyCatView.petcanvasview_drawRoom(view: PetCanvasView, canvas: Canvas) = with(view) {
    // Wall
    paint.shader = null
    paint.color = if (sleeping) Color.parseColor("#2B314A") else Color.parseColor("#FCEBD2")
    canvas.drawRect(0f, 0f, 600f, 440f, paint)

    // Floor
    paint.color = if (sleeping) Color.parseColor("#4A3933") else Color.parseColor("#C99A6B")
    canvas.drawRect(0f, 440f, 600f, 600f, paint)

    // Window
    val winRect = RectF(370f, 60f, 540f, 220f)
    paint.shader = LinearGradient(
        370f, 60f, 370f, 220f,
        if (sleeping) Color.parseColor("#11172E") else Color.parseColor("#81D4FA"),
        if (sleeping) Color.parseColor("#25315E") else Color.parseColor("#E1F5FE"),
        Shader.TileMode.CLAMP
    )
    canvas.drawRoundRect(winRect, 14f, 14f, paint)
    paint.shader = null

    // Sun or Moon
    paint.color = if (sleeping) Color.parseColor("#FFF59D") else Color.parseColor("#FFD54F")
    canvas.drawCircle(485f, 110f, 24f, paint)

    // Window frame
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 8f
    paint.color = Color.parseColor("#8D6E63")
    canvas.drawRoundRect(winRect, 14f, 14f, paint)
    canvas.drawLine(455f, 60f, 455f, 220f, paint)
    canvas.drawLine(370f, 140f, 540f, 140f, paint)
    paint.style = Paint.Style.FILL

    // Cozy rug
    paint.color = if (sleeping) Color.parseColor("#5C4050") else Color.parseColor("#E89B8C")
    rect.set(130f, 468f, 470f, 558f)
    canvas.drawOval(rect, paint)
}

internal fun ChattyCatView.petcanvasview_drawPip(view: PetCanvasView, canvas: Canvas) = with(view) {
    val breath = sin(animTime * if (sleeping) 1.6 else 3.0).toFloat() * 5f
    val tailWag = sin(animTime * if (purrTimer > 0f) 6.5 else 3.2).toFloat() * 26f
    val earTwitch = if (sin(animTime * 2.1) > 0.92) 7f else 0f

    // Animated Tail
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 22f
    paint.strokeCap = Paint.Cap.ROUND
    paint.color = Color.parseColor("#E8863A")
    path.reset()
    path.moveTo(355f, 445f)
    path.cubicTo(430f, 430f + tailWag * 0.4f, 450f + tailWag, 350f, 415f + tailWag, 315f)
    canvas.drawPath(path, paint)
    paint.style = Paint.Style.FILL

    // Body
    paint.color = Color.parseColor("#F4A259")
    rect.set(220f, 350f - breath, 380f, 495f)
    canvas.drawOval(rect, paint)

    // Belly patch
    paint.color = Color.parseColor("#FFE0B2")
    rect.set(255f, 385f - breath, 345f, 480f)
    canvas.drawOval(rect, paint)

    // Paws
    paint.color = Color.parseColor("#F4A259")
    canvas.drawOval(RectF(238f, 472f, 286f, 502f), paint)
    canvas.drawOval(RectF(314f, 472f, 362f, 502f), paint)

    // Head
    val headY = 295f - breath
    paint.color = Color.parseColor("#F4A259")
    canvas.drawCircle(300f, headY, 82f, paint)

    // Left Ear
    path.reset()
    path.moveTo(232f, headY - 35f)
    path.lineTo(222f, headY - 108f + earTwitch)
    path.lineTo(278f, headY - 68f)
    path.close()
    canvas.drawPath(path, paint)

    // Right Ear
    path.reset()
    path.moveTo(368f, headY - 35f)
    path.lineTo(378f, headY - 108f)
    path.lineTo(322f, headY - 68f)
    path.close()
    canvas.drawPath(path, paint)

    // Inner Ears
    paint.color = Color.parseColor("#F8BBD0")
    path.reset()
    path.moveTo(240f, headY - 46f)
    path.lineTo(234f, headY - 90f + earTwitch)
    path.lineTo(268f, headY - 66f)
    path.close()
    canvas.drawPath(path, paint)

    path.reset()
    path.moveTo(360f, headY - 46f)
    path.lineTo(366f, headY - 90f)
    path.lineTo(332f, headY - 66f)
    path.close()
    canvas.drawPath(path, paint)

    // Eyes
    paint.color = Color.parseColor("#3E2723")
    if (isBlinking || sleeping) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(258f, headY - 5f, 282f, headY - 5f, paint)
        canvas.drawLine(318f, headY - 5f, 342f, headY - 5f, paint)
        paint.style = Paint.Style.FILL
    } else {
        canvas.drawCircle(270f, headY - 8f, 11f, paint)
        canvas.drawCircle(330f, headY - 8f, 11f, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(274f, headY - 12f, 4f, paint)
        canvas.drawCircle(334f, headY - 12f, 4f, paint)
    }

    // Nose & mouth
    paint.color = Color.parseColor("#F06292")
    path.reset()
    path.moveTo(293f, headY + 12f)
    path.lineTo(307f, headY + 12f)
    path.lineTo(300f, headY + 21f)
    path.close()
    canvas.drawPath(path, paint)

    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 4f
    paint.color = Color.parseColor("#5D4037")
    canvas.drawArc(RectF(286f, headY + 15f, 300f, headY + 30f), 0f, 180f, false, paint)
    canvas.drawArc(RectF(300f, headY + 15f, 314f, headY + 30f), 0f, 180f, false, paint)

    // Whiskers
    canvas.drawLine(215f, headY + 6f, 252f, headY + 14f, paint)
    canvas.drawLine(212f, headY + 22f, 252f, headY + 22f, paint)
    canvas.drawLine(348f, headY + 14f, 385f, headY + 6f, paint)
    canvas.drawLine(348f, headY + 22f, 388f, headY + 22f, paint)
    paint.style = Paint.Style.FILL

    if (style != 0) {
        paint.color = when (style) { 1 -> 0xFF00695C.toInt(); 2 -> 0xFF6A1B9A.toInt(); else -> 0xFFB71C1C.toInt() }
        canvas.drawRoundRect(250f, headY + 74f, 350f, headY + 85f, 5f, 5f, paint)
        canvas.drawRoundRect(237f, headY - 79f, 363f, headY - 67f, 6f, 6f, paint)
        canvas.drawRoundRect(258f, headY - 94f - style * 8f, 342f, headY - 75f, 10f, 10f, paint)
        paint.color = Color.YELLOW
        canvas.drawCircle(300f, headY + 86f, 9f, paint)
    }
    // Purr indicator
    if (purrTimer > 0f && !sleeping) {
        paint.color = Color.parseColor("#D81B60")
        paint.textSize = 26f
        paint.textAlign = Paint.Align.CENTER
        val jitter = (sin(animTime * 20.0) * 3.0).toFloat()
        canvas.drawText("purr~", 300f + jitter, headY - 122f, paint)
    } else if (sleeping) {
        paint.color = Color.parseColor("#FFF59D")
        paint.textSize = 30f
        paint.textAlign = Paint.Align.CENTER
        val floatY = (sin(animTime * 2.0 * PI / 2.5) * 6.0).toFloat()
        canvas.drawText("Zzz", 380f, headY - 105f + floatY, paint)
    }
}
