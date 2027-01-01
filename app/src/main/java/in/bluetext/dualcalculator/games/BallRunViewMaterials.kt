package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.graphics.RadialGradient
import android.graphics.Shader
import `in`.bluetext.dualcalculator.games.BallRunView.*

internal fun BallRunView.gamecanvasview_updateBallMaterials(view: GameCanvasView) = with(view) {
    if (shaderSkin == ballSkin && ballBodyShader != null) return@with
    shaderSkin = ballSkin
    val glow: Int
    val top: Int
    val bottom: Int
    when (ballSkin) {
        "ball_solar" -> {
            glow = 0x8CFB923C.toInt(); top = 0xFFFEF08A.toInt(); bottom = 0xFFEA580C.toInt()
        }
        "ball_void" -> {
            glow = 0x8CC084FC.toInt(); top = 0xFFE9D5FF.toInt(); bottom = 0xFF7E22CE.toInt()
        }
        else -> {
            glow = 0x8200F5FF.toInt(); top = Color.parseColor("#B2FEFA"); bottom = Color.parseColor("#00B4D8")
        }
    }
    ballGlowShader = RadialGradient(0f, 0f, BallRunViewConsts.BALL_RADIUS * 1.9f, glow, 0, Shader.TileMode.CLAMP)
    ballBodyShader = RadialGradient(
        -5f, -6f, BallRunViewConsts.BALL_RADIUS * 1.2f, top, bottom, Shader.TileMode.CLAMP
    )
}
