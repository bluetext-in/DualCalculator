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
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.FlappySkyView.*

internal fun FlappySkyView.flappycanvasview_triggerGameOver(view: FlappyCanvasView) = with(view) {
    state = GameState.GAME_OVER
    val isNewBest = score > bestScore
    if (isNewBest) bestScore = score
    juice.shake(18f, 0.35f)
    juice.hitStop(60L)
    juice.flash(Color.WHITE, 0.5f)
    juice.burst(birdX, birdY, 0xFFFACC15.toInt(), 24)
    gameContext?.audio?.playSfx("hit") ?: playTone(ToneGenerator.TONE_SUP_ERROR, 180)
    gameContext?.haptics?.heavy()
    if (!scoreReported) {
        scoreReported = true
        val lvl = `in`.bluetext.dualcalculator.games.core.LevelRegistry.getLevel(gameKey, currentLevelId)
        val stars = lvl?.starsForScore(score) ?: when { score >= 25 -> 3; score >= 12 -> 2; score >= 5 -> 1; else -> 0 }
        val prog = gameContext?.progression as? `in`.bluetext.dualcalculator.games.core.ProgressionService
        val reward = prog?.recordResultWithReward(gameKey, score, `in`.bluetext.dualcalculator.games.core.ScoreType.POINTS, currentLevelId, stars, stars > 0, stars > 0, gameContext?.round)
            ?: run { onScore(gameKey, score); `in`.bluetext.dualcalculator.games.core.RewardCalculator.calculate(`in`.bluetext.dualcalculator.games.core.ScoreType.POINTS, score, stars, stars > 0, stars > 0, isNewBest) }
        val medal = FlappyWorlds.medalForScore(score)
        val endTitle = if (medal != null) "$medal MEDAL!" else "GAME OVER"
        onEndCallback?.invoke(
            `in`.bluetext.dualcalculator.games.core.EndSummary(
                title = endTitle, scoreLabel = "Score", score = score,
                bestScore = bestScore, isNewBest = isNewBest && score > 0,
                stars = reward.stars, coinsEarned = reward.coins,
                xpEarned = reward.xp,
                hasNextLevel = reward.stars >= 1 && currentLevelId < 5
            )
        )
    }
}

internal fun FlappySkyView.flappycanvasview_drawCloud(view: FlappyCanvasView, canvas: Canvas, cloud: Cloud) = with(view) {
    val r = cloud.radius
    canvas.drawCircle(cloud.x, cloud.y, r, cloudPaint)
    canvas.drawCircle(cloud.x + r * 0.9f, cloud.y - r * 0.25f, r * 1.1f, cloudPaint)
    canvas.drawCircle(cloud.x + r * 1.85f, cloud.y, r * 0.85f, cloudPaint)
}

internal fun FlappySkyView.flappycanvasview_drawPipe(view: FlappyCanvasView, canvas: Canvas, pipe: Pipe, playableH: Float) = with(view) {
    val capOverhang = pipeWidth * 0.12f
    val capHeight = (pipeWidth * 0.30f).coerceIn(22f, 38f)

    // Top pipe body
    if (pipe.gapTop > 0f) {
        val topBodyBottom = max(0f, pipe.gapTop - capHeight)
        canvas.drawRect(pipe.x, 0f, pipe.x + pipeWidth, topBodyBottom, pipePaint)
        canvas.drawRect(pipe.x + pipeWidth * 0.14f, 0f, pipe.x + pipeWidth * 0.28f, topBodyBottom, pipeLightPaint)
        canvas.drawRect(pipe.x + pipeWidth * 0.78f, 0f, pipe.x + pipeWidth, topBodyBottom, pipeDarkPaint)
        canvas.drawRect(pipe.x, 0f, pipe.x + pipeWidth, topBodyBottom, pipeBorderPaint)

        // Top pipe cap
        tempRect.set(
            pipe.x - capOverhang,
            topBodyBottom,
            pipe.x + pipeWidth + capOverhang,
            pipe.gapTop
        )
        canvas.drawRoundRect(tempRect, 8f, 8f, pipePaint)
        canvas.drawRoundRect(tempRect, 8f, 8f, pipeBorderPaint)
    }

    // Bottom pipe body
    val bottomStart = pipe.gapTop + pipe.gapHeight
    if (bottomStart < playableH) {
        val bottomCapEnd = min(playableH, bottomStart + capHeight)
        canvas.drawRect(pipe.x, bottomCapEnd, pipe.x + pipeWidth, playableH, pipePaint)
        canvas.drawRect(pipe.x + pipeWidth * 0.14f, bottomCapEnd, pipe.x + pipeWidth * 0.28f, playableH, pipeLightPaint)
        canvas.drawRect(pipe.x + pipeWidth * 0.78f, bottomCapEnd, pipe.x + pipeWidth, playableH, pipeDarkPaint)
        canvas.drawRect(pipe.x, bottomCapEnd, pipe.x + pipeWidth, playableH, pipeBorderPaint)

        // Bottom pipe cap
        tempRect.set(
            pipe.x - capOverhang,
            bottomStart,
            pipe.x + pipeWidth + capOverhang,
            bottomCapEnd
        )
        canvas.drawRoundRect(tempRect, 8f, 8f, pipePaint)
        canvas.drawRoundRect(tempRect, 8f, 8f, pipeBorderPaint)
    }
}

