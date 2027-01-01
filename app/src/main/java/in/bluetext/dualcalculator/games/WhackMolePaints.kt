package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface

internal class WhackMolePaints {
    val fieldPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val soil = Paint(Paint.ANTI_ALIAS_FLAG)
    val hole = Paint(Paint.ANTI_ALIAS_FLAG)
    val holeShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAA120D0A.toInt() }
    val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 6f }
    val rimLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2f; color = 0x77FFE4B2
    }
    val brown = Paint(Paint.ANTI_ALIAS_FLAG)
    val gold = Paint(Paint.ANTI_ALIAS_FLAG)
    val goldGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFD54A }
    val furLight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x88FFF3D3.toInt() }
    val bomb = Paint(Paint.ANTI_ALIAS_FLAG)
    val fuse = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFB344.toInt(); style = Paint.Style.STROKE; strokeWidth = 4f; strokeCap = Paint.Cap.ROUND
    }
    val spark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF4B45.toInt() }
    val eye = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
    val nose = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFCA5A5.toInt() }
    val popup = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 44f
    }
    val overlay = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB4000000.toInt() }
    val overlayText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textSize = 56f
    }
    val fusePath = Path()
    private var zone = -1
    private var height = -1f

    fun configureZone(levelZone: Int, fieldHeight: Float) {
        val nextZone = levelZone.coerceIn(0, 2)
        if (zone == nextZone && height == fieldHeight) return
        zone = nextZone
        height = fieldHeight
        val colors = when (zone) {
            1 -> intArrayOf(0xFF927259.toInt(), 0xFF3A302B.toInt())
            2 -> intArrayOf(0xFF645273.toInt(), 0xFF29243C.toInt())
            else -> intArrayOf(0xFF55925A.toInt(), 0xFF173E2A.toInt())
        }
        fieldPaint.shader = LinearGradient(0f, 0f, 0f, fieldHeight, colors[0], colors[1], Shader.TileMode.CLAMP)
        soil.shader = LinearGradient(0f, fieldHeight * 0.72f, 0f, fieldHeight,
            if (zone == 2) 0xFF352C3B.toInt() else 0xFF553A2A.toInt(), 0xFF201A17.toInt(), Shader.TileMode.CLAMP)
        hole.shader = LinearGradient(0f, 0f, 0f, fieldHeight,
            if (zone == 2) 0xFF161321.toInt() else 0xFF27170F.toInt(), 0xFF100D0B.toInt(), Shader.TileMode.CLAMP)
        rim.color = if (zone == 2) 0xFF957FA0.toInt() else 0xFF8B6847.toInt()
        brown.shader = LinearGradient(0f, 0f, 0f, fieldHeight, 0xFFC88952.toInt(), 0xFF633921.toInt(), Shader.TileMode.CLAMP)
        gold.shader = LinearGradient(0f, 0f, 0f, fieldHeight, 0xFFFFE887.toInt(), 0xFFD18A1B.toInt(), Shader.TileMode.CLAMP)
        bomb.shader = LinearGradient(0f, 0f, 0f, fieldHeight, 0xFF59636D.toInt(), 0xFF171D26.toInt(), Shader.TileMode.CLAMP)
    }
}
