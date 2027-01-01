package `in`.bluetext.dualcalculator.games

import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface

internal class DotsBoxesPaints {
    val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        strokeCap = Paint.Cap.ROUND
    }
    val fieldLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            18f, 130f, 570f, 690f,
            intArrayOf(0x1efff1c4, 0x08fff1c4, 0x00fff1c4), null, Shader.TileMode.CLAMP
        )
    }
    val guide = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x883b526d.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    val edgeSheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x99ffffff.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    val boxFill = Paint(Paint.ANTI_ALIAS_FLAG)
    val boxShade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000 }
    val boxRim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    val terminal = Paint(Paint.ANTI_ALIAS_FLAG)
    val terminalShine = Paint(Paint.ANTI_ALIAS_FLAG)
    val terminalShadow = Paint(Paint.ANTI_ALIAS_FLAG)
    val wave = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    val extraTurnPlate = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xe8233447.toInt() }
    val extraTurnText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xffffdf8a.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 19f
        typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    }
    val matrix = Matrix()
    val playerOne = LinearGradient(
        20f, 135f, 580f, 695f,
        intArrayOf(0xff80edff.toInt(), 0xff36bfe7.toInt(), 0xff13638c.toInt()),
        null, Shader.TileMode.CLAMP
    )
    val playerTwo = LinearGradient(
        20f, 135f, 580f, 695f,
        intArrayOf(0xffffb4ae.toInt(), 0xfffa7182.toInt(), 0xff9d3554.toInt()),
        null, Shader.TileMode.CLAMP
    )
    val hint = LinearGradient(
        20f, 135f, 580f, 695f,
        intArrayOf(0xfffff1a6.toInt(), 0xffffc94f.toInt(), 0xffd78b20.toInt()),
        null, Shader.TileMode.CLAMP
    )
    val terminalMetal = RadialGradient(
        -.3f, -.38f, 1.5f,
        intArrayOf(0xffffffff.toInt(), 0xffb8c8d7.toInt(), 0xff52677c.toInt()),
        floatArrayOf(0f, .62f, 1f), Shader.TileMode.CLAMP
    )
    val terminalGlint = RadialGradient(
        -.35f, -.42f, .72f,
        intArrayOf(0xbaffffff.toInt(), 0x40ffffff, 0x00ffffff),
        floatArrayOf(0f, .42f, 1f), Shader.TileMode.CLAMP
    )
    val terminalFalloff = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(0x55000000, 0x21000000, 0x00000000),
        floatArrayOf(0f, .58f, 1f), Shader.TileMode.CLAMP
    )
    val glassBlue = LinearGradient(
        20f, 135f, 580f, 695f,
        intArrayOf(0x7056d9f4, 0x4025a6d1, 0x3013618d), null, Shader.TileMode.CLAMP
    )
    val glassRose = LinearGradient(
        20f, 135f, 580f, 695f,
        intArrayOf(0x70ff9ca6, 0x40e65270, 0x309b3150), null, Shader.TileMode.CLAMP
    )
}
