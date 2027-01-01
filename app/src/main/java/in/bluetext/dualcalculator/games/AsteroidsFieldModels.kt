package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import kotlin.math.PI

internal data class AsteroidShip(
    var x: Float = AsteroidsFieldViewConsts.WORLD_W / 2f,
    var y: Float = AsteroidsFieldViewConsts.WORLD_H / 2f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angle: Float = (-PI / 2.0).toFloat(),
    var shieldTimer: Float = 2f
)

internal data class AsteroidBullet(
    var x: Float = 0f, var y: Float = 0f, var vx: Float = 0f, var vy: Float = 0f,
    var life: Float = 0f, var hostile: Boolean = false, var active: Boolean = false
)

internal data class AsteroidRock(
    var x: Float = 0f, var y: Float = 0f, var vx: Float = 0f, var vy: Float = 0f,
    var r: Float = 0f, var seed: Float = 0f, var active: Boolean = false
)

internal data class AsteroidParticle(
    var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float,
    var maxLife: Float, var color: Int, var active: Boolean = false
)

internal data class AsteroidUfo(
    var x: Float = 0f, var y: Float = 0f, var vx: Float = 0f,
    var shotTimer: Float = 1f, var active: Boolean = false
)
