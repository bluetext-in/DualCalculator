package `in`.bluetext.dualcalculator.games

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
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
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class MoleSlot(
    var kind: MoleKind = MoleKind.NONE,
    var progress: Float = 0f,
    var peakHoldMs: Long = 0L,
    var elapsedMs: Long = 0L,
    var durationMs: Long = 0L,
    var hit: Boolean = false
)

data class HitPopup(
    val text: String,
    val x: Float,
    val y: Float,
    val color: Int,
    var ageMs: Long = 0L,
    val maxAgeMs: Long = 650L
)

enum class MoleKind {
    NONE,
    BROWN,
    GOLDEN,
    BOMB
}

@SuppressLint("ViewConstructor")
class WhackAMoleView(
    context: Context,
    private val gameKey: String = "whack_mole",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private val handler = Handler(Looper.getMainLooper())
    private var toneGenerator: ToneGenerator? = null

    private var score = 0
    private var combo = 0
    private var timeLeftMs = GAME_DURATION_MS
    private var isRunning = false
    private var gameOver = false
    private var spawnCooldownMs = 450L
    private var lastTickMs = 0L

    private val slots = Array(9) { MoleSlot() }
    private val popups = mutableListOf<HitPopup>()

    private val scoreTextView: TextView
    private val comboTextView: TextView
    private val timerTextView: TextView
    private val boardView: MoleBoardView
    private val restartButton: Button

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val now = System.currentTimeMillis()
            val dt = (now - lastTickMs).coerceIn(0L, 100L)
            lastTickMs = now

            updateGame(dt)
            boardView.invalidate()

            if (isRunning) {
                handler.postDelayed(this, FRAME_MS)
            }
        }
    }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.parseColor("#0B2E1A"))
        val pad = dp(12)
        setPadding(pad, pad, pad, pad)

        toneGenerator = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 60)
        } catch (_: RuntimeException) {
            null
        }

        val hudRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }

        scoreTextView = createHudLabel("Score: 0", "#F8FAFC")
        comboTextView = createHudLabel("x1", "#FACC15")
        timerTextView = createHudLabel("30s", "#86EFAC")

        hudRow.addView(scoreTextView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        hudRow.addView(comboTextView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(12)
        })
        hudRow.addView(timerTextView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(hudRow)

        boardView = MoleBoardView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        addView(boardView)

        restartButton = Button(context).apply {
            text = "Restart"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#16A34A"))
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(10)
            }
            setOnClickListener { startGame() }
        }
        addView(restartButton)

        startGame()
    }

    private fun createHudLabel(initial: String, colorHex: String): TextView {
        return TextView(context).apply {
            text = initial
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(colorHex))
        }
    }

    private fun startGame() {
        handler.removeCallbacks(tickRunnable)
        score = 0
        combo = 0
        timeLeftMs = GAME_DURATION_MS
        gameOver = false
        isRunning = true
        spawnCooldownMs = 450L
        lastTickMs = System.currentTimeMillis()
        popups.clear()
        for (slot in slots) {
            slot.kind = MoleKind.NONE
            slot.progress = 0f
            slot.elapsedMs = 0L
            slot.durationMs = 0L
            slot.peakHoldMs = 0L
            slot.hit = false
        }
        updateHud()
        boardView.invalidate()
        handler.postDelayed(tickRunnable, FRAME_MS)
    }

    private fun updateGame(dt: Long) {
        timeLeftMs = max(0L, timeLeftMs - dt)
        if (timeLeftMs <= 0L) {
            finishGame()
            return
        }

        spawnCooldownMs -= dt
        if (spawnCooldownMs <= 0L) {
            spawnRandomMole()
            val progressFactor = 1f - (timeLeftMs.toFloat() / GAME_DURATION_MS.toFloat())
            val minDelay = (380L - (progressFactor * 140L).toLong()).coerceAtLeast(220L)
            val maxDelay = (820L - (progressFactor * 300L).toLong()).coerceAtLeast(420L)
            spawnCooldownMs = Random.nextLong(minDelay, maxDelay)
        }

        for (slot in slots) {
            if (slot.kind == MoleKind.NONE) continue
            slot.elapsedMs += dt
            val upMs = 180L
            val downMs = 180L
            val total = upMs + slot.peakHoldMs + downMs
            slot.progress = when {
                slot.elapsedMs < upMs -> slot.elapsedMs.toFloat() / upMs.toFloat()
                slot.elapsedMs < upMs + slot.peakHoldMs -> 1f
                slot.elapsedMs < total -> 1f - ((slot.elapsedMs - upMs - slot.peakHoldMs).toFloat() / downMs.toFloat())
                else -> 0f
            }
            if (slot.elapsedMs >= total) {
                if (!slot.hit && (slot.kind == MoleKind.BROWN || slot.kind == MoleKind.GOLDEN)) {
                    combo = 0
                }
                slot.kind = MoleKind.NONE
                slot.progress = 0f
                slot.hit = false
            }
        }

        val iterator = popups.iterator()
        while (iterator.hasNext()) {
            val popup = iterator.next()
            popup.ageMs += dt
            if (popup.ageMs >= popup.maxAgeMs) {
                iterator.remove()
            }
        }

        updateHud()
    }

    private fun spawnRandomMole() {
        val emptyIndices = slots.indices.filter { slots[it].kind == MoleKind.NONE }
        if (emptyIndices.isEmpty()) return

        val index = emptyIndices[Random.nextInt(emptyIndices.size)]
        val roll = Random.nextFloat()
        val kind = when {
            roll < 0.14f -> MoleKind.GOLDEN
            roll < 0.34f -> MoleKind.BOMB
            else -> MoleKind.BROWN
        }
        val slot = slots[index]
        slot.kind = kind
        slot.elapsedMs = 0L
        slot.progress = 0f
        slot.hit = false
        slot.peakHoldMs = when (kind) {
            MoleKind.GOLDEN -> Random.nextLong(500L, 800L)
            MoleKind.BOMB -> Random.nextLong(700L, 1100L)
            else -> Random.nextLong(650L, 1050L)
        }
        slot.durationMs = slot.peakHoldMs + 360L
    }

    private fun onSlotTapped(index: Int, tapX: Float, tapY: Float) {
        if (!isRunning || gameOver) return
        val slot = slots[index]
        if (slot.kind == MoleKind.NONE || slot.progress < 0.2f || slot.hit) return

        slot.hit = true
        when (slot.kind) {
            MoleKind.BROWN -> {
                combo++
                val mult = comboMultiplier(combo)
                val pts = 10 * mult
                score += pts
                popups.add(HitPopup("+$pts", tapX, tapY, Color.parseColor("#86EFAC")))
                playTone(ToneGenerator.TONE_PROP_BEEP, 70)
            }
            MoleKind.GOLDEN -> {
                combo++
                val mult = comboMultiplier(combo)
                val pts = 25 * mult
                score += pts
                popups.add(HitPopup("+$pts!", tapX, tapY, Color.parseColor("#FDE047")))
                playTone(ToneGenerator.TONE_PROP_ACK, 95)
            }
            MoleKind.BOMB -> {
                combo = 0
                score = max(0, score - 15)
                popups.add(HitPopup("-15", tapX, tapY, Color.parseColor("#F87171")))
                playTone(ToneGenerator.TONE_SUP_ERROR, 140)
            }
            MoleKind.NONE -> Unit
        }
        slot.kind = MoleKind.NONE
        slot.progress = 0f
        updateHud()
        boardView.invalidate()
    }

    private fun comboMultiplier(currentCombo: Int): Int {
        return when {
            currentCombo >= 8 -> 3
            currentCombo >= 4 -> 2
            else -> 1
        }
    }

    private fun updateHud() {
        val secondsLeft = ((timeLeftMs + 999L) / 1000L).toInt()
        scoreTextView.text = "Score: $score"
        val mult = comboMultiplier(combo)
        comboTextView.text = if (combo > 1) "Combo x$mult ($combo)" else "x1"
        timerTextView.text = "${secondsLeft}s"
    }

    private fun finishGame() {
        isRunning = false
        gameOver = true
        handler.removeCallbacks(tickRunnable)
        updateHud()
        playTone(ToneGenerator.TONE_PROP_NACK, 180)
        boardView.invalidate()
        onScore(gameKey, score)
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(toneType, durationMs)
        } catch (_: RuntimeException) {
            // Ignore audio errors on devices without tone support.
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        isRunning = false
        handler.removeCallbacksAndMessages(null)
        try {
            toneGenerator?.release()
        } catch (_: RuntimeException) {
            // Ignore release errors.
        }
        toneGenerator = null
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private inner class MoleBoardView(context: Context) : View(context) {

        private val fieldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14532D")
        }
        private val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E120A")
        }
        private val holeRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3F2A1A")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        private val brownMolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8D5524")
        }
        private val goldenMolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EAB308")
        }
        private val bombPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
        }
        private val bombSparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EF4444")
        }
        private val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
        }
        private val nosePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FCA5A5")
        }
        private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 44f
        }
        private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 0, 0, 0)
        }
        private val overlayTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 56f
        }

        private val fieldRect = RectF()
        private val holeRect = RectF()
        private val moleRect = RectF()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            val boardSize = min(w, h)
            val left = (w - boardSize) / 2f
            val top = (h - boardSize) / 2f
            val cellSize = boardSize / 3f

            fieldRect.set(left, top, left + boardSize, top + boardSize)
            canvas.drawRoundRect(fieldRect, 28f, 28f, fieldPaint)

            for (row in 0 until 3) {
                for (col in 0 until 3) {
                    val idx = row * 3 + col
                    val cx = left + col * cellSize + cellSize / 2f
                    val cy = top + row * cellSize + cellSize * 0.62f
                    val rx = cellSize * 0.34f
                    val ry = cellSize * 0.16f

                    holeRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
                    canvas.drawOval(holeRect, holePaint)
                    canvas.drawOval(holeRect, holeRimPaint)

                    val slot = slots[idx]
                    if (slot.kind != MoleKind.NONE && slot.progress > 0f) {
                        val popHeight = cellSize * 0.42f * slot.progress
                        val mw = cellSize * 0.24f
                        val mTop = cy - popHeight
                        moleRect.set(cx - mw, mTop, cx + mw, cy + ry * 0.25f)

                        canvas.save()
                        canvas.clipRect(cx - cellSize * 0.4f, top + row * cellSize, cx + cellSize * 0.4f, cy + ry * 0.35f)
                        when (slot.kind) {
                            MoleKind.BROWN -> {
                                canvas.drawRoundRect(moleRect, mw, mw, brownMolePaint)
                                drawMoleFace(canvas, cx, mTop + mw * 0.65f, mw)
                            }
                            MoleKind.GOLDEN -> {
                                canvas.drawRoundRect(moleRect, mw, mw, goldenMolePaint)
                                drawMoleFace(canvas, cx, mTop + mw * 0.65f, mw)
                            }
                            MoleKind.BOMB -> {
                                val r = mw * 0.92f
                                val by = mTop + r
                                canvas.drawCircle(cx, by, r, bombPaint)
                                canvas.drawCircle(cx + r * 0.25f, by - r - 6f, 8f, bombSparkPaint)
                            }
                            MoleKind.NONE -> Unit
                        }
                        canvas.restore()
                    }
                }
            }

            for (popup in popups) {
                val frac = (popup.ageMs.toFloat() / popup.maxAgeMs.toFloat()).coerceIn(0f, 1f)
                popupPaint.color = popup.color
                popupPaint.alpha = ((1f - frac) * 255f).toInt()
                canvas.drawText(popup.text, popup.x, popup.y - frac * 70f, popupPaint)
            }

            if (gameOver) {
                canvas.drawRoundRect(fieldRect, 28f, 28f, overlayPaint)
                overlayTextPaint.textSize = cellSize * 0.22f
                canvas.drawText("Time's Up!", fieldRect.centerX(), fieldRect.centerY() - 24f, overlayTextPaint)
                overlayTextPaint.textSize = cellSize * 0.16f
                canvas.drawText("Score: $score", fieldRect.centerX(), fieldRect.centerY() + 36f, overlayTextPaint)
            }
        }

        private fun drawMoleFace(canvas: Canvas, cx: Float, y: Float, mw: Float) {
            val eyeOffset = mw * 0.34f
            canvas.drawCircle(cx - eyeOffset, y, 5f, eyePaint)
            canvas.drawCircle(cx + eyeOffset, y, 5f, eyePaint)
            canvas.drawCircle(cx, y + mw * 0.25f, 7f, nosePaint)
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN) {
                val w = width.toFloat()
                val h = height.toFloat()
                val boardSize = min(w, h)
                val left = (w - boardSize) / 2f
                val top = (h - boardSize) / 2f
                val cellSize = boardSize / 3f

                val x = event.x
                val y = event.y
                if (x >= left && x <= left + boardSize && y >= top && y <= top + boardSize) {
                    val col = ((x - left) / cellSize).toInt().coerceIn(0, 2)
                    val row = ((y - top) / cellSize).toInt().coerceIn(0, 2)
                    val idx = row * 3 + col
                    onSlotTapped(idx, x, y)
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }

    companion object {
        private const val GAME_DURATION_MS = 30_000L
        private const val FRAME_MS = 33L
    }
}
