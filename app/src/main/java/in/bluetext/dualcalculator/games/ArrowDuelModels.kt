package `in`.bluetext.dualcalculator.games

import android.graphics.Color

internal data class DuelCloud(var x: Float, val y: Float, val scale: Float, val speed: Float)

internal data class DuelArrow(
    var x: Float = 0f, var y: Float = 0f, var vx: Float = 0f, var vy: Float = 0f,
    var active: Boolean = false, var ownerLeft: Boolean = true,
    val trailX: FloatArray = FloatArray(18), val trailY: FloatArray = FloatArray(18),
    var trailCount: Int = 0, var trailNext: Int = 0
)

internal data class DuelFloatingText(
    val text: String, var x: Float, var y: Float, val color: Int, var life: Float, val maxLife: Float
)

internal data class DuelArcher(
    val isLeft: Boolean, var x: Float, var groundY: Float, var hp: Int = 100,
    var roundsWon: Int = 0, var aimAngle: Float = 0f, var aimPower: Float = 0f, var hitFlash: Float = 0f
) {
    val color: Int = if (isLeft) Color.rgb(47, 123, 255) else Color.rgb(255, 77, 109)
    val bowX: Float get() = x + if (isLeft) 14f else -14f
    val bowY: Float get() = groundY - 42f
    val headY: Float get() = groundY - 62f
    val headRadius: Float get() = 11f
}
