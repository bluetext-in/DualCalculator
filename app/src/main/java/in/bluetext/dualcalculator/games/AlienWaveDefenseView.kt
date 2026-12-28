package `in`.bluetext.dualcalculator.games

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.edit
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Alien Wave Defense — faithful native Android implementation of the BlueTEXT spec.
 * Logical field: 600 x 450, 4x8 grid of 32 pink aliens, green ship + turret,
 * yellow lasers, red bombs, exact levelParams, shield booster, particles, shake, hit-stop.
 */
@SuppressLint("ViewConstructor")
class AlienWaveDefenseView(
    context: Context,
    private val gameKey: String = "alien_wave",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private val prefs = context.getSharedPreferences("dc_awd_prefs", Context.MODE_PRIVATE)
    private var bestScore = prefs.getInt("best", 0)
    private var bestLevel = prefs.getInt("best_level", 1)
    private var shieldStock = prefs.getInt("shields", 3)

    private val fieldView: FieldView
    private val levelChip: TextView
    private val shieldBadge: TextView
    private val shieldBtn: FrameLayout
    private val scorePop: TextView

    private var holdLeft = false
    private var holdRight = false
    private var holdFire = false

    init {
        orientation = VERTICAL
        setBackgroundColor(0xFF090E1A.toInt())
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()

        fieldView = FieldView(context)
        val fieldHolder = FrameLayout(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
                setMargins(dp(8), dp(6), dp(8), dp(6))
            }
        }
        fieldHolder.addView(
            fieldView,
            FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )
        addView(fieldHolder)

        // Juice row: Level chip + Score pop + Shield button
        val juiceRow = FrameLayout(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(12), dp(2), dp(12), dp(6))
            }
        }
        levelChip = TextView(context).apply {
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(18), dp(10), dp(18), dp(10))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF7C3AED.toInt(), 0xFF2563EB.toInt())
            ).apply { cornerRadius = 99f * d }
            layoutParams = FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.START or Gravity.CENTER_VERTICAL
            )
        }
        juiceRow.addView(levelChip)

        scorePop = TextView(context).apply {
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFFFBBF24.toInt())
            alpha = 0f
            layoutParams = FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }
        juiceRow.addView(scorePop)

        shieldBtn = FrameLayout(context).apply {
            layoutParams = FrameLayout.LayoutParams(dp(48), dp(48), Gravity.END or Gravity.CENTER_VERTICAL)
            contentDescription = "Shield booster: 4 seconds of protection"
            setOnClickListener { fieldView.activateShield() }
        }
        val shieldCircle = TextView(context).apply {
            text = "🛡"
            textSize = 20f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF1E293B.toInt())
                setStroke(dp(2), 0xFF60A5FA.toInt())
            }
            layoutParams = FrameLayout.LayoutParams(dp(48), dp(48))
        }
        shieldBadge = TextView(context).apply {
            text = "$shieldStock"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFFEF4444.toInt())
            }
            layoutParams = FrameLayout.LayoutParams(dp(20), dp(20), Gravity.TOP or Gravity.END)
        }
        shieldBtn.addView(shieldCircle)
        shieldBtn.addView(shieldBadge)
        juiceRow.addView(shieldBtn)
        addView(juiceRow)

        // Touch control row: Left / Fire / Right
        val controls = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(12), dp(2), dp(12), dp(12))
            }
        }
        fun makeHoldBtn(label: String, isFire: Boolean, onHold: (Boolean) -> Unit): TextView {
            val normalBg = GradientDrawable().apply {
                cornerRadius = 12f * d
                setColor(0xFF282A36.toInt())
                setStroke(dp(2), if (isFire) 0xFFFF5555.toInt() else 0xFF44475A.toInt())
            }
            val pressBg = GradientDrawable().apply {
                cornerRadius = 12f * d
                setColor(0xFF44475A.toInt())
                setStroke(dp(2), if (isFire) 0xFFFF5555.toInt() else 0xFF8BE9FD.toInt())
            }
            return TextView(context).apply {
                text = label
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (isFire) 0xFFFFB86C.toInt() else 0xFFF8F8F2.toInt())
                gravity = Gravity.CENTER
                minHeight = dp(60)
                background = normalBg
                layoutParams = LayoutParams(0, dp(60), 1f).apply {
                    setMargins(dp(6), 0, dp(6), 0)
                }
                setOnTouchListener { v, ev ->
                    when (ev.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.background = pressBg
                            onHold(true)
                            fieldView.ensureStarted()
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.background = normalBg
                            onHold(false)
                            v.performClick()
                            true
                        }
                        else -> true
                    }
                }
            }
        }
        controls.addView(makeHoldBtn("◀", false) { holdLeft = it })
        controls.addView(makeHoldBtn("▲ FIRE", true) { holdFire = it })
        controls.addView(makeHoldBtn("▶", false) { holdRight = it })
        addView(controls)

        isFocusable = true
        isFocusableInTouchMode = true
        updateChips(1)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> { holdLeft = true; return true }
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> { holdRight = true; return true }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> { holdFire = true; fieldView.ensureStarted(); return true }
            KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_ESCAPE -> { fieldView.togglePause(); return true }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> { holdLeft = false; return true }
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> { holdRight = false; return true }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> { holdFire = false; return true }
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun updateChips(level: Int) {
        if (level > bestLevel) {
            bestLevel = level
            prefs.edit { putInt("best_level", bestLevel) }
        }
        levelChip.text = "Level $level · Best $bestLevel"
        shieldBadge.text = "$shieldStock"
    }

    private fun showScorePop(msg: String) {
        scorePop.animate().cancel()
        scorePop.text = msg
        scorePop.alpha = 1f
        scorePop.scaleX = 0.8f
        scorePop.scaleY = 0.8f
        scorePop.translationY = 0f
        scorePop.animate()
            .alpha(0f)
            .scaleX(1.35f)
            .scaleY(1.35f)
            .translationY(-48f)
            .setDuration(850L)
            .start()
    }

    private fun playBeep(tone: Int, durMs: Int = 60) {
        if (!isSoundOn()) return
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 30)
            tg.startTone(tone, durMs)
            postDelayed({ tg.release() }, durMs + 60L)
        } catch (_: Exception) {}
    }

    private data class Alien(var x: Float, var y: Float, var active: Boolean = true)
    private data class Laser(var x: Float, var y: Float)
    private data class Bomb(var x: Float, var y: Float, val speed: Float)
    private data class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val col: Int)

    private inner class FieldView(context: Context) : View(context) {
        private val W = 600f
        private val H = 450f
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)

        private val aliens = mutableListOf<Alien>()
        private val lasers = mutableListOf<Laser>()
        private val bombs = mutableListOf<Bomb>()
        private val particles = mutableListOf<Particle>()

        private var state = 0 // 0=title, 1=playing, 2=paused, 3=gameover
        private var shipX = 280f
        private var score = 0
        private var level = 1
        private var lives = 3
        private var dir = 1f
        private var laserCooldown = 0f
        private var bombTimer = 1.8f
        private var invuln = 0f
        private var hitStop = 0f
        private var shake = 0f
        private var flashAlpha = 0f
        private var newHigh = false
        private var lastFrameMs = 0L

        private fun levelSpeed(lv: Int, aliveFrac: Float): Float {
            val base = min(40f + (lv - 1) * 12f, 130f)
            return min(base * (1f + (1f - aliveFrac.coerceIn(0f, 1f)) * 0.6f), 190f)
        }

        private fun bombInterval(lv: Int) = max(0.45f, 1.8f - (lv - 1) * 0.15f)
        private fun bombSpeed(lv: Int) = min(150f + (lv - 1) * 12f, 260f)

        private fun spawnWave() {
            aliens.clear()
            for (r in 0 until 4) {
                for (c in 0 until 8) {
                    aliens.add(Alien(60f + 45f * c, 50f + 33f * r, true))
                }
            }
            dir = 1f
            bombs.clear()
            lasers.clear()
            bombTimer = bombInterval(level)
        }

        fun ensureStarted() {
            if (state == 0 || state == 3) {
                startNewGame()
            } else if (state == 2) {
                state = 1
                lastFrameMs = 0L
                invalidate()
            }
        }

        fun togglePause() {
            if (state == 1) {
                state = 2
                holdLeft = false; holdRight = false; holdFire = false
            } else if (state == 2) {
                state = 1
                lastFrameMs = 0L
                invalidate()
            }
        }

        fun activateShield() {
            if (state != 1) return
            if (shieldStock <= 0) {
                shieldStock = 3
                prefs.edit { putInt("shields", shieldStock) }
                updateChips(level)
                showScorePop("Shields refilled!")
                return
            }
            shieldStock--
            prefs.edit { putInt("shields", shieldStock) }
            invuln = max(invuln, 4f)
            updateChips(level)
            playBeep(ToneGenerator.TONE_PROP_ACK, 80)
            showScorePop("SHIELD 4s")
        }

        private fun startNewGame() {
            score = 0; level = 1; lives = 3; shipX = 280f
            laserCooldown = 0f; invuln = 0f; newHigh = false
            hitStop = 0f; shake = 0f; flashAlpha = 0f
            particles.clear()
            spawnWave()
            state = 1
            lastFrameMs = 0L
            updateChips(level)
            playBeep(ToneGenerator.TONE_PROP_BEEP, 90)
            invalidate()
        }

        private fun burst(x: Float, y: Float, colors: IntArray, count: Int) {
            repeat(count) { i ->
                val a = Random.nextFloat() * 6.283f
                val spd = 60f + Random.nextFloat() * 180f
                particles.add(Particle(x, y, kotlin.math.cos(a) * spd, kotlin.math.sin(a) * spd - 40f, 0.5f + Random.nextFloat() * 0.3f, colors[i % colors.size]))
            }
        }

        private fun gameOver() {
            state = 3
            if (score > bestScore) {
                bestScore = score
                newHigh = true
                prefs.edit { putInt("best", bestScore) }
            }
            onScore(gameKey, score)
            shake = 0.8f
            burst(shipX + 16f, 380f, intArrayOf(0xFF50FA7B.toInt(), 0xFFFF5555.toInt()), 32)
            playBeep(ToneGenerator.TONE_SUP_ERROR, 260)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                if (state != 1) {
                    ensureStarted()
                    return true
                }
            }
            if (state == 1 && (event.actionMasked == MotionEvent.ACTION_MOVE || event.actionMasked == MotionEvent.ACTION_DOWN)) {
                val scale = min(width / W, height / H)
                val ox = (width - W * scale) / 2f
                val lx = (event.x - ox) / scale
                shipX = (lx - 16f).coerceIn(10f, 558f)
            }
            return true
        }

        private fun update(dt: Float) {
            if (hitStop > 0f) {
                hitStop -= dt
                return
            }
            if (holdLeft) shipX -= 300f * dt
            if (holdRight) shipX += 300f * dt
            shipX = shipX.coerceIn(10f, 558f)

            laserCooldown -= dt
            if (holdFire && laserCooldown <= 0f) {
                lasers.add(Laser(shipX + 16f, 380f))
                laserCooldown = 0.4f
                playBeep(ToneGenerator.TONE_PROP_BEEP, 40)
            }

            lasers.forEach { it.y -= 360f * dt }
            lasers.removeAll { it.y < 0f }

            val activeCount = aliens.count { it.active }
            val af = if (aliens.isEmpty()) 1f else activeCount.toFloat() / aliens.size
            val spd = levelSpeed(level, af)
            var bounce = false
            for (al in aliens) {
                if (!al.active) continue
                al.x += dir * spd * dt
                if ((dir > 0f && al.x + 30f > 585f) || (dir < 0f && al.x < 15f)) bounce = true
            }
            if (bounce) {
                dir = -dir
                for (al in aliens) {
                    if (!al.active) continue
                    al.x = al.x.coerceIn(15f, 555f)
                    al.y += 12f
                }
            }
            if (aliens.any { it.active && it.y + 18f >= 380f }) {
                lives = 0
                gameOver()
                return
            }

            bombTimer -= dt
            if (bombTimer <= 0f && activeCount > 0) {
                val shooter = aliens.filter { it.active }.random()
                bombs.add(Bomb(shooter.x + 13f, shooter.y + 18f, bombSpeed(level)))
                bombTimer = bombInterval(level) * (0.6f + Random.nextFloat() * 0.8f)
            }

            invuln = max(0f, invuln - dt)

            val bit = bombs.iterator()
            while (bit.hasNext()) {
                val b = bit.next()
                b.y += b.speed * dt
                if (b.y > 410f) {
                    bit.remove()
                } else if (invuln <= 0f && b.x < shipX + 32f && b.x + 4f > shipX && b.y < 394f && b.y + 10f > 380f) {
                    bit.remove()
                    lives--
                    invuln = 1.5f
                    shake = 0.55f
                    hitStop = 0.09f
                    burst(shipX + 16f, 380f, intArrayOf(0xFFFF5555.toInt()), 20)
                    playBeep(ToneGenerator.TONE_SUP_ERROR, 160)
                    if (lives <= 0) {
                        gameOver()
                        return
                    }
                    break
                }
            }

            var kills = 0
            var pts = 0
            val lit = lasers.iterator()
            while (lit.hasNext()) {
                val l = lit.next()
                val hitAlien = aliens.firstOrNull {
                    it.active && l.x > it.x && l.x < it.x + 30f && l.y > it.y && l.y < it.y + 18f
                }
                if (hitAlien != null) {
                    hitAlien.active = false
                    lit.remove()
                    kills++
                    pts += 20 * max(1, level)
                    burst(hitAlien.x + 15f, hitAlien.y + 9f, intArrayOf(0xFFFF79C6.toInt(), 0xFFF1FA8C.toInt()), 12)
                }
            }
            if (kills > 0) {
                score += pts
                showScorePop("+$pts")
                playBeep(ToneGenerator.TONE_PROP_ACK, 55)
                if (kills >= 2) { shake = 0.25f; hitStop = 0.05f }
            }

            if (aliens.none { it.active }) {
                level++
                spawnWave()
                updateChips(level)
                shake = 0.4f
                flashAlpha = 0.3f
                burst(W / 2f, H / 2f, intArrayOf(0xFF50FA7B.toInt(), 0xFFFBBF24.toInt(), 0xFF60A5FA.toInt()), 44)
                showScorePop("Wave cleared!")
                playBeep(ToneGenerator.TONE_PROP_ACK, 150)
            }
        }

        override fun onDraw(canvas: Canvas) {
            val now = System.currentTimeMillis()
            val dt = if (lastFrameMs == 0L) 1f / 60f else ((now - lastFrameMs) / 1000f).coerceIn(0f, 0.05f)
            lastFrameMs = now

            if (state == 1) update(dt)

            if (shake > 0.01f) shake = (shake - dt * 1.8f).coerceAtLeast(0f)
            if (flashAlpha > 0.01f) flashAlpha = (flashAlpha - dt * 1.2f).coerceAtLeast(0f)

            val pit = particles.iterator()
            while (pit.hasNext()) {
                val pt = pit.next()
                pt.x += pt.vx * dt; pt.y += pt.vy * dt; pt.vy += 320f * dt; pt.life -= dt
                if (pt.life <= 0f) pit.remove()
            }

            val scale = min(width / W, height / H)
            val ox = (width - W * scale) / 2f
            val oy = (height - H * scale) / 2f

            canvas.drawColor(0xFF090E1A.toInt())
            canvas.save()
            val sx = if (shake > 0f) (Random.nextFloat() * 2f - 1f) * 14f * shake * shake else 0f
            val sy = if (shake > 0f) (Random.nextFloat() * 2f - 1f) * 14f * shake * shake else 0f
            canvas.translate(ox + sx, oy + sy)
            canvas.scale(scale, scale)

            // Field background
            p.color = Color.BLACK
            canvas.drawRect(0f, 0f, W, H, p)

            if (state == 1 || state == 2 || state == 3) {
                // Ship
                if (invuln <= 0f || floor(invuln * 10f).toInt() % 2 == 0) {
                    p.color = 0xFF50FA7B.toInt()
                    canvas.drawRect(shipX, 380f, shipX + 32f, 394f, p)
                    canvas.drawRect(shipX + 13f, 374f, shipX + 19f, 380f, p)
                }
                // Lasers
                p.color = 0xFFF1FA8C.toInt()
                for (l in lasers) canvas.drawRect(l.x - 1f, l.y, l.x + 1f, l.y + 8f, p)
                // Bombs
                p.color = 0xFFFF5555.toInt()
                for (b in bombs) canvas.drawRect(b.x, b.y, b.x + 4f, b.y + 10f, p)
                // Aliens
                p.color = 0xFFFF79C6.toInt()
                for (al in aliens) if (al.active) canvas.drawRect(al.x, al.y, al.x + 30f, al.y + 18f, p)

                // Particles
                for (pt in particles) {
                    p.color = pt.col
                    p.alpha = (pt.life * 255f).toInt().coerceIn(0, 255)
                    canvas.drawCircle(pt.x, pt.y, 4f, p)
                    p.alpha = 255
                }

                // HUD
                p.color = 0xFF8BE9FD.toInt()
                p.textSize = 14f
                p.typeface = Typeface.DEFAULT_BOLD
                p.textAlign = Paint.Align.LEFT
                canvas.drawText("Score: $score  (Best: ${max(bestScore, score)})", 20f, 25f, p)
                canvas.drawText("Level: $level", 300f, 25f, p)
                canvas.drawText("Lives: $lives", 420f, 25f, p)
            }

            if (flashAlpha > 0f) {
                p.color = 0xFF50FA7B.toInt()
                p.alpha = (flashAlpha * 255f).toInt()
                canvas.drawRect(0f, 0f, W, H, p)
                p.alpha = 255
            }

            // Overlays
            p.textAlign = Paint.Align.CENTER
            when (state) {
                0 -> {
                    p.color = 0xFFFF5555.toInt(); p.textSize = 24f
                    canvas.drawText("ALIEN WAVE DEFENSE", W / 2f, 185f, p)
                    p.color = 0xFFF8F8F2.toInt(); p.textSize = 14f
                    canvas.drawText("Tap to start", W / 2f, 225f, p)
                    canvas.drawText("Best: $bestScore", W / 2f, 249f, p)
                }
                2 -> {
                    p.color = 0x99000000.toInt(); canvas.drawRect(0f, 0f, W, H, p)
                    p.color = 0xFFFFB86C.toInt(); p.textSize = 28f
                    canvas.drawText("PAUSED", W / 2f, H / 2f - 10f, p)
                    p.color = 0xFFF8F8F2.toInt(); p.textSize = 14f
                    canvas.drawText("Tap to continue", W / 2f, H / 2f + 20f, p)
                }
                3 -> {
                    p.color = 0x99000000.toInt(); canvas.drawRect(0f, 0f, W, H, p)
                    p.color = 0xFFFF5555.toInt(); p.textSize = 24f
                    canvas.drawText("GAME OVER", W / 2f, 185f, p)
                    p.color = 0xFFF8F8F2.toInt(); p.textSize = 14f
                    canvas.drawText("Score: $score   Best: $bestScore", W / 2f, 217f, p)
                    if (newHigh) {
                        p.color = 0xFFF1FA8C.toInt(); p.textSize = 16f
                        canvas.drawText("New high score!", W / 2f, 243f, p)
                    }
                    p.color = 0xFFF8F8F2.toInt(); p.textSize = 13f
                    canvas.drawText("Tap to play again", W / 2f, 272f, p)
                }
            }

            canvas.restore()
            if (state == 1 || particles.isNotEmpty() || shake > 0f || flashAlpha > 0f) {
                postInvalidateOnAnimation()
            }
        }
    }
}