internal fun FlappySkyView.flappycanvasview_drawBird(view: FlappyCanvasView, canvas: Canvas) = with(view) {
    val skin = (gameContext?.progression as? `in`.bluetext.dualcalculator.games.core.ProgressionService)?.selectedSkin("bird") ?: "default"
    when (skin) {
        "bird_phoenix" -> {
            birdBodyPaint.color = Color.parseColor("#EF4444")
            birdBellyPaint.color = Color.parseColor("#FDBA74")
            birdWingPaint.color = Color.parseColor("#B91C1C")
        }
        "bird_mint" -> {
            birdBodyPaint.color = Color.parseColor("#2DD4BF")
            birdBellyPaint.color = Color.parseColor("#CCFBF1")
            birdWingPaint.color = Color.parseColor("#0F766E")
        }
        else -> {
            birdBodyPaint.color = Color.parseColor("#FACC15")
            birdBellyPaint.color = Color.parseColor("#FEF08A")
            birdWingPaint.color = Color.parseColor("#EAB308")
        }
    }
    canvas.save()
    canvas.translate(birdX, birdY)

    val tilt = when (state) {
        GameState.READY -> cos(timeSeconds * 3.5f) * 8f
        else -> (birdVelocity / 22f).coerceIn(-28f, 65f)
    }
    canvas.rotate(tilt)

    // Body
    tempRect.set(-birdRadius * 1.15f, -birdRadius * 0.92f, birdRadius * 1.15f, birdRadius * 0.92f)
    canvas.drawOval(tempRect, birdBodyPaint)

    // Belly highlight
    tempRect.set(-birdRadius * 0.7f, 0f, birdRadius * 0.75f, birdRadius * 0.78f)
    canvas.drawOval(tempRect, birdBellyPaint)

    // Body outline
    tempRect.set(-birdRadius * 1.15f, -birdRadius * 0.92f, birdRadius * 1.15f, birdRadius * 0.92f)
    canvas.drawOval(tempRect, birdOutlinePaint)

    // Wing flap animation
    val wingOffsetY = sin(wingPhase) * birdRadius * 0.42f
    tempRect.set(
        -birdRadius * 0.85f,
        -birdRadius * 0.15f + wingOffsetY,
        birdRadius * 0.15f,
        birdRadius * 0.48f + wingOffsetY
    )
    canvas.drawOval(tempRect, birdWingPaint)
    canvas.drawOval(tempRect, birdOutlinePaint)

    // Beak
    tempRect.set(birdRadius * 0.72f, -birdRadius * 0.12f, birdRadius * 1.48f, birdRadius * 0.36f)
    canvas.drawRoundRect(tempRect, 6f, 6f, birdBeakPaint)
    canvas.drawRoundRect(tempRect, 6f, 6f, birdOutlinePaint)

    // Eye
    canvas.drawCircle(birdRadius * 0.45f, -birdRadius * 0.30f, birdRadius * 0.28f, eyeWhitePaint)
    canvas.drawCircle(birdRadius * 0.54f, -birdRadius * 0.30f, birdRadius * 0.12f, eyePupilPaint)

    canvas.restore()
}

internal fun FlappySkyView.flappycanvasview_drawOverlayCard(view: FlappyCanvasView, canvas: Canvas,
            w: Float,
            h: Float,
            title: String,
            subtitle: String,
            cta: String) = with(view) {
    canvas.drawRect(0f, 0f, w, h, overlayBgPaint)
    val cardW = min(w * 0.80f, 520f)
    val cardH = min(h * 0.34f, 260f)
    val left = (w - cardW) * 0.5f
    val top = (h - cardH) * 0.46f
    tempRect.set(left, top, left + cardW, top + cardH)
    canvas.drawRoundRect(tempRect, 28f, 28f, cardBgPaint)

    canvas.drawText(title, w * 0.5f, top + cardH * 0.34f, titlePaint)
    canvas.drawText(subtitle, w * 0.5f, top + cardH * 0.58f, subtitlePaint)
    canvas.drawText(cta, w * 0.5f, top + cardH * 0.82f, ctaPaint)
}
