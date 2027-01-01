package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.TowerStackerView.*
import `in`.bluetext.dualcalculator.games.core.*
import kotlin.math.pow

internal fun TowerStackerView.stackercanvas_dropActiveBlock(view: StackerCanvas) = with(view) {
    val active = activeBlock ?: return@with
    val prev = blocks.last()
    val diff = active.left - prev.left

    if (abs(diff) <= perfectTolerance) {
        combo++
        val bonus = 10 + combo * 5
        score += bonus
        val widen = if (combo >= 3) 14f else 0f
        val maxW = 1080f * 0.56f
        val newW = min(maxW, prev.width + widen)
        val cxPrev = (prev.left + prev.right) * 0.5f
        active.left = cxPrev - newW * 0.5f
        active.right = cxPrev + newW * 0.5f
        active.popScale = 1f
        blocks.add(active)
        val y = blockScreenY(active.level)
        popRings.add(PopRing(cx = cxPrev, cy = y + blockHeight / 2f, halfWidth = active.width / 2f))
        juice.shake(3f, 0.14f)
        juice.hitStop(42L)
        feedbackText = if (combo >= 3) "PERFECT x$combo! +WIDE" else if (combo > 1) "PERFECT x$combo!" else "PERFECT!"
        feedbackAlpha = 1f
        updateScoreText("+$bonus")
        juice.popup(feedbackText, (active.left + active.right) / 2f, y - 20f, 0xFFFDE047.toInt())
        juice.spawn((active.left + active.right) / 2f, y, active.colorTop, 14, if (combo >= 3) ParticleKind.CONFETTI else ParticleKind.SPARK)
        if (combo >= 5) AchievementRegistry.recordEvent(context.getSharedPreferences(ProgressionService.PREFS_NAME, Context.MODE_PRIVATE), "tower_perfect5")
        val noteHz = 261.63 * (2.0.pow(combo.coerceAtMost(12) / 12.0))
        gameContext?.audio?.playMaterial(materialName())
        gameContext?.audio?.playSfx("combo", combo)
        if (gameContext?.audio != null) {
            gameContext.audio.playNote(noteHz, 0.22)
            gameContext.audio.playNote(noteHz * 1.25, 0.18)
            gameContext.audio.playNote(noteHz * 1.5, 0.16)
        } else {
            playTone(ToneGenerator.TONE_PROP_ACK, 90)
        }
        gameContext?.haptics?.medium()
        spawnNextBlock()
        return@with
    }

    val overlapLeft = max(active.left, prev.left)
    val overlapRight = min(active.right, prev.right)
    val overlapWidth = overlapRight - overlapLeft

    if (overlapWidth <= 0f) {
        val y = blockWorldY(active.level)
        slices.add(FallingSlice(active.left, active.right, y, 0f, direction * 1080f * 0.08f, active.colorTop, active.colorBottom))
        activeBlock = null
        isGameOver = true
        val isNewBest = score > bestScore
        if (isNewBest) bestScore = score
        updateScoreText()
        endScoreText = "Score: $score"
        endBestText = "Best: $bestScore"
        juice.shake(16f, 0.3f); juice.hitStop(55L)
        gameContext?.audio?.playSfx("over") ?: playTone(ToneGenerator.TONE_SUP_ERROR, 260)
        gameContext?.haptics?.heavy()
        val floors = blocks.size - 1
        val lvl = LevelRegistry.getLevel(gameKey, currentLevelId)
        val stars = lvl?.starsForScore(floors) ?: when { floors >= 20 -> 3; floors >= 10 -> 2; floors >= 5 -> 1; else -> 0 }
        val prog = gameContext?.progression as? ProgressionService
        val reward = prog?.recordResultWithReward(gameKey, score, ScoreType.POINTS, currentLevelId, stars, stars > 0, stars > 0, gameContext?.round)
            ?: run { onScore(gameKey, score); RewardCalculator.calculate(ScoreType.POINTS, score, stars, stars > 0, stars > 0, isNewBest) }
        onEndCallback?.invoke(EndSummary("GAME OVER", "Score", score, bestScore, isNewBest && score > 0, reward.stars, reward.coins, reward.xp, reward.stars >= 1 && currentLevelId < 5))
        return@with
    }

    val y = blockWorldY(active.level)
    if (active.left < prev.left) slices.add(FallingSlice(active.left, prev.left, y, 0f, -130f, active.colorTop, active.colorBottom))
    else if (active.right > prev.right) slices.add(FallingSlice(prev.right, active.right, y, 0f, 130f, active.colorTop, active.colorBottom))

    combo = 0; score += 10; active.left = overlapLeft; active.right = overlapRight; active.popScale = 0.55f; blocks.add(active)
    updateScoreText()
    juice.spawn((overlapLeft + overlapRight) / 2f, blockScreenY(active.level), active.colorTop, 6, ParticleKind.DUST)
    gameContext?.audio?.playMaterial(materialName())
    gameContext?.audio?.playSfx("place") ?: playTone(ToneGenerator.TONE_PROP_BEEP, 55)
    gameContext?.haptics?.light()
    spawnNextBlock()
}

internal fun TowerStackerView.stackercanvas_update(view: StackerCanvas, dt: Float) = with(view) {
    val sdt = juice.update(dt)
    elapsedTime += sdt
    cameraY += (targetCameraY - cameraY) * min(1f, sdt * 6f)

    val active = activeBlock
    if (!isGameOver && active != null) {
        val wind = if (currentLevelId >= 3) kotlin.math.sin(elapsedTime * 1.4f) * (currentLevelId - 2) * 32f else 0f
        val dx = (direction * speed + wind) * sdt
        active.left += dx
        active.right += dx
        if (active.right >= 1080f + active.width * 0.15f) direction = -1f
        else if (active.left <= -active.width * 0.15f) direction = 1f
    }

    for (i in blocks.indices) {
        val block = blocks[i]
        if (block.popScale > 0f) {
            block.popScale = max(0f, block.popScale - dt * 3.5f)
        }
    }

    val gravity = 1920f * 1.4f
    var i = slices.lastIndex
    while (i >= 0) {
        val s = slices[i]
        s.vy += gravity * dt
        s.y += s.vy * dt
        s.left += s.vx * dt
        s.right += s.vx * dt
        s.angle += s.vAngle * dt
        s.alpha = max(0f, s.alpha - dt * 0.9f)
        if (s.alpha <= 0f || s.y + cameraY > 2100f) {
            slices.removeAt(i)
        }
        i--
    }

    i = popRings.lastIndex
    while (i >= 0) {
        val r = popRings[i]
        r.expand += dt * 42f
        r.alpha = max(0f, r.alpha - dt * 2.2f)
        if (r.alpha <= 0f) popRings.removeAt(i)
        i--
    }

    if (feedbackAlpha > 0f) {
        feedbackAlpha = max(0f, feedbackAlpha - dt * 1.4f)
    }
}

internal fun TowerStackerView.stackercanvas_drawBlock(view: StackerCanvas, canvas: Canvas, left: Float, top: Float, right: Float, height: Float, colorTop: Int, colorBottom: Int, alpha: Int = 255) = with(view) {
    visuals?.drawBlock(canvas, left, top, right, height, colorTop, materialName(), alpha)
}
