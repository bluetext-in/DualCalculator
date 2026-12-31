package `in`.bluetext.dualcalculator.games

import android.media.ToneGenerator
import `in`.bluetext.dualcalculator.games.FlappySkyView.*
import `in`.bluetext.dualcalculator.games.core.LevelRegistry
import kotlin.math.*
import kotlin.random.Random

internal fun FlappySkyView.playTone(tone: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(tone, durationMs)
    } catch (_: Exception) {
        // Ignore audio failures on devices without tone support.
    }
}

internal fun FlappySkyView.flappycanvasview_initClouds(view: FlappyCanvasView, w: Int, h: Int) = with(view) {
    clouds.clear()
    val playableH = h - groundHeight
    for (i in 0 until 5) {
        clouds.add(
            Cloud(
                x = (w * i / 5f) + Random.nextFloat() * 80f,
                y = playableH * (0.12f + Random.nextFloat() * 0.42f),
                radius = (min(w, h) * (0.045f + Random.nextFloat() * 0.035f)),
                speed = 24f + Random.nextFloat() * 28f
            )
        )
    }
}

internal fun FlappySkyView.flappycanvasview_resetWorld(view: FlappyCanvasView) = with(view) {
    val h = 1920f
    val playableH = max(100f, h - groundHeight)
    birdY = playableH * 0.45f
    birdVelocity = 0f
    pipes.clear()
    score = 0
    scoreReported = false
    wingPhase = 0f
    juice.clear()
}

internal fun FlappySkyView.flappycanvasview_startGame(view: FlappyCanvasView) = with(view) {
    gameContext?.round?.reset()
    resetWorld()
    val lvl = `in`.bluetext.dualcalculator.games.core.LevelRegistry.getLevel(gameKey, currentLevelId)
    val speedMult = lvl?.params?.get("speed") ?: 1f
    pipeSpeed = (1080f * 0.38f * speedMult).coerceIn(360f, 680f)
    FlappyWorlds.applyTheme(this, FlappyWorlds.forLevel(currentLevelId))
    appliedWorldId = currentLevelId
    state = GameState.PLAYING
    startLoop()
    birdVelocity = flapImpulse
    spawnPipe(1080f + pipeWidth * 0.5f)
    gameContext?.audio?.playSfx("jump") ?: playTone(ToneGenerator.TONE_PROP_BEEP, 55)
    gameContext?.haptics?.light()
}

internal fun FlappySkyView.flappycanvasview_spawnPipe(view: FlappyCanvasView, startX: Float) = with(view) {
    val playableH = max(120f, 1920f - groundHeight)
    val lvl = `in`.bluetext.dualcalculator.games.core.LevelRegistry.getLevel(gameKey, currentLevelId)
    val gapScale = lvl?.params?.get("gapScale") ?: 1f
    val gapHeight = (playableH * 0.27f * gapScale).coerceIn(birdRadius * 5.2f, playableH * 0.42f)
    val minTop = playableH * 0.14f
    val maxTop = max(minTop + 10f, playableH - gapHeight - playableH * 0.14f)
    val gapTop = minTop + Random.nextFloat() * (maxTop - minTop)
    val moveAmp = if (currentLevelId >= 3) (currentLevelId - 2) * 34f else 0f
    pipes.add(Pipe(x = startX, gapTop = gapTop, gapHeight = gapHeight, baseGapTop = gapTop, moveAmp = moveAmp, movePhase = Random.nextFloat() * 6.28f))
}

internal fun FlappySkyView.flappycanvasview_startLoop(view: FlappyCanvasView) = with(view) {
    if (isRunning) return@with
    isRunning = true
    lastFrameNanos = 0L
    postOnAnimation(frameRunnable)
}

internal fun FlappySkyView.flappycanvasview_stopLoop(view: FlappyCanvasView) = with(view) {
    isRunning = false
    removeCallbacks(frameRunnable)
}

