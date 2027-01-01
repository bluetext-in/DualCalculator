package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.graphics.RectF

internal fun BrickBreakerSpecView.buildLevel(resetAll: Boolean) {
    if (resetAll) {
        score = 0; level = 1; lives = 3; hits = 0; gameOver = false
        runComplete = false; resultSubmitted = false; resultLabel = ""
        combo = 0; comboTimer = 0f; widePaddleRemaining = 2; extraLifeRemaining = 2
        widePaddleTimer = 0f; paddleW = BrickBreakerSpecViewConsts.PADDLE_W_NORMAL
        for (particle in particles) particle.active = false
        floatingTexts.clear()
        updateBoosterButtons()
    }
    bricks.clear()
    aliveBricks = 0
    val pattern = (level - 1) % 6
    for (r in 0 until BrickBreakerSpecViewConsts.ROWS) {
        val y = BrickBreakerSpecViewConsts.BRICK_OFFSET_Y + r * (BrickBreakerSpecViewConsts.BRICK_H + BrickBreakerSpecViewConsts.BRICK_GAP)
        for (c in 0 until BrickBreakerSpecViewConsts.COLS) {
            val active = when (pattern) {
                1 -> (r + c) % 2 == 0
                2 -> r == 0 || r == 4 || c == 0 || c == 7
                3 -> kotlin.math.abs(c - 3.5f) <= r + 0.5f
                4 -> (r + c) % 3 != 0
                5 -> r == 0 || r == 4 || c == 1 || c == 6
                else -> true
            }
            if (!active) continue
            val x = BrickBreakerSpecViewConsts.BRICK_OFFSET_X + c * (BrickBreakerSpecViewConsts.BRICK_W + BrickBreakerSpecViewConsts.BRICK_GAP)
            val kind = when {
                level >= 3 && (r * 3 + c + level) % 11 == 0 -> 1
                level >= 2 && (r + c + level) % 7 == 0 -> 2
                else -> 0
            }
            val hp = if (kind == 1) 3 else 1 + ((level - 1) / 8).coerceAtMost(1)
            val color = when (kind) {
                1 -> Color.rgb(185, 200, 220)
                2 -> Color.rgb(255, 91, 127)
                else -> BrickBreakerSpecViewConsts.ROW_COLORS[(r + level - 1) % BrickBreakerSpecViewConsts.ROW_COLORS.size]
            }
            val rect = RectF(x, y, x + BrickBreakerSpecViewConsts.BRICK_W, y + BrickBreakerSpecViewConsts.BRICK_H)
            bricks.add(BrickBreakerSpecView.Brick(rect, color, kind, hp))
            aliveBricks++
        }
    }
    paddleX = (BrickBreakerSpecViewConsts.FIELD_W - paddleW) / 2f
    resetBallOnPaddle()
}
