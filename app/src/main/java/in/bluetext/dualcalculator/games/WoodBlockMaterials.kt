package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import kotlin.math.sin

internal object WoodBlockMaterials {
    fun grainShader(context: Context): BitmapShader {
        val side = (64f * context.resources.displayMetrics.density).toInt().coerceAtLeast(64)
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawColor(0x00FFFFFF)
        for (line in 0..18) {
            val baseY = line * (side / 18f)
            paint.color = if (line % 3 == 0) 0x347A431F else 0x1E4A2817
            paint.strokeWidth = if (line % 4 == 0) 1.7f else 0.8f
            for (segment in 0..7) {
                val x1 = segment * (side / 8f)
                val x2 = x1 + side / 8f
                val wave = sin((segment + line * 0.37f) * 1.1f) * (side * 0.012f)
                canvas.drawLine(x1, baseY + wave, x2, baseY + wave, paint)
            }
        }
        for (knot in 0..1) {
            val cx = side * (0.24f + knot * 0.51f)
            val cy = side * (0.31f + knot * 0.42f)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            paint.color = 0x24623A22
            canvas.drawOval(cx - side * 0.07f, cy - side * 0.025f,
                cx + side * 0.07f, cy + side * 0.025f, paint)
            paint.style = Paint.Style.FILL
        }
        return BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.MIRROR)
    }
}
