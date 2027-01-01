package `in`.bluetext.dualcalculator.games

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader

internal class ChattyCatPaints {
    val wallDay = LinearGradient(0f, 0f, 0f, 440f, 0xFFFFE7C4.toInt(), 0xFFE7C8AC.toInt(), Shader.TileMode.CLAMP)
    val wallNight = LinearGradient(0f, 0f, 0f, 440f, 0xFF252B48.toInt(), 0xFF3A3145.toInt(), Shader.TileMode.CLAMP)
    val floorDay = LinearGradient(0f, 440f, 0f, 600f, 0xFFCFA173.toInt(), 0xFF8F6049.toInt(), Shader.TileMode.CLAMP)
    val floorNight = LinearGradient(0f, 440f, 0f, 600f, 0xFF56433F.toInt(), 0xFF302A32.toInt(), Shader.TileMode.CLAMP)
    val body = LinearGradient(218f, 288f, 380f, 486f, 0xFFFFCA7A.toInt(), 0xFFDA7137.toInt(), Shader.TileMode.CLAMP)
    val face = LinearGradient(224f, 235f, 362f, 365f, 0xFFFFD18B.toInt(), 0xFFE48743.toInt(), Shader.TileMode.CLAMP)
    val rug = LinearGradient(0f, 468f, 0f, 558f, 0xFFECA99A.toInt(), 0xFFB96369.toInt(), Shader.TileMode.CLAMP)
    val contactShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(300f, 515f, 178f, intArrayOf(0x66351D1A, 0x00351D1A), null, Shader.TileMode.CLAMP)
    }
    val shaft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, 340f, intArrayOf(0x00FFF2C6, 0x44FFF2C6, 0x00FFF2C6), null, Shader.TileMode.CLAMP)
    }
    val windowGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(485f, 110f, 78f, intArrayOf(0x66FFE7A3, 0x00FFE7A3), null, Shader.TileMode.CLAMP)
    }
}
