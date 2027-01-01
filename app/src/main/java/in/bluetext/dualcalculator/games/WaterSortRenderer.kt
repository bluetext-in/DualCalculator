package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.sin

internal class WaterSortRenderer(palette: IntArray) {
    private val colors = palette.copyOf()
    private val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 1080f, 1440f,
            intArrayOf(0xFF17263D.toInt(), 0xFF080F1D.toInt(), 0xFF040811.toInt()),
            floatArrayOf(0f, 0.56f, 1f), Shader.TileMode.CLAMP)
    }
    private val haloMatrix = Matrix()
    private val haloShader = RadialGradient(0.5f, 0.5f, 0.5f,
        intArrayOf(0x3347D7D0, 0x0047D7D0), null, Shader.TileMode.CLAMP)
    private val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = haloShader }
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x6602050B }
    private val glassMatrix = Matrix()
    private val glassShader = LinearGradient(0f, 0f, 1f, 0f,
        intArrayOf(0x557CE8F0, 0x087CE8F0, 0x337CE8F0),
        floatArrayOf(0f, 0.46f, 1f), Shader.TileMode.CLAMP)
    private val glass = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = glassShader
    }
    private val liquid = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = 0xFF9DC3D3.toInt()
    }
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x88E8FFFF.toInt()
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
    }
    private val foam = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCF5FEFF.toInt()
        strokeWidth = 3f
        strokeCap = Paint.Cap.ROUND
    }
    private val stream = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }
    private val controls = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB9162338.toInt() }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE7F6FF.toInt()
        textSize = 40f
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif-medium", 0)
    }
    private val tube = RectF()
    private val fluid = RectF()
    private val tubeX = FloatArray(12)
    private val fluidGradients = Array(palette.size) { i ->
        LinearGradient(0f, 500f, 0f, 1300f,
            intArrayOf(light(palette[i]), palette[i], shade(palette[i])),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
    }

    fun draw(
        canvas: Canvas, tubes: List<List<Int>>, selected: Int,
        from: Int, dest: Int, arc: Float, pourUnits: Int, hud: String
    ) {
        canvas.drawRect(0f, 0f, 1080f, 1440f, background)
        drawHalo(canvas, 180f, 250f, 90f)
        drawHalo(canvas, 910f, 1050f, 135f)
        canvas.drawRoundRect(52f, 48f, 1028f, 154f, 30f, 30f, controls)
        canvas.drawText(hud, 540f, 112f, text)

        val count = tubes.size
        val gap = 24f
        val width = ((1080f - gap * (count + 1)) / count).coerceAtMost(130f)
        val height = 380f
        val segmentHeight = (height - 20f) / 4f
        val startX = (1080f - (count * width + (count - 1) * gap)) / 2f
        val baseY = 1440f * 0.62f
        for (i in tubes.indices) {
            val x = startX + i * (width + gap)
            tubeX[i] = x + width * 0.5f
            val lift = if (i == selected) -36f else 0f
            val top = baseY - height + lift
            canvas.drawOval(x - 18f, baseY + lift - 12f, x + width + 18f, baseY + lift + 22f, shadow)
            tube.set(x, top, x + width, baseY + lift)
            glassMatrix.setScale(width, height)
            glassMatrix.postTranslate(x, top)
            glassShader.setLocalMatrix(glassMatrix)
            glass.shader = glassShader
            canvas.drawRoundRect(tube, 24f, 24f, glass)

            for (j in tubes[i].indices) {
                val colorIndex = paletteIndex(tubes[i][j])
                liquid.shader = fluidGradients[colorIndex]
                val sy = baseY + lift - 10f - (j + 1) * segmentHeight
                val wobble = if (i == dest) sin(arc * 18f) * (1f - arc) * 8f else 0f
                fluid.set(x + 8f, sy + 2f + wobble, x + width - 8f, sy + segmentHeight - 2f + wobble)
                canvas.drawRoundRect(fluid, 10f, 10f, liquid)
                if (j == tubes[i].lastIndex) {
                    canvas.drawLine(x + 15f, sy + wobble, x + width - 15f, sy + wobble, foam)
                }
                glass.shader = null
            }
            liquid.shader = null
            canvas.drawRoundRect(tube, 24f, 24f, glass)
            rim.color = if (i == selected) 0xFF9DFFF0.toInt() else 0xFF647D91.toInt()
            rim.strokeWidth = if (i == selected) 6f else 3f
            canvas.drawRoundRect(tube, 24f, 24f, rim)
            canvas.drawLine(x + 14f, top + 20f, x + 14f, baseY + lift - 28f, highlight)
            canvas.drawLine(x + 26f, top + 5f, x + width - 26f, top + 5f, highlight)
        }
        if (arc > 0f && from in tubes.indices && dest in tubes.indices) {
            val progress = 1f - arc
            for (unit in 0 until pourUnits) {
                val offset = unit * 0.13f
                val raw = progress - offset
                if (raw !in 0f..1f) continue
                val t = raw / (1f - offset)
                val x0 = tubeX[from]
                val x1 = tubeX[dest]
                val y0 = baseY - height - 840f * 0.12f
                val y1 = y0 + 30f
                val x = x0 + (x1 - x0) * t
                val y = y0 + (y1 - y0) * t - sin(t * PI).toFloat() * 190f
                val color = tubes[dest].lastOrNull() ?: Color.WHITE
                stream.color = color
                canvas.drawCircle(x, y, 13f - unit * 1.2f, stream)
                canvas.drawCircle(x - 3f, y - 4f, 4f, highlight)
            }
        }
    }

    private fun paletteIndex(color: Int): Int {
        for (i in colors.indices) if (colors[i] == color) return i
        return 0
    }

    private fun drawHalo(canvas: Canvas, x: Float, y: Float, radius: Float) {
        haloMatrix.setScale(radius * 2f, radius * 2f)
        haloMatrix.postTranslate(x - radius, y - radius)
        haloShader.setLocalMatrix(haloMatrix)
        canvas.drawCircle(x, y, radius, halo)
    }

    private fun light(color: Int): Int = Color.rgb(
        (Color.red(color) + 255) / 2, (Color.green(color) + 255) / 2, (Color.blue(color) + 255) / 2)

    private fun shade(color: Int): Int = Color.rgb(Color.red(color) / 2, Color.green(color) / 2, Color.blue(color) / 2)
}
