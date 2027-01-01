package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import org.json.JSONObject

internal data class FlappyWorld(
    val id: Int,
    val name: String,
    val skyTop: Int,
    val skyBottom: Int,
    val farHill: Int,
    val midHill: Int,
    val groundTop: Int,
    val groundStripe: Int,
    val dirt: Int,
    val pipeMain: Int,
    val pipeDark: Int,
    val pipeLight: Int,
    val hasStars: Boolean = false,
    val hasMoon: Boolean = false,
    val hasRain: Boolean = false
)

internal object FlappyWorlds {
    val ALL = listOf(
        FlappyWorld(1, "Day", 0xFF38BDF8.toInt(), 0xFFBAE6FD.toInt(), 0xFF7DD3FC.toInt(), 0xFF34D399.toInt(),
            0xFF86EFAC.toInt(), 0xFF4ADE80.toInt(), 0xFFD6A77A.toInt(), 0xFF22C55E.toInt(), 0xFF16A34A.toInt(), 0xFF4ADE80.toInt()),
        FlappyWorld(2, "Sunset", 0xFFFB7185.toInt(), 0xFFFDE68A.toInt(), 0xFFF59E0B.toInt(), 0xFF9A3412.toInt(),
            0xFF65A30D.toInt(), 0xFF4D7C0F.toInt(), 0xFF92400E.toInt(), 0xFFEA580C.toInt(), 0xFFC2410C.toInt(), 0xFFFB923C.toInt()),
        FlappyWorld(3, "Night", 0xFF0F172A.toInt(), 0xFF312E81.toInt(), 0xFF1E293B.toInt(), 0xFF0F172A.toInt(),
            0xFF15803D.toInt(), 0xFF166534.toInt(), 0xFF3F2E21.toInt(), 0xFF0D9488.toInt(), 0xFF115E59.toInt(), 0xFF2DD4BF.toInt(),
            hasStars = true, hasMoon = true),
        FlappyWorld(4, "Storm", 0xFF1F2937.toInt(), 0xFF4B5563.toInt(), 0xFF374151.toInt(), 0xFF111827.toInt(),
            0xFF3F6212.toInt(), 0xFF365314.toInt(), 0xFF44403C.toInt(), 0xFF475569.toInt(), 0xFF334155.toInt(), 0xFF64748B.toInt(),
            hasRain = true),
        FlappyWorld(5, "Space", 0xFF030712.toInt(), 0xFF2E1065.toInt(), 0xFF1E1B4B.toInt(), 0xFF3B0764.toInt(),
            0xFF4F46E5.toInt(), 0xFF6366F1.toInt(), 0xFF1E1B4B.toInt(), 0xFF9333EA.toInt(), 0xFF6B21A8.toInt(), 0xFFC084FC.toInt(),
            hasStars = true, hasMoon = true)
    )

    fun forLevel(levelId: Int): FlappyWorld = ALL[(levelId - 1).coerceIn(0, ALL.lastIndex)]

    fun medalForScore(score: Int): String? = when {
        score >= 30 -> "PLATINUM"
        score >= 20 -> "GOLD"
        score >= 12 -> "SILVER"
        score >= 5 -> "BRONZE"
        else -> null
    }

    fun applyTheme(view: FlappySkyView.FlappyCanvasView, world: FlappyWorld) = with(view) {
        skyPaint.shader = LinearGradient(0f, 0f, 0f, 1920f, world.skyTop, world.skyBottom, Shader.TileMode.CLAMP)
        groundPaint.color = world.groundTop
        groundStripePaint.color = world.groundStripe
        dirtPaint.color = world.dirt
        pipePaint.color = world.pipeMain
        pipeDarkPaint.color = world.pipeDark
        pipeLightPaint.color = world.pipeLight
        cloudPaint.color = if (world.hasStars || world.hasRain) Color.argb(120, 203, 213, 225) else Color.argb(225, 255, 255, 255)
        view.paints.applyWorld(world)
    }

    fun saveJson(view: FlappySkyView): String = JSONObject()
        .put("levelId", view.currentLevelId)
        .put("best", view.gameCanvas.bestScore)
        .toString()

    fun restoreJson(view: FlappySkyView, json: String) {
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return
        view.currentLevelId = obj.optInt("levelId", view.currentLevelId).coerceIn(1, 5)
        view.gameCanvas.bestScore = maxOf(view.gameCanvas.bestScore, obj.optInt("best", 0))
    }
}
