package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import `in`.bluetext.dualcalculator.games.core.GameJuice

internal class Merge2048Renderer {
    private val matrix = Matrix()
    private val backdrop = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 1080f, 1920f,
            intArrayOf(0xFF14243A.toInt(), 0xFF0B1424.toInt(), 0xFF070B14.toInt()),
            floatArrayOf(0f, 0.48f, 1f), Shader.TileMode.CLAMP)
    }
    private val boardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAA1D2C42.toInt() }
    private val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 9f }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB9000309.toInt() }
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    private val tileRect = RectF()
    private val boardRect = RectF(108f, 512f, 972f, 1376f)
    private val digits = CharArray(12)
    private val gradients = arrayOfNulls<LinearGradient>(16)
    private var skin = ""

    init { setSkin("default") }

    fun setSkin(value: String) {
        if (skin == value) return
        skin = value
        for (i in gradients.indices) {
            val base = tileColor(1 shl (i + 1), value)
            gradients[i] = LinearGradient(0f, 0f, 0f, 1f,
                intArrayOf(light(base), base, shade(base)), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        }
    }

    fun colorFor(value: Int): Int = tileColor(value, skin)

    fun draw(
        canvas: Canvas, heading: String, score: Int, best: Int,
        board: Array<IntArray>, side: Int, pitch: Float, popScale: Array<FloatArray>,
        sourceA: IntArray, sourceB: IntArray, slideProgress: Float,
        juice: GameJuice, viewWidth: Float, viewHeight: Float
    ) {
        canvas.drawRect(0f, 0f, 1080f, 1920f, backdrop)
        canvas.save()
        canvas.translate(juice.shakeX, juice.shakeY)
        textPaint.color = 0xFFEAF4FF.toInt()
        textPaint.textSize = 68f
        canvas.drawText(heading, 540f, 270f, textPaint)
        textPaint.textSize = 27f
        textPaint.color = 0xFF7FE4D7.toInt()
        canvas.drawText("SCORE", 395f, 354f, textPaint)
        canvas.drawText("BEST", 685f, 354f, textPaint)
        textPaint.color = 0xFFE3EDF8.toInt()
        textPaint.textSize = 42f
        drawNumber(canvas, score, 395f, 408f)
        drawNumber(canvas, best, 685f, 408f)
        canvas.drawRoundRect(boardRect, 32f, 32f, boardPaint)

        for (r in 0 until side) for (c in 0 until side) {
            val value = board[r][c]
            val index = r * side + c
            val t = slideProgress.coerceIn(0f, 1f)
            val source = sourceA[index]
            val fromX = if (source >= 0 && t < 1f) source % side else c
            val fromY = if (source >= 0 && t < 1f) source / side else r
            val cx = 124f + (fromX + (c - fromX) * t + 0.5f) * pitch
            val cy = 528f + (fromY + (r - fromY) * t + 0.5f) * pitch
            if (value == 0) {
                drawTile(canvas, 0, cx, cy, pitch / 2f - 7f, 255)
                continue
            }
            val scale = if (t < 1f) 1f else popScale[r][c]
            val half = (pitch / 2f - 7f) * scale
            drawTile(canvas, value, cx, cy, half, 255)
            val other = sourceB[index]
            if (other >= 0 && t < 1f) {
                val ox = 124f + (other % side + (c - other % side) * t + 0.5f) * pitch
                val oy = 528f + (other / side + (r - other / side) * t + 0.5f) * pitch
                drawTile(canvas, value / 2, ox, oy, pitch / 2f - 7f, ((1f - t) * 255f).toInt())
            }
        }
        juice.draw(canvas, viewWidth, viewHeight)
        canvas.restore()
    }

    private fun drawTile(canvas: Canvas, value: Int, cx: Float, cy: Float, half: Float, alpha: Int) {
        val color = if (value == 0) 0xFF17263A.toInt() else colorFor(value)
        tileRect.set(cx - half, cy - half, cx + half, cy + half)
        tilePaint.alpha = alpha
        tilePaint.color = color
        tilePaint.shader = if (value == 0) null else gradients[(Integer.numberOfTrailingZeros(value) - 1).coerceIn(0, 15)]
        if (tilePaint.shader != null) {
            matrix.setScale(half * 2f, half * 2f)
            matrix.postTranslate(tileRect.left, tileRect.top)
            tilePaint.shader?.setLocalMatrix(matrix)
        }
        canvas.drawRoundRect(tileRect.left, tileRect.top + 5f, tileRect.right, tileRect.bottom + 5f, 22f, 22f, shadowPaint)
        if (value >= 512) {
            glowPaint.color = color
            glowPaint.alpha = (alpha * 0.42f).toInt()
            val inset = 4f
            canvas.drawRoundRect(tileRect.left - inset, tileRect.top - inset, tileRect.right + inset,
                tileRect.bottom + inset, 25f, 25f, glowPaint)
        }
        canvas.drawRoundRect(tileRect, 22f, 22f, tilePaint)
        edgePaint.color = if (value == 0) 0xFF394C65.toInt() else light(color)
        edgePaint.alpha = (alpha * 0.68f).toInt()
        canvas.drawRoundRect(tileRect, 22f, 22f, edgePaint)
        canvas.drawLine(tileRect.left + 17f, tileRect.top + 2f, tileRect.right - 17f, tileRect.top + 2f, sheenPaint)
        tilePaint.alpha = 255
        tilePaint.shader = null
        edgePaint.alpha = 255
        if (value > 0) {
            textPaint.color = if (value <= 4) 0xFF253143.toInt() else Color.WHITE
            textPaint.alpha = alpha
            textPaint.textSize = if (value < 100) 72f else if (value < 1000) 58f else 48f
            drawNumber(canvas, value, cx, cy + textPaint.textSize * 0.35f)
            textPaint.alpha = 255
        }
    }

    private fun drawNumber(canvas: Canvas, value: Int, x: Float, y: Float) {
        var n = value
        var start = digits.size
        do {
            digits[--start] = ('0'.code + n % 10).toChar()
            n /= 10
        } while (n > 0 && start > 0)
        canvas.drawText(digits, start, digits.size - start, x, y, textPaint)
    }

    private fun tileColor(value: Int, skin: String): Int {
        if (value == 0) return 0xFF17263A.toInt()
        return when (skin) {
            "tile_ocean" -> when (value) { 2 -> 0xFFBAE6FD.toInt(); 4 -> 0xFF7DD3FC.toInt(); 8 -> 0xFF38BDF8.toInt(); 16 -> 0xFF0EA5E9.toInt(); 32 -> 0xFF0284C7.toInt(); 64 -> 0xFF0369A1.toInt(); 128 -> 0xFF14B8A6.toInt(); 256 -> 0xFF0D9488.toInt(); else -> 0xFF0F766E.toInt() }
            "tile_sunset" -> when (value) { 2 -> 0xFFFDE68A.toInt(); 4 -> 0xFFFCD34D.toInt(); 8 -> 0xFFFBBF24.toInt(); 16 -> 0xFFFB923C.toInt(); 32 -> 0xFFF97316.toInt(); 64 -> 0xFFEA580C.toInt(); 128 -> 0xFFFB7185.toInt(); 256 -> 0xFFF43F5E.toInt(); else -> 0xFFBE123C.toInt() }
            else -> when (value) { 2 -> 0xFFEEE4DA.toInt(); 4 -> 0xFFEDE0C8.toInt(); 8 -> 0xFFF2B179.toInt(); 16 -> 0xFFF59563.toInt(); 32 -> 0xFFF67C5F.toInt(); 64 -> 0xFFF65E3B.toInt(); 128 -> 0xFFEDCF72.toInt(); 256 -> 0xFFEDCC61.toInt(); 512 -> 0xFFEDC850.toInt(); 1024 -> 0xFF0F766E.toInt(); else -> 0xFF6750A4.toInt() }
        }
    }

    private fun light(color: Int) = Color.rgb((Color.red(color) + 255) / 2,
        (Color.green(color) + 255) / 2, (Color.blue(color) + 255) / 2)

    private fun shade(color: Int) = Color.rgb(Color.red(color) / 2, Color.green(color) / 2, Color.blue(color) / 2)
}