internal fun FlappySkyView.flappycanvasview_update(view: FlappyCanvasView, dt: Float) = with(view) {
    val w = 1080f
    val h = 1920f
    if (width <= 0 || height <= 0) return@with

    timeSeconds += dt
    val scaledDt = juice.update(dt)
    if (scaledDt == 0f) return@with
    val playableH = h - groundHeight

    for (i in clouds.indices) {
        val c = clouds[i]
        c.x -= c.speed * dt
        if (c.x + c.radius * 2.6f < 0f) {
            clouds[i] = Cloud(
                x = w + c.radius * 1.8f + Random.nextFloat() * 60f,
                y = playableH * (0.10f + Random.nextFloat() * 0.44f),
                radius = c.radius,
                speed = c.speed
            )
        }
    }

    when (state) {
        GameState.READY -> {
            wingPhase += dt * 7f
            birdY = playableH * 0.45f + sin(timeSeconds * 3.5f) * (birdRadius * 0.45f)
            groundOffset = (groundOffset + pipeSpeed * 0.4f * dt) % 48f
        }

        GameState.PLAYING -> {
            wingPhase += dt * 15f
            groundOffset = (groundOffset + pipeSpeed * dt) % 48f
            worldScroll += pipeSpeed * dt

            birdVelocity += gravity * dt
            birdY += birdVelocity * dt

            if (birdY - birdRadius < 0f) {
                birdY = birdRadius
                birdVelocity = 0f
            }

            if (pipes.isEmpty() || (w - pipes.last().x) >= pipeSpacing) {
                spawnPipe(w + pipeWidth * 0.25f)
            }

            val iterator = pipes.iterator()
            while (iterator.hasNext()) {
                val pipe = iterator.next()
                pipe.x -= pipeSpeed * dt
                if (pipe.moveAmp > 0f) {
                    val minTop = playableH * 0.10f
                    val maxTop = max(minTop + 10f, playableH - pipe.gapHeight - playableH * 0.10f)
                    pipe.gapTop = (pipe.baseGapTop + sin(timeSeconds * 1.9f + pipe.movePhase) * pipe.moveAmp).coerceIn(minTop, maxTop)
                }

                if (!pipe.scored && pipe.x + pipeWidth < birdX - birdRadius * 0.2f) {
                    pipe.scored = true
                    score++
                    if (score > bestScore) bestScore = score
                    gameContext?.audio?.playSfx("coin", score) ?: playTone(ToneGenerator.TONE_PROP_ACK, 70)
                    gameContext?.haptics?.light()
                    juice.popup("+1", birdX, birdY - birdRadius * 1.4f, 0xFFFDE047.toInt())
                    juice.burst(birdX, birdY, 0xFFFACC15.toInt(), 8)
                }

                if (collidesWithPipe(pipe)) {
                    triggerGameOver()
                    return@with
                }

                if (pipe.x + pipeWidth < -24f) {
                    iterator.remove()
                }
            }

            if (birdY + birdRadius >= playableH) {
                birdY = playableH - birdRadius
                triggerGameOver()
            }
        }

        GameState.GAME_OVER -> {
            if (birdY + birdRadius < playableH) {
                birdVelocity += gravity * dt
                birdY = min(playableH - birdRadius, birdY + birdVelocity * dt)
            }
        }
    }
}

internal fun FlappySkyView.flappycanvasview_collidesWithPipe(view: FlappyCanvasView, pipe: Pipe): Boolean = with(view) {
    val hitPad = birdRadius * 0.18f
    val birdLeft = birdX - birdRadius + hitPad
    val birdRight = birdX + birdRadius - hitPad
    val birdTop = birdY - birdRadius + hitPad
    val birdBottom = birdY + birdRadius - hitPad

    val overlapsX = birdRight > pipe.x && birdLeft < pipe.x + pipeWidth
    if (!overlapsX) return@with false

    val hitsTop = birdTop < pipe.gapTop
    val hitsBottom = birdBottom > pipe.gapTop + pipe.gapHeight
    return@with hitsTop || hitsBottom
}
