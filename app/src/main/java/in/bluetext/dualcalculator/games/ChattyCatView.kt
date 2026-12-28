package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class ChattyCatView(
    context: Context,
    private val gameKey: String = "chatty_cat",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    data class FloatingParticle(
        var x: Float,
        var y: Float,
        var vy: Float,
        var life: Float,
        var symbol: String,
        var color: Int
    )

    data class FallingItem(
        var x: Float,
        var y: Float,
        var speed: Float,
        val kind: Int // 0 = fish, 1 = gold fish, 2 = boot
    )

    private val prefs = context.getSharedPreferences("dc_cat_prefs", Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())
    private var toneGen: ToneGenerator? = null

    private var food = prefs.getInt("food", 80)
    private var clean = prefs.getInt("clean", 80)
    private var funLevel = prefs.getInt("fun", 80)
    private var energy = prefs.getInt("energy", 85)
    private var coins = prefs.getInt("coins", 0)
    private var sleeping = false

    private var animTime = 0f
    private var blinkTimer = 0f
    private var isBlinking = false
    private var purrTimer = 0f
    private var moodText = "Pip says: Mrrp! Pet me!"

    private val particles = mutableListOf<FloatingParticle>()

    // Catch Fish mini-game state
    private var playingFishGame = false
    private var fishTimeLeft = 60f
    private var fishScore = 0
    private var basketX = 300f
    private var fishSpawnTimer = 0f
    private val fallingItems = mutableListOf<FallingItem>()

    private lateinit var statusView: TextView
    private lateinit var coinsView: TextView
    private lateinit var foodBar: ProgressBar
    private lateinit var cleanBar: ProgressBar
    private lateinit var funBar: ProgressBar
    private lateinit var energyBar: ProgressBar
    private lateinit var sleepBtn: Button
    private lateinit var fishBtn: Button
    private lateinit var petCanvas: PetCanvasView

    private val decayRunnable = object : Runnable {
        override fun run() {
            if (!playingFishGame) {
                if (sleeping) {
                    energy = (energy + 6).coerceAtMost(100)
                    food = (food - 1).coerceAtLeast(0)
                    if (energy >= 100) {
                        sleeping = false
                        moodText = "Pip woke up refreshed!"
                    }
                } else {
                    food = (food - 2).coerceAtLeast(0)
                    clean = (clean - 1).coerceAtLeast(0)
                    funLevel = (funLevel - 2).coerceAtLeast(0)
                    energy = (energy - 1).coerceAtLeast(0)
                }
                saveState()
                updateHud()
            }
            handler.postDelayed(this, 6000L)
        }
    }

    private val frameRunnable = object : Runnable {
        override fun run() {
            val dt = 0.033f
            animTime += dt

            blinkTimer -= dt
            if (blinkTimer <= 0f) {
                if (isBlinking) {
                    isBlinking = false
                    blinkTimer = 2.4f + Random.nextFloat() * 2.5f
                } else {
                    isBlinking = true
                    blinkTimer = 0.14f
                }
            }

            if (purrTimer > 0f) purrTimer -= dt

            val it = particles.iterator()
            while (it.hasNext()) {
                val p = it.next()
                p.y += p.vy * dt
                p.life -= dt
                if (p.life <= 0f) it.remove()
            }

            if (playingFishGame) {
                updateFishGame(dt)
            }

            petCanvas.invalidate()
            handler.postDelayed(this, 33L)
        }
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.parseColor("#FFF8EE"))
        setPadding(dp(12), dp(12), dp(12), dp(12))

        try {
            toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 60)
        } catch (_: Throwable) {
            toneGen = null
        }

        buildUi()
        updateHud()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusView = TextView(context).apply {
            textSize = 15f
            setTextColor(Color.parseColor("#5A3E2B"))
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }
        coinsView = TextView(context).apply {
            textSize = 15f
            setTextColor(Color.parseColor("#C27D00"))
        }
        header.addView(statusView)
        header.addView(coinsView)
        addView(header)

        petCanvas = PetCanvasView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
                topMargin = dp(8)
                bottomMargin = dp(8)
            }
        }
        addView(petCanvas)

        val barsRow = LinearLayout(context).apply {
            orientation = VERTICAL
        }
        foodBar = addNeedBar(barsRow, "Food", "#FF8A65")
        cleanBar = addNeedBar(barsRow, "Clean", "#4FC3F7")
        funBar = addNeedBar(barsRow, "Fun", "#AED581")
        energyBar = addNeedBar(barsRow, "Energy", "#BA68C8")
        addView(barsRow)

        val btnRow1 = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            }
        }
        btnRow1.addView(makeActionBtn("Feed") {
            if (playingFishGame) return@makeActionBtn
            sleeping = false
            food = (food + 22).coerceAtMost(100)
            spawnParticles(300f, 360f, "🐟", Color.parseColor("#FF8A65"), 4)
            moodText = "Pip: Nom nom! Yummy!"
            playTone(ToneGenerator.TONE_PROP_ACK, 90)
            saveState()
            updateHud()
        })
        btnRow1.addView(makeActionBtn("Wash") {
            if (playingFishGame) return@makeActionBtn
            sleeping = false
            clean = (clean + 25).coerceAtMost(100)
            spawnParticles(300f, 320f, "🫧", Color.parseColor("#4FC3F7"), 5)
            moodText = "Pip: Sparkly clean!"
            playTone(ToneGenerator.TONE_PROP_BEEP, 80)
            saveState()
            updateHud()
        })
        btnRow1.addView(makeActionBtn("Yarn") {
            if (playingFishGame) return@makeActionBtn
            if (energy < 10) {
                moodText = "Pip is too sleepy to play!"
                updateHud()
                return@makeActionBtn
            }
            sleeping = false
            funLevel = (funLevel + 24).coerceAtMost(100)
            energy = (energy - 8).coerceAtLeast(0)
            purrTimer = 1.8f
            spawnParticles(300f, 340f, "🧶", Color.parseColor("#E57373"), 4)
            moodText = "Pip: Purrrr! So fun!"
            playTone(ToneGenerator.TONE_PROP_BEEP2, 110)
            saveState()
            updateHud()
        })
        addView(btnRow1)

        val btnRow2 = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            }
        }
        sleepBtn = makeActionBtn("Sleep") {
            if (playingFishGame) return@makeActionBtn
            sleeping = !sleeping
            moodText = if (sleeping) "Pip: Zzz..." else "Pip: Ready to play!"
            playTone(ToneGenerator.TONE_PROP_ACK, 70)
            saveState()
            updateHud()
        }
        fishBtn = makeActionBtn("Catch Fish (60s)") {
            if (playingFishGame) {
                endFishGame()
            } else {
                startFishGame()
            }
        }
        btnRow2.addView(sleepBtn)
        btnRow2.addView(fishBtn)
        addView(btnRow2)
    }

    private fun addNeedBar(parent: LinearLayout, label: String, colorHex: String): ProgressBar {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(3)
            }
        }
        val tv = TextView(context).apply {
            text = label
            textSize = 12f
            setTextColor(Color.parseColor("#5A3E2B"))
            layoutParams = LayoutParams(dp(56), LayoutParams.WRAP_CONTENT)
        }
        val pb = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            layoutParams = LayoutParams(0, dp(12), 1f)
            progressDrawable.setTint(Color.parseColor(colorHex))
        }
        row.addView(tv)
        row.addView(pb)
        parent.addView(row)
        return pb
    }

    private fun makeActionBtn(label: String, onClick: () -> Unit): Button {
        return Button(context).apply {
            text = label
            isAllCaps = false
            textSize = 12f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#D9824B"))
            layoutParams = LayoutParams(0, dp(40), 1f).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun startFishGame() {
        playingFishGame = true
        sleeping = false
        fishTimeLeft = 60f
        fishScore = 0
        basketX = 300f
        fishSpawnTimer = 0.2f
        fallingItems.clear()
        moodText = "Drag basket: catch fish, dodge boots!"
        fishBtn.text = "End Mini-Game"
        playTone(ToneGenerator.TONE_PROP_BEEP2, 120)
        updateHud()
    }

    private fun endFishGame() {
        playingFishGame = false
        fallingItems.clear()
        coins += fishScore
        funLevel = (funLevel + 15).coerceAtMost(100)
        energy = (energy - 10).coerceAtLeast(0)
        moodText = "Caught $fishScore coins!"
        fishBtn.text = "Catch Fish (60s)"
        onScore(gameKey, coins)
        saveState()
        updateHud()
    }

    private fun updateFishGame(dt: Float) {
        fishTimeLeft -= dt
        if (fishTimeLeft <= 0f) {
            endFishGame()
            return
        }
        fishSpawnTimer -= dt
        if (fishSpawnTimer <= 0f) {
            val roll = Random.nextFloat()
            val kind = when {
                roll < 0.15f -> 1 // gold fish
                roll < 0.35f -> 2 // boot
                else -> 0 // regular fish
            }
            fallingItems.add(
                FallingItem(
                    x = 50f + Random.nextFloat() * 500f,
                    y = -20f,
                    speed = 180f + Random.nextFloat() * 140f,
                    kind = kind
                )
            )
            fishSpawnTimer = 0.45f + Random.nextFloat() * 0.45f
        }

        val it = fallingItems.iterator()
        while (it.hasNext()) {
            val item = it.next()
            item.y += item.speed * dt
            if (item.y in 495f..545f && kotlin.math.abs(item.x - basketX) < 58f) {
                when (item.kind) {
                    0 -> {
                        fishScore += 2
                        spawnParticles(item.x, item.y, "+2", Color.parseColor("#2196F3"), 1)
                        playTone(ToneGenerator.TONE_PROP_ACK, 55)
                    }
                    1 -> {
                        fishScore += 5
                        spawnParticles(item.x, item.y, "+5", Color.parseColor("#FFC107"), 1)
                        playTone(ToneGenerator.TONE_PROP_BEEP2, 90)
                    }
                    else -> {
                        fishScore = (fishScore - 3).coerceAtLeast(0)
                        spawnParticles(item.x, item.y, "-3", Color.parseColor("#D32F2F"), 1)
                        playTone(ToneGenerator.TONE_SUP_ERROR, 100)
                    }
                }
                it.remove()
            } else if (item.y > 630f) {
                it.remove()
            }
        }
        statusView.text = "Fish: ${fishTimeLeft.toInt()}s | Score: $fishScore"
    }

    private fun spawnParticles(x: Float, y: Float, symbol: String, color: Int, count: Int) {
        repeat(count) {
            particles.add(
                FloatingParticle(
                    x = x + (Random.nextFloat() - 0.5f) * 90f,
                    y = y + (Random.nextFloat() - 0.5f) * 30f,
                    vy = -65f - Random.nextFloat() * 45f,
                    life = 1.0f + Random.nextFloat() * 0.5f,
                    symbol = symbol,
                    color = color
                )
            )
        }
    }

    private fun updateHud() {
        if (!playingFishGame) {
            statusView.text = moodText
        }
        coinsView.text = "Coins: $coins"
        foodBar.progress = food
        cleanBar.progress = clean
        funBar.progress = funLevel
        energyBar.progress = energy
        sleepBtn.text = if (sleeping) "Wake" else "Sleep"
    }

    private fun saveState() {
        prefs.edit()
            .putInt("food", food)
            .putInt("clean", clean)
            .putInt("fun", funLevel)
            .putInt("energy", energy)
            .putInt("coins", coins)
            .apply()
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGen?.startTone(tone, durationMs)
        } catch (_: Throwable) {
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.post(frameRunnable)
        handler.postDelayed(decayRunnable, 6000L)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacksAndMessages(null)
        try {
            toneGen?.release()
        } catch (_: Throwable) {
        }
        toneGen = null
    }

    private inner class PetCanvasView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()
        private val rect = RectF()

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (width <= 0 || height <= 0) return false
            val scale = minOf(width / 600f, height / 600f)
            val ox = (width - 600f * scale) / 2f
            val oy = (height - 600f * scale) / 2f
            val lx = (event.x - ox) / scale
            val ly = (event.y - oy) / scale

            if (playingFishGame) {
                if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                    basketX = lx.coerceIn(50f, 550f)
                }
                return true
            }

            if (event.action == MotionEvent.ACTION_DOWN && lx in 170f..430f && ly in 190f..510f) {
                sleeping = false
                purrTimer = 2.0f
                funLevel = (funLevel + 6).coerceAtMost(100)
                spawnParticles(lx, ly - 20f, "❤", Color.parseColor("#E91E63"), 4)
                moodText = "Pip: Meow! ♥"
                playTone(ToneGenerator.TONE_PROP_BEEP2, 130)
                saveState()
                updateHud()
                return true
            }
            return true
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (width <= 0 || height <= 0) return

            val scale = minOf(width / 600f, height / 600f)
            val ox = (width - 600f * scale) / 2f
            val oy = (height - 600f * scale) / 2f

            canvas.save()
            canvas.translate(ox, oy)
            canvas.scale(scale, scale)

            drawRoom(canvas)
            if (playingFishGame) {
                drawFishMiniGame(canvas)
            } else {
                drawPip(canvas)
            }
            drawParticles(canvas)

            canvas.restore()
        }

        private fun drawRoom(canvas: Canvas) {
            // Wall
            paint.shader = null
            paint.color = if (sleeping) Color.parseColor("#2B314A") else Color.parseColor("#FCEBD2")
            canvas.drawRect(0f, 0f, 600f, 440f, paint)

            // Floor
            paint.color = if (sleeping) Color.parseColor("#4A3933") else Color.parseColor("#C99A6B")
            canvas.drawRect(0f, 440f, 600f, 600f, paint)

            // Window
            val winRect = RectF(370f, 60f, 540f, 220f)
            paint.shader = LinearGradient(
                370f, 60f, 370f, 220f,
                if (sleeping) Color.parseColor("#11172E") else Color.parseColor("#81D4FA"),
                if (sleeping) Color.parseColor("#25315E") else Color.parseColor("#E1F5FE"),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(winRect, 14f, 14f, paint)
            paint.shader = null

            // Sun or Moon
            paint.color = if (sleeping) Color.parseColor("#FFF59D") else Color.parseColor("#FFD54F")
            canvas.drawCircle(485f, 110f, 24f, paint)

            // Window frame
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 8f
            paint.color = Color.parseColor("#8D6E63")
            canvas.drawRoundRect(winRect, 14f, 14f, paint)
            canvas.drawLine(455f, 60f, 455f, 220f, paint)
            canvas.drawLine(370f, 140f, 540f, 140f, paint)
            paint.style = Paint.Style.FILL

            // Cozy rug
            paint.color = if (sleeping) Color.parseColor("#5C4050") else Color.parseColor("#E89B8C")
            rect.set(130f, 468f, 470f, 558f)
            canvas.drawOval(rect, paint)
        }

        private fun drawPip(canvas: Canvas) {
            val breath = sin(animTime * if (sleeping) 1.6 else 3.0).toFloat() * 5f
            val tailWag = sin(animTime * if (purrTimer > 0f) 6.5 else 3.2).toFloat() * 26f
            val earTwitch = if (sin(animTime * 2.1) > 0.92) 7f else 0f

            // Animated Tail
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 22f
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = Color.parseColor("#E8863A")
            path.reset()
            path.moveTo(355f, 445f)
            path.cubicTo(430f, 430f + tailWag * 0.4f, 450f + tailWag, 350f, 415f + tailWag, 315f)
            canvas.drawPath(path, paint)
            paint.style = Paint.Style.FILL

            // Body
            paint.color = Color.parseColor("#F4A259")
            rect.set(220f, 350f - breath, 380f, 495f)
            canvas.drawOval(rect, paint)

            // Belly patch
            paint.color = Color.parseColor("#FFE0B2")
            rect.set(255f, 385f - breath, 345f, 480f)
            canvas.drawOval(rect, paint)

            // Paws
            paint.color = Color.parseColor("#F4A259")
            canvas.drawOval(RectF(238f, 472f, 286f, 502f), paint)
            canvas.drawOval(RectF(314f, 472f, 362f, 502f), paint)

            // Head
            val headY = 295f - breath
            paint.color = Color.parseColor("#F4A259")
            canvas.drawCircle(300f, headY, 82f, paint)

            // Left Ear
            path.reset()
            path.moveTo(232f, headY - 35f)
            path.lineTo(222f, headY - 108f + earTwitch)
            path.lineTo(278f, headY - 68f)
            path.close()
            canvas.drawPath(path, paint)

            // Right Ear
            path.reset()
            path.moveTo(368f, headY - 35f)
            path.lineTo(378f, headY - 108f)
            path.lineTo(322f, headY - 68f)
            path.close()
            canvas.drawPath(path, paint)

            // Inner Ears
            paint.color = Color.parseColor("#F8BBD0")
            path.reset()
            path.moveTo(240f, headY - 46f)
            path.lineTo(234f, headY - 90f + earTwitch)
            path.lineTo(268f, headY - 66f)
            path.close()
            canvas.drawPath(path, paint)

            path.reset()
            path.moveTo(360f, headY - 46f)
            path.lineTo(366f, headY - 90f)
            path.lineTo(332f, headY - 66f)
            path.close()
            canvas.drawPath(path, paint)

            // Eyes
            paint.color = Color.parseColor("#3E2723")
            if (isBlinking || sleeping) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 6f
                paint.strokeCap = Paint.Cap.ROUND
                canvas.drawLine(258f, headY - 5f, 282f, headY - 5f, paint)
                canvas.drawLine(318f, headY - 5f, 342f, headY - 5f, paint)
                paint.style = Paint.Style.FILL
            } else {
                canvas.drawCircle(270f, headY - 8f, 11f, paint)
                canvas.drawCircle(330f, headY - 8f, 11f, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(274f, headY - 12f, 4f, paint)
                canvas.drawCircle(334f, headY - 12f, 4f, paint)
            }

            // Nose & mouth
            paint.color = Color.parseColor("#F06292")
            path.reset()
            path.moveTo(293f, headY + 12f)
            path.lineTo(307f, headY + 12f)
            path.lineTo(300f, headY + 21f)
            path.close()
            canvas.drawPath(path, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 4f
            paint.color = Color.parseColor("#5D4037")
            canvas.drawArc(RectF(286f, headY + 15f, 300f, headY + 30f), 0f, 180f, false, paint)
            canvas.drawArc(RectF(300f, headY + 15f, 314f, headY + 30f), 0f, 180f, false, paint)

            // Whiskers
            canvas.drawLine(215f, headY + 6f, 252f, headY + 14f, paint)
            canvas.drawLine(212f, headY + 22f, 252f, headY + 22f, paint)
            canvas.drawLine(348f, headY + 14f, 385f, headY + 6f, paint)
            canvas.drawLine(348f, headY + 22f, 388f, headY + 22f, paint)
            paint.style = Paint.Style.FILL

            // Purr indicator
            if (purrTimer > 0f && !sleeping) {
                paint.color = Color.parseColor("#D81B60")
                paint.textSize = 26f
                paint.textAlign = Paint.Align.CENTER
                val jitter = (sin(animTime * 20.0) * 3.0).toFloat()
                canvas.drawText("purr~", 300f + jitter, headY - 122f, paint)
            } else if (sleeping) {
                paint.color = Color.parseColor("#FFF59D")
                paint.textSize = 30f
                paint.textAlign = Paint.Align.CENTER
                val floatY = (sin(animTime * 2.0 * PI / 2.5) * 6.0).toFloat()
                canvas.drawText("Zzz", 380f, headY - 105f + floatY, paint)
            }
        }

        private fun drawFishMiniGame(canvas: Canvas) {
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 42f
            for (item in fallingItems) {
                val glyph = when (item.kind) {
                    0 -> "🐟"
                    1 -> "🐠"
                    else -> "👢"
                }
                canvas.drawText(glyph, item.x, item.y, paint)
            }

            // Basket
            paint.color = Color.parseColor("#8D6E63")
            rect.set(basketX - 54f, 505f, basketX + 54f, 550f)
            canvas.drawRoundRect(rect, 14f, 14f, paint)
            paint.color = Color.parseColor("#D7CCC8")
            paint.textSize = 20f
            canvas.drawText("BASKET", basketX, 535f, paint)
        }

        private fun drawParticles(canvas: Canvas) {
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 32f
            for (p in particles) {
                paint.color = p.color
                paint.alpha = (p.life.coerceIn(0f, 1f) * 255).toInt()
                canvas.drawText(p.symbol, p.x, p.y, paint)
            }
            paint.alpha = 255
        }
    }
}
