package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class BallRunView(
    context: Context,
    private val gameKey: String = "ball_run",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    data class ZonePalette(
        val name: String,
        val skyTop: Int,
        val skyMid: Int,
        val skyBottom: Int,
        val sunTop: Int,
        val sunBottom: Int,
        val tileA: Int,
        val tileB: Int,
        val rail: Int,
        val horizonGlow: Int
    )

    data class TrackRow(
        val index: Int,
        val gaps: BooleanArray,
        val blockLane: Int = -1,
        val hasSweeper: Boolean = false,
        val sweeperPhase: Float = 0f,
        val sweeperSpeed: Float = 1.6f,
        val gemLane: Int = -1,
        var gemCollected: Boolean = false,
        val boostLane: Int = -1,
        var boostUsed: Boolean = false,
        val shieldLane: Int = -1,
        var shieldCollected: Boolean = false
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is TrackRow) return false
            return index == other.index
        }

        override fun hashCode(): Int = index
    }

    data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Float,
        var maxLife: Float,
        var size: Float,
        val color: Int
    )

    private enum class GameState { READY, PLAYING, GAME_OVER }

    private companion object {
        const val LOGICAL_W = 360f
        const val LOGICAL_H = 560f
        const val LANES = 5
        const val VISIBLE_ROWS = 18
        const val HORIZON_Y = 178f
        const val NEAR_Y = 532f
        const val NEAR_HALF_W = 166f
        const val FAR_HALF_W = 24f
        const val BALL_Z = 2.0f
        const val BALL_RADIUS = 17f
        const val BASE_SPEED = 6f
        const val SPEED_ACCEL = 0.11f
        const val MAX_SPEED = 17f
    }

    private val zones = listOf(
        ZonePalette(
            name = "Neon Dusk",
            skyTop = Color.parseColor("#160B2E"),
            skyMid = Color.parseColor("#541C68"),
            skyBottom = Color.parseColor("#F97352"),
            sunTop = Color.parseColor("#FFE169"),
            sunBottom = Color.parseColor("#FF4D8D"),
            tileA = Color.parseColor("#2A1B4E"),
            tileB = Color.parseColor("#3D286B"),
            rail = Color.parseColor("#00F5FF"),
            horizonGlow = Color.parseColor("#FF5CA8")
        ),
        ZonePalette(
            name = "Glacier",
            skyTop = Color.parseColor("#081B2E"),
            skyMid = Color.parseColor("#14496E"),
            skyBottom = Color.parseColor("#7CE8FF"),
            sunTop = Color.parseColor("#E8FCFF"),
            sunBottom = Color.parseColor("#38BDF8"),
            tileA = Color.parseColor("#14314A"),
            tileB = Color.parseColor("#1E4566"),
            rail = Color.parseColor("#7DD3FC"),
            horizonGlow = Color.parseColor("#38BDF8")
        ),
        ZonePalette(
            name = "Ember Ridge",
            skyTop = Color.parseColor("#210A08"),
            skyMid = Color.parseColor("#6E1D14"),
            skyBottom = Color.parseColor("#FB923C"),
            sunTop = Color.parseColor("#FEF08A"),
            sunBottom = Color.parseColor("#EF4444"),
            tileA = Color.parseColor("#3A1814"),
            tileB = Color.parseColor("#52231D"),
            rail = Color.parseColor("#FB923C"),
            horizonGlow = Color.parseColor("#F97316")
        ),
        ZonePalette(
            name = "Toxic Bloom",
            skyTop = Color.parseColor("#071D15"),
            skyMid = Color.parseColor("#14533C"),
            skyBottom = Color.parseColor("#84CC16"),
            sunTop = Color.parseColor("#ECFCCB"),
            sunBottom = Color.parseColor("#22C55E"),
            tileA = Color.parseColor("#133227"),
            tileB = Color.parseColor("#1D4A3A"),
            rail = Color.parseColor("#4ADE80"),
            horizonGlow = Color.parseColor("#84CC16")
        ),
        ZonePalette(
            name = "Aurora",
            skyTop = Color.parseColor("#0A1026"),
            skyMid = Color.parseColor("#1E3A5F"),
            skyBottom = Color.parseColor("#2DD4BF"),
            sunTop = Color.parseColor("#C4B5FD"),
            sunBottom = Color.parseColor("#2DD4BF"),
            tileA = Color.parseColor("#1A2342"),
            tileB = Color.parseColor("#263561"),
            rail = Color.parseColor("#A78BFA"),
            horizonGlow = Color.parseColor("#2DD4BF")
        )
    )

    private var state = GameState.READY
    private var elapsed = 0f
    private var pos = 0f
    private var lanePos = 2f
    private var ballRoll = 0f
    private var gems = 0
    private var bonus = 0
    private var bestScore = 0
    private var hasShield = false
    private var boostTimer = 0f
    private var hitstopTimer = 0f
    private var shakeTimer = 0f
    private var shakeIntensity = 0f
    private var lastFrameMs = 0L
    private var lastGeneratedRow = -1
    private var gameOverReason = ""
    private var holdLeft = false
    private var holdRight = false
    private var dragging = false
    private var lastDragX = 0f
    private var zoneIndex = 0
    private var speedLevel = 1
    private var zoneBannerTimer = 0f

    private val rows = ArrayList<TrackRow>(VISIBLE_ROWS + 8)
    private val particles = ArrayList<Particle>(64)
    private val rng = Random(SystemClock.uptimeMillis())
    private var toneGen: ToneGenerator? = null

    private val canvasView = GameCanvasView(context)

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.parseColor("#0E081C"))

        addView(
            canvasView,
            LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        )

        val controls = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#120A24"))
            val padH = dp(12)
            val padV = dp(8)
            setPadding(padH, padV, padH, padV)
        }

        val leftBtn = makeControlButton("◀  LEFT") { pressed ->
            holdLeft = pressed
            if (pressed && state == GameState.READY) startGame()
        }
        val rightBtn = makeControlButton("RIGHT  ▶") { pressed ->
            holdRight = pressed
            if (pressed && state == GameState.READY) startGame()
        }

        controls.addView(leftBtn, LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(8) })
        controls.addView(rightBtn, LayoutParams(0, dp(48), 1f).apply { marginStart = dp(8) })

        addView(controls, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        initTone()
        resetWorld()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun makeControlButton(label: String, onPressedChanged: (Boolean) -> Unit): Button {
        return Button(context).apply {
            text = label
            setTextColor(Color.parseColor("#E0F2FE"))
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundColor(Color.parseColor("#2A1B4E"))
            isAllCaps = false
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.setBackgroundColor(Color.parseColor("#00A8B5"))
                        onPressedChanged(true)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.setBackgroundColor(Color.parseColor("#2A1B4E"))
                        onPressedChanged(false)
                        true
                    }
                    else -> true
                }
            }
        }
    }

    private fun initTone() {
        try {
            toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 55)
        } catch (_: Throwable) {
            toneGen = null
        }
    }

    private fun playSfx(tone: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGen?.startTone(tone, durationMs)
        } catch (_: Throwable) {
        }
    }

    private fun currentSpeed(): Float {
        val base = min(MAX_SPEED, BASE_SPEED + SPEED_ACCEL * elapsed)
        return if (boostTimer > 0f) min(MAX_SPEED + 4f, base * 1.28f) else base
    }

    private fun currentScore(): Int = floor(pos / 3f).toInt() + 10 * gems + bonus

    private fun resetWorld() {
        elapsed = 0f
        pos = 0f
        lanePos = 2f
        ballRoll = 0f
        gems = 0
        bonus = 0
        hasShield = false
        boostTimer = 0f
        hitstopTimer = 0f
        shakeTimer = 0f
        shakeIntensity = 0f
        gameOverReason = ""
        zoneIndex = 0
        speedLevel = 1
        zoneBannerTimer = 2.0f
        rows.clear()
        particles.clear()
        lastGeneratedRow = -1
        for (i in 0..(VISIBLE_ROWS + 6)) {
            rows.add(generateRow(i))
            lastGeneratedRow = i
        }
        lastFrameMs = SystemClock.uptimeMillis()
    }

    private fun startGame() {
        resetWorld()
        state = GameState.PLAYING
        playSfx(ToneGenerator.TONE_PROP_ACK, 80)
    }

    private fun endGame(reason: String) {
        if (state == GameState.GAME_OVER) return
        state = GameState.GAME_OVER
        gameOverReason = reason
        hitstopTimer = 0.09f
        shakeTimer = 0.35f
        shakeIntensity = 9f
        val finalScore = currentScore()
        if (finalScore > bestScore) bestScore = finalScore
        spawnBurst(laneToX(lanePos, BALL_Z), depthToY(BALL_Z), Color.parseColor("#FF4D8D"), 22)
        playSfx(ToneGenerator.TONE_SUP_ERROR, 260)
        onScore(gameKey, finalScore)
    }

    private fun generateRow(index: Int): TrackRow {
        val gaps = BooleanArray(LANES)
        if (index < 6) {
            return TrackRow(index = index, gaps = gaps)
        }

        val difficulty = min(1f, index / 140f)
        val gapChance = 0.16f + difficulty * 0.24f
        var gapCount = 0
        if (rng.nextFloat() < gapChance) {
            val maxGaps = if (index < 25) 1 else 2
            val target = 1 + rng.nextInt(maxGaps)
            while (gapCount < target) {
                val lane = rng.nextInt(LANES)
                if (!gaps[lane]) {
                    gaps[lane] = true
                    gapCount++
                }
            }
        }

        var blockLane = -1
        val blockChance = 0.22f + difficulty * 0.26f
        if (rng.nextFloat() < blockChance) {
            val candidates = (0 until LANES).filter { !gaps[it] }
            if (candidates.isNotEmpty() && candidates.size > 1) {
                blockLane = candidates[rng.nextInt(candidates.size)]
            }
        }

        val hasSweeper = index >= 61 && blockLane == -1 && rng.nextFloat() < (0.14f + difficulty * 0.16f)
        val sweeperPhase = rng.nextFloat() * (2f * PI.toFloat())
        val sweeperSpeed = 1.4f + rng.nextFloat() * 1.4f

        val freeLanes = (0 until LANES).filter { !gaps[it] && it != blockLane }
        var gemLane = -1
        var boostLane = -1
        var shieldLane = -1

        if (freeLanes.isNotEmpty()) {
            val roll = rng.nextFloat()
            when {
                roll < 0.34f -> gemLane = freeLanes[rng.nextInt(freeLanes.size)]
                roll < 0.41f -> boostLane = freeLanes[rng.nextInt(freeLanes.size)]
                roll < 0.455f -> shieldLane = freeLanes[rng.nextInt(freeLanes.size)]
            }
        }

        return TrackRow(
            index = index,
            gaps = gaps,
            blockLane = blockLane,
            hasSweeper = hasSweeper,
            sweeperPhase = sweeperPhase,
            sweeperSpeed = sweeperSpeed,
            gemLane = gemLane,
            boostLane = boostLane,
            shieldLane = shieldLane
        )
    }

    private fun update(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0f, 0.05f)

        if (shakeTimer > 0f) {
            shakeTimer = max(0f, shakeTimer - dt)
        }

        updateParticles(dt)

        if (hitstopTimer > 0f) {
            hitstopTimer = max(0f, hitstopTimer - dt)
            return
        }

        if (state != GameState.PLAYING) {
            ballRoll += dt * 4f
            return
        }

        elapsed += dt
        if (boostTimer > 0f) boostTimer = max(0f, boostTimer - dt)
        if (zoneBannerTimer > 0f) zoneBannerTimer = max(0f, zoneBannerTimer - dt)

        val speed = currentSpeed()
        val newLevel = 1 + ((min(MAX_SPEED, BASE_SPEED + SPEED_ACCEL * elapsed) - BASE_SPEED) / 2.2f).toInt()
        if (newLevel != speedLevel) {
            speedLevel = newLevel
            zoneIndex = (speedLevel - 1) % zones.size
            zoneBannerTimer = 2.0f
            playSfx(ToneGenerator.TONE_PROP_BEEP2, 120)
        }

        val moveSpeed = 5.4f
        if (holdLeft) lanePos -= moveSpeed * dt
        if (holdRight) lanePos += moveSpeed * dt
        lanePos = lanePos.coerceIn(0f, (LANES - 1).toFloat())

        pos += speed * dt
        ballRoll += speed * dt * 1.45f

        val minRowKeep = floor(pos).toInt() - 2
        while (rows.isNotEmpty() && rows[0].index < minRowKeep) {
            rows.removeAt(0)
        }
        val neededRow = floor(pos).toInt() + VISIBLE_ROWS + 6
        while (lastGeneratedRow < neededRow) {
            lastGeneratedRow++
            rows.add(generateRow(lastGeneratedRow))
        }

        checkCollisions()
    }

    private fun sweeperLaneAt(row: TrackRow): Float {
        val wave = sin(elapsed * row.sweeperSpeed + row.sweeperPhase)
        return ((wave + 1f) * 0.5f) * (LANES - 1)
    }

    private fun checkCollisions() {
        val ballRow = pos + BALL_Z
        val rowIdx = floor(ballRow).toInt()
        val row = rows.firstOrNull { it.index == rowIdx } ?: return
        val nearestLane = floor(lanePos + 0.5f).toInt().coerceIn(0, LANES - 1)
        val ballX = laneToX(lanePos, BALL_Z)
        val ballY = depthToY(BALL_Z)

        if (row.gaps[nearestLane] && abs(lanePos - nearestLane) < 0.34f) {
            val zFrac = ballRow - rowIdx
            if (zFrac in 0.25f..0.75f) {
                endGame("FELL IN GAP")
                return
            }
        }

        if (row.blockLane >= 0 && abs(lanePos - row.blockLane) < 0.44f) {
            val zFrac = ballRow - rowIdx
            if (zFrac in 0.22f..0.72f) {
                if (hasShield) {
                    hasShield = false
                    hitstopTimer = 0.05f
                    shakeTimer = 0.2f
                    shakeIntensity = 6f
                    spawnBurst(ballX, ballY, Color.parseColor("#38BDF8"), 16)
                    playSfx(ToneGenerator.TONE_PROP_NACK, 120)
                    consumeBlock(rowIdx)
                } else {
                    endGame("HIT BLOCK")
                    return
                }
            }
        }

        if (row.hasSweeper) {
            val sLane = sweeperLaneAt(row)
            val zFrac = ballRow - rowIdx
            if (zFrac in 0.22f..0.72f && abs(lanePos - sLane) < 0.48f) {
                if (hasShield) {
                    hasShield = false
                    hitstopTimer = 0.05f
                    shakeTimer = 0.2f
                    shakeIntensity = 6f
                    spawnBurst(ballX, ballY, Color.parseColor("#38BDF8"), 16)
                    playSfx(ToneGenerator.TONE_PROP_NACK, 120)
                    consumeSweeper(rowIdx)
                } else {
                    endGame("HIT SWEEPER")
                    return
                }
            }
        }

        if (!row.gemCollected && row.gemLane >= 0 && abs(lanePos - row.gemLane) < 0.5f) {
            row.gemCollected = true
            gems++
            spawnBurst(ballX, ballY, Color.parseColor("#FFD700"), 10)
            playSfx(ToneGenerator.TONE_PROP_BEEP, 55)
        }

        if (!row.boostUsed && row.boostLane >= 0 && abs(lanePos - row.boostLane) < 0.5f) {
            row.boostUsed = true
            bonus += 25
            boostTimer = 2.4f
            shakeTimer = 0.14f
            shakeIntensity = 3.5f
            spawnBurst(ballX, ballY, Color.parseColor("#22C55E"), 14)
            playSfx(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 110)
        }

        if (!row.shieldCollected && row.shieldLane >= 0 && abs(lanePos - row.shieldLane) < 0.5f) {
            row.shieldCollected = true
            hasShield = true
            spawnBurst(ballX, ballY, Color.parseColor("#38BDF8"), 14)
            playSfx(ToneGenerator.TONE_PROP_ACK, 95)
        }
    }

    private fun consumeBlock(rowIdx: Int) {
        val i = rows.indexOfFirst { it.index == rowIdx }
        if (i >= 0) {
            rows[i] = rows[i].copy(blockLane = -1)
        }
    }

    private fun consumeSweeper(rowIdx: Int) {
        val i = rows.indexOfFirst { it.index == rowIdx }
        if (i >= 0) {
            rows[i] = rows[i].copy(hasSweeper = false)
        }
    }

    private fun spawnBurst(x: Float, y: Float, color: Int, count: Int) {
        repeat(count) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 35f + rng.nextFloat() * 145f
            val life = 0.28f + rng.nextFloat() * 0.34f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd - 35f,
                    life = life,
                    maxLife = life,
                    size = 2.2f + rng.nextFloat() * 3.6f,
                    color = color
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        var i = particles.size - 1
        while (i >= 0) {
            val p = particles[i]
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 180f * dt
            p.life -= dt
            if (p.life <= 0f) {
                particles.removeAt(i)
            }
            i--
        }
    }

    private fun depthRatio(z: Float): Float {
        val norm = (z / VISIBLE_ROWS.toFloat()).coerceIn(0f, 1.25f)
        return 1f / (1f + norm * 3.1f)
    }

    private fun depthToY(z: Float): Float {
        val p = depthRatio(z)
        return HORIZON_Y + (NEAR_Y - HORIZON_Y) * p
    }

    private fun halfWidthAt(z: Float): Float {
        val p = depthRatio(z)
        return FAR_HALF_W + (NEAR_HALF_W - FAR_HALF_W) * p
    }

    private fun laneToX(lane: Float, z: Float): Float {
        val hw = halfWidthAt(z)
        val norm = ((lane + 0.5f) / LANES.toFloat()) * 2f - 1f
        return LOGICAL_W * 0.5f + norm * hw
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        try {
            toneGen?.release()
        } catch (_: Throwable) {
        }
        toneGen = null
    }

    private inner class GameCanvasView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        private val path = Path()
        private val rect = RectF()
        private var lastZoneShaderIndex = -1
        private var skyShader: LinearGradient? = null
        private var sunShader: LinearGradient? = null

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    if (state == GameState.READY || state == GameState.GAME_OVER) {
                        startGame()
                        invalidate()
                        return true
                    }
                    dragging = true
                    lastDragX = event.x
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (dragging && state == GameState.PLAYING && width > 0) {
                        val dx = event.x - lastDragX
                        lastDragX = event.x
                        lanePos = (lanePos + (dx / width.toFloat()) * 6.5f).coerceIn(0f, (LANES - 1).toFloat())
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragging = false
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val now = SystemClock.uptimeMillis()
            val dt = if (lastFrameMs == 0L) 0.016f else (now - lastFrameMs) / 1000f
            lastFrameMs = now
            update(dt)

            val scaleX = width / LOGICAL_W
            val scaleY = height / LOGICAL_H
            val scale = min(scaleX, scaleY)
            val offsetX = (width - LOGICAL_W * scale) * 0.5f
            val offsetY = (height - LOGICAL_H * scale) * 0.5f

            val palette = zones[zoneIndex]
            ensureShaders(palette)

            canvas.save()
            canvas.translate(offsetX, offsetY)
            canvas.scale(scale, scale)

            if (shakeTimer > 0f) {
                val mag = shakeIntensity * (shakeTimer / 0.35f).coerceIn(0f, 1f)
                val sx = (rng.nextFloat() * 2f - 1f) * mag
                val sy = (rng.nextFloat() * 2f - 1f) * mag
                canvas.translate(sx, sy)
            }

            canvas.clipRect(0f, 0f, LOGICAL_W, LOGICAL_H)
            drawSky(canvas, palette)
            drawTrack(canvas, palette)
            drawBall(canvas)
            drawParticles(canvas)
            drawHud(canvas, palette)

            if (state == GameState.READY) {
                drawOverlay(canvas, "BALL RUN", "DRAG OR HOLD ◀ ▶ TO DODGE", "TAP TO START")
            } else if (state == GameState.GAME_OVER) {
                drawOverlay(
                    canvas,
                    gameOverReason.ifEmpty { "GAME OVER" },
                    "SCORE ${currentScore()}   BEST $bestScore",
                    "TAP TO RESTART"
                )
            }

            canvas.restore()
            postInvalidateOnAnimation()
        }

        private fun ensureShaders(palette: ZonePalette) {
            if (lastZoneShaderIndex == zoneIndex && skyShader != null && sunShader != null) return
            lastZoneShaderIndex = zoneIndex
            skyShader = LinearGradient(
                0f, 0f, 0f, HORIZON_Y + 40f,
                intArrayOf(palette.skyTop, palette.skyMid, palette.skyBottom),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
            sunShader = LinearGradient(
                0f, HORIZON_Y - 82f, 0f, HORIZON_Y + 12f,
                palette.sunTop, palette.sunBottom,
                Shader.TileMode.CLAMP
            )
        }

        private fun drawSky(canvas: Canvas, palette: ZonePalette) {
            paint.shader = skyShader
            canvas.drawRect(0f, 0f, LOGICAL_W, LOGICAL_H, paint)
            paint.shader = null

            // Retro sunset sun
            paint.shader = sunShader
            canvas.drawCircle(LOGICAL_W * 0.5f, HORIZON_Y - 26f, 52f, paint)
            paint.shader = null

            // Sun stripe cutouts
            paint.color = palette.skyMid
            for (i in 0..4) {
                val y = HORIZON_Y - 12f + i * 7.5f
                canvas.drawRect(LOGICAL_W * 0.5f - 56f, y, LOGICAL_W * 0.5f + 56f, y + 2.5f, paint)
            }

            // Ground plane below horizon
            paint.color = Color.parseColor("#0C0716")
            canvas.drawRect(0f, HORIZON_Y, LOGICAL_W, LOGICAL_H, paint)

            // Horizon glow line
            strokePaint.color = palette.horizonGlow
            strokePaint.strokeWidth = 3f
            canvas.drawLine(0f, HORIZON_Y, LOGICAL_W, HORIZON_Y, strokePaint)
        }

        private fun drawTrack(canvas: Canvas, palette: ZonePalette) {
            // Draw back to front
            for (i in rows.size - 1 downTo 0) {
                val row = rows[i]
                val zFar = row.index + 1f - pos
                val zNear = row.index - pos
                if (zFar < 0f || zNear > VISIBLE_ROWS) continue
                val z0 = max(0f, zNear)
                val z1 = min(VISIBLE_ROWS.toFloat(), zFar)

                val yNear = depthToY(z0)
                val yFar = depthToY(z1)
                val hwNear = halfWidthAt(z0)
                val hwFar = halfWidthAt(z1)
                val cx = LOGICAL_W * 0.5f

                for (lane in 0 until LANES) {
                    if (row.gaps[lane]) continue
                    val t0 = lane / LANES.toFloat() * 2f - 1f
                    val t1 = (lane + 1) / LANES.toFloat() * 2f - 1f
                    val xNL = cx + t0 * hwNear
                    val xNR = cx + t1 * hwNear
                    val xFL = cx + t0 * hwFar
                    val xFR = cx + t1 * hwFar

                    paint.color = if ((row.index + lane) % 2 == 0) palette.tileA else palette.tileB
                    path.reset()
                    path.moveTo(xNL, yNear)
                    path.lineTo(xNR, yNear)
                    path.lineTo(xFR, yFar)
                    path.lineTo(xFL, yFar)
                    path.close()
                    canvas.drawPath(path, paint)

                    if (!row.boostUsed && row.boostLane == lane) {
                        paint.color = Color.parseColor("#22C55E")
                        canvas.drawPath(path, paint)
                        strokePaint.color = Color.parseColor("#BBF7D0")
                        strokePaint.strokeWidth = max(1f, 2f * depthRatio(z0))
                        canvas.drawPath(path, strokePaint)
                    }
                }

                // Side neon rails
                strokePaint.color = palette.rail
                strokePaint.strokeWidth = max(1.2f, 3.2f * depthRatio(z0))
                canvas.drawLine(cx - hwNear, yNear, cx - hwFar, yFar, strokePaint)
                canvas.drawLine(cx + hwNear, yNear, cx + hwFar, yFar, strokePaint)

                val zMid = (z0 + z1) * 0.5f
                val pMid = depthRatio(zMid)
                val yMid = depthToY(zMid)

                if (row.blockLane >= 0) {
                    drawBlock3D(
                        canvas,
                        row.blockLane.toFloat(),
                        zMid,
                        Color.parseColor("#FF4D9D"),
                        Color.parseColor("#BE185D")
                    )
                }

                if (row.hasSweeper) {
                    drawBlock3D(
                        canvas,
                        sweeperLaneAt(row),
                        zMid,
                        Color.parseColor("#FB923C"),
                        Color.parseColor("#C2410C")
                    )
                }

                if (!row.gemCollected && row.gemLane >= 0) {
                    val gx = laneToX(row.gemLane.toFloat(), zMid)
                    val r = max(2.5f, 10f * pMid)
                    val bob = sin(elapsed * 5f + row.index) * 3f * pMid
                    paint.color = Color.parseColor("#FFD700")
                    path.reset()
                    path.moveTo(gx, yMid - r * 1.4f + bob)
                    path.lineTo(gx + r * 0.9f, yMid - r * 0.3f + bob)
                    path.lineTo(gx, yMid + r * 0.8f + bob)
                    path.lineTo(gx - r * 0.9f, yMid - r * 0.3f + bob)
                    path.close()
                    canvas.drawPath(path, paint)
                    strokePaint.color = Color.parseColor("#FFFBEB")
                    strokePaint.strokeWidth = max(0.8f, 1.5f * pMid)
                    canvas.drawPath(path, strokePaint)
                }

                if (!row.shieldCollected && row.shieldLane >= 0) {
                    val sx = laneToX(row.shieldLane.toFloat(), zMid)
                    val r = max(3f, 11f * pMid)
                    val bob = sin(elapsed * 4.5f + row.index) * 3f * pMid
                    paint.color = Color.parseColor("#38BDF8")
                    canvas.drawCircle(sx, yMid - r * 0.4f + bob, r, paint)
                    strokePaint.color = Color.parseColor("#E0F2FE")
                    strokePaint.strokeWidth = max(1f, 2f * pMid)
                    canvas.drawCircle(sx, yMid - r * 0.4f + bob, r * 1.15f, strokePaint)
                }
            }
        }

        private fun drawBlock3D(canvas: Canvas, lane: Float, z: Float, topColor: Int, frontColor: Int) {
            val p = depthRatio(z)
            val hw = halfWidthAt(z)
            val laneW = (hw * 2f) / LANES
            val cx = laneToX(lane, z)
            val yBase = depthToY(z)
            val w = laneW * 0.78f
            val h = max(4f, 34f * p)
            val d = max(2f, 10f * p)

            // Front face
            paint.color = frontColor
            canvas.drawRect(cx - w * 0.5f, yBase - h, cx + w * 0.5f, yBase, paint)

            // Top face
            paint.color = topColor
            path.reset()
            path.moveTo(cx - w * 0.5f, yBase - h)
            path.lineTo(cx + w * 0.5f, yBase - h)
            path.lineTo(cx + w * 0.42f, yBase - h - d)
            path.lineTo(cx - w * 0.42f, yBase - h - d)
            path.close()
            canvas.drawPath(path, paint)

            strokePaint.color = Color.WHITE
            strokePaint.alpha = 150
            strokePaint.strokeWidth = max(0.8f, 1.5f * p)
            canvas.drawRect(cx - w * 0.5f, yBase - h, cx + w * 0.5f, yBase, strokePaint)
            strokePaint.alpha = 255
        }

        private fun drawBall(canvas: Canvas) {
            val bx = laneToX(lanePos, BALL_Z)
            val by = depthToY(BALL_Z) - BALL_RADIUS * 0.75f

            // Shadow
            paint.color = Color.argb(110, 0, 0, 0)
            rect.set(bx - BALL_RADIUS * 1.1f, by + BALL_RADIUS * 0.55f, bx + BALL_RADIUS * 1.1f, by + BALL_RADIUS * 1.05f)
            canvas.drawOval(rect, paint)

            // Outer cyan glow
            paint.shader = RadialGradient(
                bx, by, BALL_RADIUS * 1.9f,
                Color.argb(130, 0, 245, 255),
                Color.argb(0, 0, 245, 255),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(bx, by, BALL_RADIUS * 1.9f, paint)
            paint.shader = null

            // Shield aura
            if (hasShield) {
                strokePaint.color = Color.parseColor("#38BDF8")
                strokePaint.strokeWidth = 3f
                canvas.drawCircle(bx, by, BALL_RADIUS + 6f + sin(elapsed * 8f) * 1.5f, strokePaint)
            }

            // Ball body
            paint.shader = RadialGradient(
                bx - 5f, by - 6f, BALL_RADIUS * 1.2f,
                Color.parseColor("#B2FEFA"),
                Color.parseColor("#00B4D8"),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(bx, by, BALL_RADIUS, paint)
            paint.shader = null

            // Rolling green stripes clipped to ball
            canvas.save()
            path.reset()
            path.addCircle(bx, by, BALL_RADIUS, Path.Direction.CW)
            canvas.clipPath(path)

            paint.color = Color.parseColor("#22C55E")
            val stripeOffset = ((ballRoll % (PI.toFloat() * 2f)) / (PI.toFloat() * 2f)) * BALL_RADIUS * 2f
            for (k in -1..1) {
                val sy = by - BALL_RADIUS + ((stripeOffset + (k + 1) * BALL_RADIUS) % (BALL_RADIUS * 2f))
                rect.set(bx - BALL_RADIUS, sy - 3.2f, bx + BALL_RADIUS, sy + 3.2f)
                canvas.drawOval(rect, paint)
            }
            canvas.restore()
        }

        private fun drawParticles(canvas: Canvas) {
            for (p in particles) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                paint.color = p.color
                paint.alpha = (alpha * 255).toInt()
                canvas.drawCircle(p.x, p.y, p.size * alpha, paint)
            }
            paint.alpha = 255
        }

        private fun drawHud(canvas: Canvas, palette: ZonePalette) {
            textPaint.color = Color.WHITE
            textPaint.textSize = 24f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("${currentScore()}", 16f, 34f, textPaint)

            textPaint.textSize = 12f
            textPaint.color = Color.parseColor("#E0F2FE")
            canvas.drawText("GEMS $gems   SPD ${"%.1f".format(currentSpeed())}", 16f, 52f, textPaint)

            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.color = palette.rail
            textPaint.textSize = 12f
            canvas.drawText("LV $speedLevel  ${palette.name.uppercase()}", LOGICAL_W - 16f, 30f, textPaint)

            if (hasShield) {
                textPaint.color = Color.parseColor("#38BDF8")
                canvas.drawText("SHIELD ON", LOGICAL_W - 16f, 48f, textPaint)
            } else if (boostTimer > 0f) {
                textPaint.color = Color.parseColor("#4ADE80")
                canvas.drawText("BOOST ${"%.1f".format(boostTimer)}s", LOGICAL_W - 16f, 48f, textPaint)
            }

            if (state == GameState.PLAYING && zoneBannerTimer > 0f) {
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.textSize = 16f
                textPaint.color = Color.argb(
                    (min(1f, zoneBannerTimer) * 230).toInt(),
                    255, 255, 255
                )
                canvas.drawText(palette.name.uppercase(), LOGICAL_W * 0.5f, 108f, textPaint)
            }
        }

        private fun drawOverlay(canvas: Canvas, title: String, subtitle: String, cta: String) {
            paint.color = Color.argb(165, 10, 6, 20)
            canvas.drawRect(0f, 0f, LOGICAL_W, LOGICAL_H, paint)

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.color = Color.parseColor("#00F5FF")
            textPaint.textSize = 34f
            canvas.drawText(title, LOGICAL_W * 0.5f, LOGICAL_H * 0.42f, textPaint)

            textPaint.color = Color.WHITE
            textPaint.textSize = 14f
            canvas.drawText(subtitle, LOGICAL_W * 0.5f, LOGICAL_H * 0.48f, textPaint)

            textPaint.color = Color.parseColor("#FFD700")
            textPaint.textSize = 16f
            canvas.drawText(cta, LOGICAL_W * 0.5f, LOGICAL_H * 0.56f, textPaint)
        }
    }
}
