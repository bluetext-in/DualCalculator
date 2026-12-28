package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class ArrowDuelView(
    context: Context,
    private val gameKey: String = "arrow_duel",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private val gameCanvas = DuelCanvasView(context)

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.parseColor("#1e293b"))
        addView(
            gameCanvas,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        gameCanvas.releaseResources()
    }

    private enum class Phase {
        PLAYER_AIM,
        ARROW_FLYING,
        AI_THINK,
        AI_AIM,
        ROUND_OVER,
        MATCH_OVER
    }

    private data class Cloud(var x: Float, val y: Float, val scale: Float, val speed: Float)

    private data class Arrow(
        var x: Float = 0f,
        var y: Float = 0f,
        var vx: Float = 0f,
        var vy: Float = 0f,
        var active: Boolean = false,
        var ownerLeft: Boolean = true,
        val trail: ArrayList<Pair<Float, Float>> = ArrayList()
    )

    private data class FloatingText(
        val text: String,
        var x: Float,
        var y: Float,
        val color: Int,
        var life: Float,
        val maxLife: Float
    )

    private data class Archer(
        val isLeft: Boolean,
        var x: Float,
        var groundY: Float,
        var hp: Int = 100,
        var roundsWon: Int = 0,
        var aimAngle: Float = 0f, // radians
        var aimPower: Float = 0f, // 0..1
        var hitFlash: Float = 0f
    ) {
        val color: Int = if (isLeft) Color.parseColor("#2f7bff") else Color.parseColor("#ff4d6d")
        val bowX: Float get() = x + if (isLeft) 14f else -14f
        val bowY: Float get() = groundY - 42f
        val headY: Float get() = groundY - 62f
        val headRadius: Float get() = 11f

        fun headRect(): RectF = RectF(x - 12f, groundY - 73f, x + 12f, groundY - 50f)
        fun bodyRect(): RectF = RectF(x - 13f, groundY - 50f, x + 13f, groundY - 24f)
        fun legRect(): RectF = RectF(x - 14f, groundY - 24f, x + 14f, groundY)
    }

    private inner class DuelCanvasView(context: Context) : View(context) {

        private val worldW = 960f
        private val worldH = 540f
        private val gravity = 520f
        private val maxArrowSpeed = 880f
        private val maxDragDist = 140f

        private var scaleFactor = 1f
        private var offsetX = 0f
        private var offsetY = 0f

        private var lastFrameMs = 0L
        private var toneGen: ToneGenerator? = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (_: Exception) {
            null
        }

        // World state
        private val terrainY = FloatArray(worldW.toInt() + 1)
        private val terrainPath = Path()
        private val farHillsPath = Path()
        private val clouds = ArrayList<Cloud>()
        private val floatingTexts = ArrayList<FloatingText>()
        private val arrow = Arrow()

        private val leftArcher = Archer(isLeft = true, x = 135f, groundY = 380f)
        private val rightArcher = Archer(isLeft = false, x = 825f, groundY = 380f)

        private var phase = Phase.PLAYER_AIM
        private var roundNumber = 1
        private var shotCount = 0
        private var wind = 0f // px/s^2 horizontal accel
        private var currentTurnLeft = true
        private var matchScore = 0
        private var roundBanner = ""
        private var phaseTimer = 0f

        // Dragging state
        private var isDragging = false
        private var dragStartX = 0f
        private var dragStartY = 0f
        private var dragCurX = 0f
        private var dragCurY = 0f

        // AI state
        private var aiStartAngle = (PI - 0.55).toFloat()
        private var aiStartPower = 0.5f
        private var aiTargetAngle = (PI - 0.65).toFloat()
        private var aiTargetPower = 0.72f

        // Paints
        private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#fff2a8") }
        private val sunGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 255, 240, 150) }
        private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 255, 255, 255) }
        private val hillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7bc49d") }
        private val groundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#47a447") }
        private val grassTopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#66c455")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        private val aimDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, 255, 255, 255)
            style = Paint.Style.FILL
        }
        private val dragLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 255, 255, 255)
            strokeWidth = 2.5f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
        }
        private val hudBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 15, 23, 42)
        }

        init {
            skyPaint.shader = LinearGradient(
                0f, 0f, 0f, worldH,
                Color.parseColor("#5ec8ff"),
                Color.parseColor("#d8f3ff"),
                Shader.TileMode.CLAMP
            )
            initClouds()
            generateTerrain()
            shiftWind()
            lastFrameMs = SystemClock.uptimeMillis()
        }

        fun releaseResources() {
            try {
                toneGen?.release()
            } catch (_: Exception) {
            }
            toneGen = null
        }

        private fun playTone(tone: Int, durationMs: Int) {
            if (!isSoundOn()) return
            try {
                toneGen?.startTone(tone, durationMs)
            } catch (_: Exception) {
            }
        }

        private fun initClouds() {
            clouds.clear()
            clouds.add(Cloud(110f, 80f, 1.0f, 14f))
            clouds.add(Cloud(320f, 60f, 0.85f, 10f))
            clouds.add(Cloud(540f, 95f, 1.2f, 18f))
            clouds.add(Cloud(740f, 70f, 0.9f, 12f))
            clouds.add(Cloud(880f, 110f, 0.75f, 16f))
        }

        private fun generateTerrain() {
            val baseLeft = 365f + Random.nextFloat() * 45f
            val baseRight = 365f + Random.nextFloat() * 45f
            val valleyDepth = 55f + Random.nextFloat() * 60f
            val valleyCenter = 430f + Random.nextFloat() * 100f
            val valleyWidth = 150f + Random.nextFloat() * 80f

            for (i in 0..worldW.toInt()) {
                val x = i.toFloat()
                val t = x / worldW
                val base = baseLeft * (1f - t) + baseRight * t
                val dist = (x - valleyCenter) / valleyWidth
                val dip = valleyDepth * kotlin.math.exp(-dist * dist * 2.2f)
                val ripple = sin(x * 0.025f) * 4f
                terrainY[i] = (base + dip + ripple).coerceIn(330f, 505f)
            }

            terrainPath.reset()
            terrainPath.moveTo(0f, worldH)
            for (i in 0..worldW.toInt() step 4) {
                terrainPath.lineTo(i.toFloat(), terrainY[i])
            }
            terrainPath.lineTo(worldW, terrainY[worldW.toInt()])
            terrainPath.lineTo(worldW, worldH)
            terrainPath.close()

            farHillsPath.reset()
            farHillsPath.moveTo(0f, worldH)
            val hillSeed = Random.nextFloat() * 6f
            for (i in 0..worldW.toInt() step 16) {
                val x = i.toFloat()
                val y = 315f - sin(x * 0.008f + hillSeed) * 42f - cos(x * 0.017f) * 18f
                farHillsPath.lineTo(x, y)
            }
            farHillsPath.lineTo(worldW, worldH)
            farHillsPath.close()

            leftArcher.x = 120f + Random.nextFloat() * 45f
            rightArcher.x = 795f + Random.nextFloat() * 45f
            leftArcher.groundY = getGroundY(leftArcher.x)
            rightArcher.groundY = getGroundY(rightArcher.x)
        }

        private fun getGroundY(x: Float): Float {
            val idx = x.toInt().coerceIn(0, worldW.toInt())
            return terrainY[idx]
        }

        private fun shiftWind() {
            wind = (Random.nextFloat() * 2f - 1f) * 110f
        }

        private fun startNewRound() {
            leftArcher.hp = 100
            rightArcher.hp = 100
            leftArcher.hitFlash = 0f
            rightArcher.hitFlash = 0f
            leftArcher.aimAngle = -0.55f
            leftArcher.aimPower = 0f
            rightArcher.aimAngle = (PI + 0.55).toFloat()
            rightArcher.aimPower = 0f
            arrow.active = false
            arrow.trail.clear()
            floatingTexts.clear()
            generateTerrain()
            shiftWind()
            currentTurnLeft = (roundNumber % 2 == 1)
            if (currentTurnLeft) {
                phase = Phase.PLAYER_AIM
            } else {
                phase = Phase.AI_THINK
                phaseTimer = 0.7f
            }
        }

        private fun restartMatch() {
            leftArcher.roundsWon = 0
            rightArcher.roundsWon = 0
            roundNumber = 1
            shotCount = 0
            matchScore = 0
            startNewRound()
        }

        private fun fireArrow(fromLeft: Boolean, angle: Float, power: Float) {
            val shooter = if (fromLeft) leftArcher else rightArcher
            val speed = maxArrowSpeed * power.coerceIn(0.18f, 1f)
            arrow.x = shooter.bowX
            arrow.y = shooter.bowY
            arrow.vx = cos(angle) * speed
            arrow.vy = sin(angle) * speed
            arrow.ownerLeft = fromLeft
            arrow.active = true
            arrow.trail.clear()
            phase = Phase.ARROW_FLYING
            shotCount++
            playTone(ToneGenerator.TONE_PROP_BEEP, 80)
        }

        private fun beginAiTurn() {
            phase = Phase.AI_THINK
            phaseTimer = 0.7f
            aiStartAngle = rightArcher.aimAngle
            aiStartPower = 0.45f
        }

        private fun computeAiShot() {
            val dx = leftArcher.x - rightArcher.bowX // negative
            val dy = (leftArcher.groundY - 40f) - rightArcher.bowY
            val dist = abs(dx)
            val elev = (36f + Random.nextFloat() * 14f) * (PI / 180.0).toFloat()
            // Approximate ballistic speed ignoring wind slightly, then small wind nudge
            val sin2 = max(0.35f, sin(2f * elev))
            var speed = sqrt((gravity * dist) / sin2)
            // Adjust lightly for height difference and wind
            speed += dy * 0.25f
            speed += wind * 0.35f // wind pushes right when positive, so shooting left needs more speed
            // Human-like inaccuracy
            val angleErr = (Random.nextFloat() - 0.5f) * 0.09f
            val powerErr = (Random.nextFloat() - 0.5f) * 0.12f

            aiTargetAngle = (PI.toFloat() + elev) + angleErr
            aiTargetPower = (speed / maxArrowSpeed + powerErr).coerceIn(0.4f, 0.96f)
        }

        private fun onTurnFinished() {
            if (shotCount % 4 == 0) {
                shiftWind()
                spawnText("WIND SHIFT!", worldW / 2f, 120f, Color.parseColor("#fef08a"), 1.2f)
            }
            if (leftArcher.hp <= 0 || rightArcher.hp <= 0) {
                val playerWonRound = rightArcher.hp <= 0
                if (playerWonRound) {
                    leftArcher.roundsWon++
                    matchScore += 100 + leftArcher.hp
                    roundBanner = "YOU WIN ROUND $roundNumber"
                    playTone(ToneGenerator.TONE_PROP_ACK, 260)
                } else {
                    rightArcher.roundsWon++
                    roundBanner = "CPU WINS ROUND $roundNumber"
                    playTone(ToneGenerator.TONE_PROP_NACK, 260)
                }

                if (leftArcher.roundsWon >= 2 || rightArcher.roundsWon >= 2) {
                    phase = Phase.MATCH_OVER
                    phaseTimer = 0f
                    if (leftArcher.roundsWon >= 2) {
                        roundBanner = "VICTORY! TAP TO REPLAY"
                        onScore(gameKey, matchScore)
                    } else {
                        roundBanner = "DEFEAT! TAP TO REPLAY"
                        onScore(gameKey, matchScore)
                    }
                } else {
                    phase = Phase.ROUND_OVER
                    phaseTimer = 2.0f
                }
                return
            }

            currentTurnLeft = !currentTurnLeft
            if (currentTurnLeft) {
                phase = Phase.PLAYER_AIM
            } else {
                beginAiTurn()
            }
        }

        private fun spawnText(text: String, x: Float, y: Float, color: Int, duration: Float = 1.0f) {
            floatingTexts.add(FloatingText(text, x, y, color, duration, duration))
        }

        private fun update(dt: Float) {
            // Clouds drift
            for (c in clouds) {
                c.x += (c.speed + wind * 0.18f) * dt
                if (c.x > worldW + 90f) c.x = -90f
                if (c.x < -90f) c.x = worldW + 90f
            }

            // Hit flash decay
            if (leftArcher.hitFlash > 0f) leftArcher.hitFlash = max(0f, leftArcher.hitFlash - dt * 3f)
            if (rightArcher.hitFlash > 0f) rightArcher.hitFlash = max(0f, rightArcher.hitFlash - dt * 3f)

            // Floating texts
            val iter = floatingTexts.iterator()
            while (iter.hasNext()) {
                val ft = iter.next()
                ft.life -= dt
                ft.y -= 28f * dt
                if (ft.life <= 0f) iter.remove()
            }

            when (phase) {
                Phase.ARROW_FLYING -> updateArrow(dt)
                Phase.AI_THINK -> {
                    phaseTimer -= dt
                    if (phaseTimer <= 0f) {
                        computeAiShot()
                        phase = Phase.AI_AIM
                        phaseTimer = 0.6f
                    }
                }
                Phase.AI_AIM -> {
                    phaseTimer -= dt
                    val t = (1f - (phaseTimer / 0.6f)).coerceIn(0f, 1f)
                    val ease = 1f - (1f - t).pow(3)
                    rightArcher.aimAngle = aiStartAngle + (aiTargetAngle - aiStartAngle) * ease
                    rightArcher.aimPower = aiStartPower + (aiTargetPower - aiStartPower) * ease
                    if (phaseTimer <= 0f) {
                        fireArrow(false, aiTargetAngle, aiTargetPower)
                    }
                }
                Phase.ROUND_OVER -> {
                    phaseTimer -= dt
                    if (phaseTimer <= 0f) {
                        roundNumber++
                        startNewRound()
                    }
                }
                else -> {}
            }
        }

        private fun updateArrow(dt: Float) {
            if (!arrow.active) return
            arrow.vx += wind * dt
            arrow.vy += gravity * dt
            arrow.x += arrow.vx * dt
            arrow.y += arrow.vy * dt

            arrow.trail.add(Pair(arrow.x, arrow.y))
            if (arrow.trail.size > 18) arrow.trail.removeAt(0)

            // Check hit against target archer
            val target = if (arrow.ownerLeft) rightArcher else leftArcher
            val headHit = target.headRect().contains(arrow.x, arrow.y)
            val bodyHit = target.bodyRect().contains(arrow.x, arrow.y)
            val legHit = target.legRect().contains(arrow.x, arrow.y)

            if (headHit || bodyHit || legHit) {
                val (dmg, label, color) = when {
                    headHit -> Triple(50, "HEADSHOT -50", Color.parseColor("#facc15"))
                    bodyHit -> Triple(30, "-30", Color.parseColor("#fb923c"))
                    else -> Triple(15, "LEG -15", Color.parseColor("#f87171"))
                }
                target.hp = max(0, target.hp - dmg)
                target.hitFlash = 1f
                if (arrow.ownerLeft) matchScore += dmg * (if (headHit) 2 else 1)
                spawnText(label, target.x, target.groundY - 82f, color, 1.15f)
                playTone(
                    if (headHit) ToneGenerator.TONE_SUP_PIP else ToneGenerator.TONE_PROP_BEEP2,
                    if (headHit) 180 else 110
                )
                arrow.active = false
                onTurnFinished()
                return
            }

            // Out of bounds or ground hit
            if (arrow.x < -30f || arrow.x > worldW + 30f || arrow.y > worldH + 30f) {
                arrow.active = false
                onTurnFinished()
                return
            }
            if (arrow.x in 0f..worldW && arrow.y >= getGroundY(arrow.x)) {
                arrow.active = false
                spawnText("MISS", arrow.x, arrow.y - 18f, Color.WHITE, 0.8f)
                onTurnFinished()
            }
        }

        private fun screenToWorldX(sx: Float): Float = (sx - offsetX) / scaleFactor
        private fun screenToWorldY(sy: Float): Float = (sy - offsetY) / scaleFactor

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val wx = screenToWorldX(event.x)
            val wy = screenToWorldY(event.y)

            if (phase == Phase.MATCH_OVER && event.actionMasked == MotionEvent.ACTION_DOWN) {
                restartMatch()
                invalidate()
                return true
            }

            if (phase != Phase.PLAYER_AIM) return true

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    isDragging = true
                    dragStartX = wx
                    dragStartY = wy
                    dragCurX = wx
                    dragCurY = wy
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (isDragging) {
                        dragCurX = wx
                        dragCurY = wy
                        val pullX = dragStartX - dragCurX
                        val pullY = dragStartY - dragCurY
                        val dist = hypot(pullX, pullY).coerceAtMost(maxDragDist)
                        leftArcher.aimPower = (dist / maxDragDist).coerceIn(0f, 1f)
                        if (dist > 6f) {
                            leftArcher.aimAngle = atan2(pullY, pullX)
                        }
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isDragging) {
                        isDragging = false
                        val pullX = dragStartX - dragCurX
                        val pullY = dragStartY - dragCurY
                        val dist = hypot(pullX, pullY)
                        if (dist > 14f) {
                            val power = (dist.coerceAtMost(maxDragDist) / maxDragDist).coerceIn(0.18f, 1f)
                            val angle = atan2(pullY, pullX)
                            leftArcher.aimAngle = angle
                            leftArcher.aimPower = power
                            fireArrow(true, angle, power)
                        }
                    }
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val now = SystemClock.uptimeMillis()
            val dt = ((now - lastFrameMs) / 1000f).coerceIn(0f, 0.05f)
            lastFrameMs = now
            update(dt)

            val vw = width.toFloat()
            val vh = height.toFloat()
            if (vw <= 0f || vh <= 0f) return

            scaleFactor = min(vw / worldW, vh / worldH)
            offsetX = (vw - worldW * scaleFactor) / 2f
            offsetY = (vh - worldH * scaleFactor) / 2f

            canvas.drawColor(Color.parseColor("#0f172a"))
            canvas.save()
            canvas.translate(offsetX, offsetY)
            canvas.scale(scaleFactor, scaleFactor)
            canvas.clipRect(0f, 0f, worldW, worldH)

            drawBackground(canvas)
            drawArcher(canvas, leftArcher)
            drawArcher(canvas, rightArcher)
            if (phase == Phase.PLAYER_AIM && isDragging && leftArcher.aimPower > 0.1f) {
                drawAimPreview(canvas)
            }
            if (arrow.active) {
                drawArrow(canvas)
            }
            drawFloatingTexts(canvas)
            drawHud(canvas)

            canvas.restore()
            postInvalidateOnAnimation()
        }

        private fun drawBackground(canvas: Canvas) {
            canvas.drawRect(0f, 0f, worldW, worldH, skyPaint)

            // Sun
            canvas.drawCircle(780f, 92f, 52f, sunGlowPaint)
            canvas.drawCircle(780f, 92f, 32f, sunPaint)

            // Drifting clouds
            for (c in clouds) {
                val r = 20f * c.scale
                canvas.drawCircle(c.x, c.y, r, cloudPaint)
                canvas.drawCircle(c.x - r * 0.9f, c.y + r * 0.2f, r * 0.78f, cloudPaint)
                canvas.drawCircle(c.x + r * 0.95f, c.y + r * 0.22f, r * 0.82f, cloudPaint)
            }

            // Far hills
            canvas.drawPath(farHillsPath, hillPaint)

            // Ground & grass top
            canvas.drawPath(terrainPath, groundPaint)
            for (i in 0 until worldW.toInt() step 8) {
                canvas.drawLine(
                    i.toFloat(), terrainY[i],
                    (i + 8).toFloat(), terrainY[min(i + 8, worldW.toInt())],
                    grassTopPaint
                )
            }
        }

        private fun drawArcher(canvas: Canvas, a: Archer) {
            val baseColor = if (a.hitFlash > 0.2f) Color.WHITE else a.color
            val x = a.x
            val gy = a.groundY

            // Shadow
            fillPaint.color = Color.argb(60, 0, 0, 0)
            canvas.drawOval(x - 16f, gy - 4f, x + 16f, gy + 5f, fillPaint)

            // Legs
            strokePaint.color = Color.parseColor("#1e293b")
            strokePaint.strokeWidth = 6f
            canvas.drawLine(x - 6f, gy - 24f, x - 9f, gy, strokePaint)
            canvas.drawLine(x + 6f, gy - 24f, x + 9f, gy, strokePaint)

            // Body
            fillPaint.color = baseColor
            canvas.drawRoundRect(x - 11f, gy - 50f, x + 11f, gy - 22f, 6f, 6f, fillPaint)

            // Head
            fillPaint.color = if (a.hitFlash > 0.2f) Color.WHITE else Color.parseColor("#fde2c4")
            canvas.drawCircle(x, a.headY, a.headRadius, fillPaint)

            // Hood / cap
            fillPaint.color = baseColor
            canvas.drawArc(x - 12f, a.headY - 12f, x + 12f, a.headY + 12f, 180f, 180f, true, fillPaint)

            // Bow
            val bx = a.bowX
            val by = a.bowY
            canvas.save()
            canvas.translate(bx, by)
            val drawAngleDeg = Math.toDegrees(a.aimAngle.toDouble()).toFloat()
            canvas.rotate(drawAngleDeg)
            strokePaint.color = Color.parseColor("#78350f")
            strokePaint.strokeWidth = 3.5f
            canvas.drawArc(-10f, -20f, 14f, 20f, -75f, 150f, false, strokePaint)
            strokePaint.color = Color.parseColor("#e2e8f0")
            strokePaint.strokeWidth = 1.5f
            val pullOffset = if ((a.isLeft && isDragging) || (!a.isLeft && phase == Phase.AI_AIM)) -a.aimPower * 12f else 0f
            canvas.drawLine(2f, -19f, pullOffset, 0f, strokePaint)
            canvas.drawLine(pullOffset, 0f, 2f, 19f, strokePaint)
            canvas.restore()
        }

        private fun drawAimPreview(canvas: Canvas) {
            canvas.drawLine(dragStartX, dragStartY, dragCurX, dragCurY, dragLinePaint)

            val speed = maxArrowSpeed * leftArcher.aimPower.coerceIn(0.18f, 1f)
            val vx = cos(leftArcher.aimAngle) * speed
            val vy = sin(leftArcher.aimAngle) * speed
            val startX = leftArcher.bowX
            val startY = leftArcher.bowY

            // Dotted aim preview (intentionally ignores wind)
            for (i in 1..14) {
                val t = i * 0.085f
                val px = startX + vx * t
                val py = startY + vy * t + 0.5f * gravity * t * t
                if (px > worldW || py > worldH) break
                val alpha = (230 - i * 13).coerceAtLeast(45)
                aimDotPaint.alpha = alpha
                canvas.drawCircle(px, py, 3.6f - i * 0.12f, aimDotPaint)
            }
        }

        private fun drawArrow(canvas: Canvas) {
            // Trail
            strokePaint.color = Color.argb(120, 255, 255, 255)
            strokePaint.strokeWidth = 2f
            for (i in 1 until arrow.trail.size) {
                val p1 = arrow.trail[i - 1]
                val p2 = arrow.trail[i]
                canvas.drawLine(p1.first, p1.second, p2.first, p2.second, strokePaint)
            }

            val angle = atan2(arrow.vy, arrow.vx)
            canvas.save()
            canvas.translate(arrow.x, arrow.y)
            canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
            strokePaint.color = Color.parseColor("#3f2e1d")
            strokePaint.strokeWidth = 3f
            canvas.drawLine(-16f, 0f, 10f, 0f, strokePaint)
            // Tip
            fillPaint.color = Color.parseColor("#e2e8f0")
            val tip = Path().apply {
                moveTo(14f, 0f)
                lineTo(6f, -4f)
                lineTo(6f, 4f)
                close()
            }
            canvas.drawPath(tip, fillPaint)
            // Fletching
            fillPaint.color = if (arrow.ownerLeft) leftArcher.color else rightArcher.color
            canvas.drawRect(-18f, -3f, -12f, 3f, fillPaint)
            canvas.restore()
        }

        private fun drawFloatingTexts(canvas: Canvas) {
            textPaint.textSize = 20f
            for (ft in floatingTexts) {
                val alpha = ((ft.life / ft.maxLife) * 255).toInt().coerceIn(0, 255)
                textPaint.color = ft.color
                textPaint.alpha = alpha
                canvas.drawText(ft.text, ft.x, ft.y, textPaint)
            }
            textPaint.alpha = 255
        }

        private fun drawHud(canvas: Canvas) {
            // Left health bar
            drawHealthBar(canvas, 28f, 22f, 260f, 22f, leftArcher, true)
            // Right health bar
            drawHealthBar(canvas, worldW - 288f, 22f, 260f, 22f, rightArcher, false)

            // Wind panel in center
            val wx = worldW / 2f - 78f
            canvas.drawRoundRect(wx, 18f, wx + 156f, 56f, 12f, 12f, hudBgPaint)
            textPaint.color = Color.WHITE
            textPaint.textSize = 14f
            val windStrength = abs(wind / 10f).toInt()
            val windArrow = when {
                wind > 8f -> "WIND  →  $windStrength"
                wind < -8f -> "WIND  ←  $windStrength"
                else -> "WIND  CALM"
            }
            canvas.drawText(windArrow, worldW / 2f, 42f, textPaint)

            // Round pips
            drawRoundPips(canvas, 28f, 56f, leftArcher.roundsWon, leftArcher.color, true)
            drawRoundPips(canvas, worldW - 28f, 56f, rightArcher.roundsWon, rightArcher.color, false)

            // Status / banners
            if (phase == Phase.PLAYER_AIM && !isDragging) {
                textPaint.color = Color.argb(220, 255, 255, 255)
                textPaint.textSize = 16f
                canvas.drawText("Drag back anywhere to aim & release to shoot", worldW / 2f, worldH - 22f, textPaint)
            } else if (phase == Phase.ROUND_OVER || phase == Phase.MATCH_OVER) {
                canvas.drawRoundRect(worldW / 2f - 210f, worldH / 2f - 44f, worldW / 2f + 210f, worldH / 2f + 44f, 16f, 16f, hudBgPaint)
                textPaint.color = Color.WHITE
                textPaint.textSize = 26f
                canvas.drawText(roundBanner, worldW / 2f, worldH / 2f + 9f, textPaint)
            }
        }

        private fun drawHealthBar(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, a: Archer, alignLeft: Boolean) {
            canvas.drawRoundRect(x, y, x + w, y + h, 10f, 10f, hudBgPaint)
            val pct = (a.hp / 100f).coerceIn(0f, 1f)
            val fw = (w - 6f) * pct
            fillPaint.color = a.color
            if (alignLeft) {
                canvas.drawRoundRect(x + 3f, y + 3f, x + 3f + fw, y + h - 3f, 8f, 8f, fillPaint)
            } else {
                canvas.drawRoundRect(x + w - 3f - fw, y + 3f, x + w - 3f, y + h - 3f, 8f, 8f, fillPaint)
            }
            textPaint.color = Color.WHITE
            textPaint.textSize = 13f
            val label = if (alignLeft) "YOU  ${a.hp}" else "${a.hp}  CPU"
            canvas.drawText(label, x + w / 2f, y + 16f, textPaint)
        }

        private fun drawRoundPips(canvas: Canvas, startX: Float, y: Float, won: Int, color: Int, alignLeft: Boolean) {
            for (i in 0 until 2) {
                val cx = if (alignLeft) startX + 12f + i * 24f else startX - 12f - i * 24f
                fillPaint.color = if (i < won) color else Color.argb(120, 255, 255, 255)
                canvas.drawCircle(cx, y, 7f, fillPaint)
                strokePaint.color = Color.argb(180, 15, 23, 42)
                strokePaint.strokeWidth = 2f
                canvas.drawCircle(cx, y, 7f, strokePaint)
            }
        }
    }
}
