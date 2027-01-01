package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface

internal class ArrowDuelPaints {
    val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#fff2a8") }
    val sunGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 255, 240, 150) }
    val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 255, 255, 255) }
    val hillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7bc49d") }
    val groundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#47a447") }
    val grassTopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#66c455"); style = Paint.Style.STROKE; strokeWidth = 6f
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
    }
    val aimDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(210, 255, 255, 255); style = Paint.Style.FILL
    }
    val dragLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(180, 255, 255, 255); strokeWidth = 2.5f; style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
    }
    val hudBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(175, 15, 23, 42) }
    val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(42, 223, 242, 255) }
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 126, 230, 255); style = Paint.Style.STROKE }
    val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(110, 255, 255, 255) }
    val windPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(115, 225, 248, 255); strokeWidth = 1.5f }
}
