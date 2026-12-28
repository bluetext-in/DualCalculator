package `in`.bluetext.dualcalculator.games

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class AsteroidsFieldView(
    context: Context,
    private val gameKey: String = "asteroids",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    data class Ship(
        var x: Float = WORLD_W / 2f,
        var y: Float = WORLD_H / 2f,
        var vx: Float = 0f,
        var vy: Float = 0f,
        var angle: Float = (-PI / 2.0).toFloat(),
        var shieldTimer: Float = 2f
    )

    data class Bullet(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Float = 1.1f
    )

    data class Rock(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var r: Float
    )

    data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Float,
        var maxLife: Float,
        val color: Int
    )

    private val handler = Handler(Looper.getMainLooper())
    private val toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }

    private var running = false
    private var gameOver = false
    private var lastFrameMs = 0L

    private var score = 0
    private var lives = 3
    private var level = 1
    private var shieldsLeft = 2
    private var blastsLeft = 1

    private var ship = Ship()
    private val bullets = mutableListOf<Bullet>()
    private val rocks = mutableListOf<Rock>()
    private val particles = mutableListOf<Particle>()

    private var rotLeftHeld = false
    private var rotRightHeld = false
    private var thrustHeld = false
    private var fireHeld = false
    private var fireCooldown = 0f

    private var shakeTimer = 0f
    private var shakeMagnitude = 0f
    private var hitstopTimer = 0f
    private var blastWaveTimer = 0f
    private var blastWaveX = 0f
    private var blastWaveY = 0f
    private var animTime = 0f

    private val hudText = TextView(context)
    private val arenaView = ArenaView(context)
    private val shieldBtn = Button(context)
    private val blastBtn = Button(context)
    private val restartBtn = Button(context)

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            val now = System.currentTimeMillis()
            val dt = ((now - lastFrameMs) / 1000f).coerceIn(0f, 0.05f)
            lastFrameMs = now
            update(dt)
            arenaView.invalidate()
            handler.postDelayed(this, 16L)
        }
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.parseColor("#181926"))
        val pad = dp(8)
        setPadding(pad, pad, pad, pad)

        // HUD
        hudText.apply {
            setTextColor(Color.parseColor("#f8f8f2"))
            textSize = 14f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(6))
        }
        addView(hudText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        // 600x450 logical arena (aspect ratio 4:3)
        addView(arenaView, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))

        // Booster & restart row
        val boosterRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(2))
        }
        styleButton(shieldBtn, "SHIELD (2)", "#8be9fd", "#181926")
        shieldBtn.setOnClickListener { activateShield() }
        styleButton(blastBtn, "BLAST (1)", "#ffb86c", "#181926")
        blastBtn.setOnClickListener { activateBlast() }
        styleButton(restartBtn, "RESTART", "#ff5555", "#f8f8f2")
        restartBtn.setOnClickListener { resetGame() }

        val bParams = LayoutParams(0, dp(42), 1f).apply { setMargins(dp(3), 0, dp(3), 0) }
        boosterRow.addView(shieldBtn, bParams)
        boosterRow.addView(blastBtn, LayoutParams(0, dp(42), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        boosterRow.addView(restartBtn, LayoutParams(0, dp(42), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        addView(boosterRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        // Multi-touch controls row
        val ctrlRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(2))
        }
        val leftBtn = makeHoldButton("LEFT", "#44475a") { rotLeftHeld = it }
        val thrustBtn = makeHoldButton("THRUST", "#50fa7b", "#181926") { thrustHeld = it }
        val rightBtn = makeHoldButton("RIGHT", "#44475a") { rotRightHeld = it }
        val fireBtn = makeHoldButton("FIRE", "#ff79c6", "#181926") { fireHeld = it }

        ctrlRow.addView(leftBtn, LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        ctrlRow.addView(thrustBtn, LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        ctrlRow.addView(rightBtn, LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        ctrlRow.addView(fireBtn, LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        addView(ctrlRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        resetGame()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun makeHoldButton(
        label: String,
        bgHex: String,
        fgHex: String = "#f8f8f2",
        onHold: (Boolean) -> Unit
    ): Button {
        return Button(context).apply {
            styleButton(this, label, bgHex, fgHex)
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                        onHold(true)
                        v.alpha = 0.7f
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                        onHold(false)
                        v.alpha = 1f
                        true
                    }
                    else -> true
                }
            }
        }
    }

    private fun styleButton(btn: Button, label: String, bgHex: String, fgHex: String) {
        btn.text = label
        btn.textSize = 11f
        btn.isAllCaps = true
        btn.typeface = Typeface.MONOSPACE
        btn.setTextColor(Color.parseColor(fgHex))
        btn.setBackgroundColor(Color.parseColor(bgHex))
        btn.setPadding(dp(2), dp(2), dp(2), dp(2))
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        running = true
        lastFrameMs = System.currentTimeMillis()
        handler.post(frameRunnable)
    }

    override fun onDetachedFromWindow() {
        running = false
        handler.removeCallbacks(frameRunnable)
        toneGenerator?.release()
        super.onDetachedFromWindow()
    }

    private fun resetGame() {
        score = 0
        lives = 3
        level = 1
        shieldsLeft = 2
        blastsLeft = 1
        gameOver = false
        hitstopTimer = 0f
        shakeTimer = 0f
        blastWaveTimer = 0f
        bullets.clear()
        particles.clear()
        ship = Ship(shieldTimer = 2f)
        spawnWave()
        updateHud()
    }

    private fun spawnWave() {
        rocks.clear()
        val count = min(4 + level, 12)
        repeat(count) {
            var rx: Float
            var ry: Float
            do {
                rx = Random.nextFloat() * WORLD_W
                ry = Random.nextFloat() * WORLD_H
            } while (hypot(rx - ship.x, ry - ship.y) < 110f)
            val ang = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 42f + Random.nextFloat() * 38f + level * 6f
            rocks.add(Rock(rx, ry, cos(ang) * speed, sin(ang) * speed, 36f))
        }
    }

    private fun activateShield() {
        if (gameOver || shieldsLeft <= 0) return
        shieldsLeft--
        ship.shieldTimer = maxOf(ship.shieldTimer, 4f)
        playTone(ToneGenerator.TONE_PROP_ACK, 120)
        updateHud()
    }

    private fun activateBlast() {
        if (gameOver || blastsLeft <= 0) return
        blastsLeft--
        blastWaveX = ship.x
        blastWaveY = ship.y
        blastWaveTimer = 0.45f
        shakeTimer = 0.25f
        shakeMagnitude = 8f
        hitstopTimer = 0.05f
        playTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 160)

        val it = rocks.iterator()
        while (it.hasNext()) {
            val rock = it.next()
            val d = hypot(rock.x - ship.x, rock.y - ship.y)
            if (d <= 150f + rock.r) {
                scoreRock(rock)
                spawnBurst(rock.x, rock.y, Color.parseColor("#ffb86c"), 10)
                it.remove()
            }
        }
        if (rocks.isEmpty()) {
            level++
            spawnWave()
        }
        updateHud()
    }

    private fun scoreRock(rock: Rock) {
        val pts = when {
            rock.r > 30f -> 20
            rock.r > 15f -> 50
            else -> 100
        }
        score += pts
        onScore(gameKey, score)
    }

    private fun spawnBurst(x: Float, y: Float, color: Int, count: Int) {
        repeat(count) {
            val ang = Random.nextFloat() * (2f * PI.toFloat())
            val spd = 35f + Random.nextFloat() * 140f
            val life = 0.25f + Random.nextFloat() * 0.45f
            particles.add(Particle(x, y, cos(ang) * spd, sin(ang) * spd, life, life, color))
        }
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
        }
    }

    private fun wrap(v: Float, max: Float): Float {
        var out = v % max
        if (out < 0f) out += max
        return out
    }

    private fun updateHud() {
        hudText.text = "SCORE $score   LIVES $lives   LVL $level" + if (gameOver) "   GAME OVER" else ""
        shieldBtn.text = "SHIELD ($shieldsLeft)"
        shieldBtn.isEnabled = !gameOver && shieldsLeft > 0
        blastBtn.text = "BLAST ($blastsLeft)"
        blastBtn.isEnabled = !gameOver && blastsLeft > 0
    }

    private fun update(dt: Float) {
        animTime += dt
        if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
        if (blastWaveTimer > 0f) blastWaveTimer = (blastWaveTimer - dt).coerceAtLeast(0f)

        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
            return
        }

        // Particles update even after game over
        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.x = wrap(p.x + p.vx * dt, WORLD_W)
            p.y = wrap(p.y + p.vy * dt, WORLD_H)
            p.life -= dt
            if (p.life <= 0f) pIt.remove()
        }

        if (gameOver) return

        // Ship controls
        val rotSpeed = 3.6f
        if (rotLeftHeld) ship.angle -= rotSpeed * dt
        if (rotRightHeld) ship.angle += rotSpeed * dt
        if (thrustHeld) {
            val thrust = 260f
            ship.vx += cos(ship.angle) * thrust * dt
            ship.vy += sin(ship.angle) * thrust * dt
        }
        val drag = 0.992f
        ship.vx *= drag
        ship.vy *= drag
        ship.x = wrap(ship.x + ship.vx * dt, WORLD_W)
        ship.y = wrap(ship.y + ship.vy * dt, WORLD_H)
        if (ship.shieldTimer > 0f) ship.shieldTimer = (ship.shieldTimer - dt).coerceAtLeast(0f)

        // Firing
        fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
        if (fireHeld && fireCooldown <= 0f) {
            fireCooldown = 0.16f
            val bx = ship.x + cos(ship.angle) * 16f
            val by = ship.y + sin(ship.angle) * 16f
            val bSpeed = 420f
            bullets.add(Bullet(bx, by, ship.vx + cos(ship.angle) * bSpeed, ship.vy + sin(ship.angle) * bSpeed))
            playTone(ToneGenerator.TONE_PROP_BEEP, 35)
        }

        // Bullets
        val bIt = bullets.iterator()
        while (bIt.hasNext()) {
            val b = bIt.next()
            b.x = wrap(b.x + b.vx * dt, WORLD_W)
            b.y = wrap(b.y + b.vy * dt, WORLD_H)
            b.life -= dt
            if (b.life <= 0f) bIt.remove()
        }

        // Rocks
        for (rock in rocks) {
            rock.x = wrap(rock.x + rock.vx * dt, WORLD_W)
            rock.y = wrap(rock.y + rock.vy * dt, WORLD_H)
        }

        // Bullet-Rock collisions
        val newRocks = mutableListOf<Rock>()
        val bulletIter = bullets.iterator()
        while (bulletIter.hasNext()) {
            val b = bulletIter.next()
            var hit = false
            val rockIter = rocks.iterator()
            while (rockIter.hasNext()) {
                val rock = rockIter.next()
                if (hypot(b.x - rock.x, b.y - rock.y) < rock.r + 3f) {
                    hit = true
                    scoreRock(rock)
                    spawnBurst(rock.x, rock.y, Color.parseColor("#ffb86c"), 8)
                    playTone(ToneGenerator.TONE_PROP_BEEP2, 55)
                    hitstopTimer = 0.025f
                    shakeTimer = 0.12f
                    shakeMagnitude = 4f
                    if (rock.r > 15f) {
                        val halfR = rock.r / 2f
                        val baseSpd = hypot(rock.vx, rock.vy) * 1.25f
                        val a1 = Random.nextFloat() * (2f * PI.toFloat())
                        val a2 = a1 + PI.toFloat() * (0.6f + Random.nextFloat() * 0.8f)
                        newRocks.add(Rock(rock.x, rock.y, cos(a1) * baseSpd, sin(a1) * baseSpd, halfR))
                        newRocks.add(Rock(rock.x, rock.y, cos(a2) * baseSpd, sin(a2) * baseSpd, halfR))
                    }
                    rockIter.remove()
                    break
                }
            }
            if (hit) bulletIter.remove()
        }
        rocks.addAll(newRocks)

        // Wave clear
        if (rocks.isEmpty()) {
            level++
            playTone(ToneGenerator.TONE_SUP_CONFIRM, 160)
            spawnWave()
        }

        // Ship-Rock collision
        if (ship.shieldTimer <= 0f) {
            for (rock in rocks) {
                if (hypot(ship.x - rock.x, ship.y - rock.y) < rock.r + 10f) {
                    lives--
                    spawnBurst(ship.x, ship.y, Color.parseColor("#50fa7b"), 18)
                    shakeTimer = 0.3f
                    shakeMagnitude = 10f
                    hitstopTimer = 0.06f
                    playTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 220)
                    if (lives <= 0) {
                        gameOver = true
                        onScore(gameKey, score)
                    } else {
                        ship = Ship(shieldTimer = 2f)
                    }
                    break
                }
            }
        }

        updateHud()
    }

    private inner class ArenaView(context: Context) : View(context) {
        private val bgPaint = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
        private val borderPaint = Paint().apply {
            color = Color.parseColor("#44475a")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        private val shipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        private val flamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ffb86c")
            style = Paint.Style.FILL
        }
        private val bulletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ff79c6")
            style = Paint.Style.FILL
        }
        private val rockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ffb86c")
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val blastPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ffb86c")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ff5555")
            textSize = 36f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        private val path = Path()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val scale = min(width / WORLD_W, height / WORLD_H)
            val offsetX = (width - WORLD_W * scale) / 2f
            val offsetY = (height - WORLD_H * scale) / 2f

            canvas.drawColor(Color.parseColor("#181926"))
            canvas.save()
            var sx = 0f
            var sy = 0f
            if (shakeTimer > 0f) {
                sx = (Random.nextFloat() * 2f - 1f) * shakeMagnitude
                sy = (Random.nextFloat() * 2f - 1f) * shakeMagnitude
            }
            canvas.translate(offsetX + sx, offsetY + sy)
            canvas.scale(scale, scale)

            // Logical 600x450 black arena
            canvas.drawRect(0f, 0f, WORLD_W, WORLD_H, bgPaint)
            canvas.drawRect(0f, 0f, WORLD_W, WORLD_H, borderPaint)

            // Blast shockwave
            if (blastWaveTimer > 0f) {
                val t = 1f - (blastWaveTimer / 0.45f)
                blastPaint.alpha = ((1f - t) * 255).toInt().coerceIn(0, 255)
                canvas.drawCircle(blastWaveX, blastWaveY, t * 180f, blastPaint)
            }

            // Rocks
            for (rock in rocks) {
                canvas.drawCircle(rock.x, rock.y, rock.r, rockPaint)
            }

            // Lasers
            for (b in bullets) {
                canvas.drawCircle(b.x, b.y, 3.2f, bulletPaint)
            }

            // Particles
            for (p in particles) {
                particlePaint.color = p.color
                particlePaint.alpha = ((p.life / p.maxLife) * 255).toInt().coerceIn(0, 255)
                canvas.drawCircle(p.x, p.y, 2.5f, particlePaint)
            }

            // Ship
            if (!gameOver) {
                val shielded = ship.shieldTimer > 0f
                val blinkCyan = shielded && ((animTime * 12f).toInt() % 2 == 0)
                shipPaint.color = Color.parseColor(if (blinkCyan) "#8be9fd" else "#50fa7b")

                canvas.save()
                canvas.translate(ship.x, ship.y)
                canvas.rotate(Math.toDegrees(ship.angle.toDouble()).toFloat())

                path.reset()
                path.moveTo(16f, 0f)
                path.lineTo(-12f, -10f)
                path.lineTo(-7f, 0f)
                path.lineTo(-12f, 10f)
                path.close()
                canvas.drawPath(path, shipPaint)

                if (thrustHeld) {
                    val flameLen = 14f + Random.nextFloat() * 10f
                    path.reset()
                    path.moveTo(-9f, -5f)
                    path.lineTo(-9f - flameLen, 0f)
                    path.lineTo(-9f, 5f)
                    path.close()
                    canvas.drawPath(path, flamePaint)
                }

                if (shielded) {
                    shipPaint.color = Color.parseColor("#8be9fd")
                    shipPaint.alpha = 110
                    canvas.drawCircle(0f, 0f, 20f, shipPaint)
                    shipPaint.alpha = 255
                }
                canvas.restore()
            } else {
                canvas.drawText("GAME OVER", WORLD_W / 2f, WORLD_H / 2f, textPaint)
            }

            canvas.restore()
        }
    }

    companion object {
        const val WORLD_W = 600f
        const val WORLD_H = 450f
    }
}
