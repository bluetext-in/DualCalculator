package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.core.StageSession

internal class SnakeCanvasView(
    context: Context, private val gameId: String, private val accent: Int, private val speedScale: Float,
    private val onScore: (String, Int) -> Unit
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    internal val rows = IntArray(256)
    internal val cols = IntArray(256)
    internal val walls = BooleanArray(256)
    internal val pX = FloatArray(48); internal val pY = FloatArray(48)
    internal val pLife = FloatArray(48); internal val pColor = IntArray(48)
    internal var pNext = 0
    internal var length = 3; internal var dirR = 0; internal var dirC = 1
    internal var queuedR = 0; internal var queuedC = 1
    internal var foodR = 3; internal var foodC = 9; internal var foodKind = 0
    internal var score = 0; internal var level = 1; internal var foodCount = 0
    internal var started = false; internal var paused = false; internal var alive = true
    internal var resultSent = false; internal var lastFrame = 0L; internal var accumulator = 0f
    internal var stageSession: StageSession? = null
    private var touchX = 0f; private var touchY = 0f; internal var prevHeadR = 6f; internal var prevHeadC = 6f
    private var labelScore = ""; private var shownScore = -1; private var shownLevel = -1
    private var tone: ToneGenerator? = makeTone()

    init { setLayerType(View.LAYER_TYPE_HARDWARE, null); resetRun() }
    private fun makeTone() = try { ToneGenerator(AudioManager.STREAM_MUSIC, 55) } catch (_: RuntimeException) { null }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (tone == null) tone = makeTone(); lastFrame = SystemClock.uptimeMillis() }
    override fun onDetachedFromWindow() { tone?.release(); tone = null; super.onDetachedFromWindow() }
    fun pauseGame() { paused = true }
    fun resumeGame() { paused = false; lastFrame = SystemClock.uptimeMillis(); invalidate() }

    internal fun resetRun(startLevel: Int = 1) {
        rows[0] = 6; cols[0] = 6; rows[1] = 6; cols[1] = 5; rows[2] = 6; cols[2] = 4
        length = 3; dirR = 0; dirC = 1; queuedR = 0; queuedC = 1
        score = 0; level = startLevel.coerceIn(1, 12); foodCount = 0; started = false; alive = true; resultSent = false
        accumulator = 0f; resultSent = false; makeMaze(); placeFood()
    }
    internal fun beginStage(stageId: Int) { resetRun(stageId); started = true; invalidate() }

    private fun makeMaze() {
        walls.fill(false)
        if (level < 2) return
        val column = 3 + level % 10
        for (r in 2..13) if (r != 5 + level % 4 && r != 10) walls[r * 16 + column] = true
        if (level >= 5) {
            val row = 3 + level % 8
            for (c in 3..12) if (c != 7 + level % 3) walls[row * 16 + c] = true
        }
    }

    private fun placeFood() {
        var cell: Int
        do { cell = Random.nextInt(256) } while (walls[cell] || occupied(cell / 16, cell % 16))
        foodR = cell / 16; foodC = cell % 16; foodKind = if (Random.nextInt(5) == 0) 1 else 0
    }

    private fun occupied(r: Int, c: Int): Boolean {
        for (i in 0 until length) if (rows[i] == r && cols[i] == c) return true
        return false
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) { touchX = e.x; touchY = e.y; return true }
        if (e.actionMasked != MotionEvent.ACTION_UP) return true
        if (!alive) { resetRun(); invalidate(); return true }
        val dx = e.x - touchX; val dy = e.y - touchY
        if (abs(dx) < 28f && abs(dy) < 28f) {
            if (!started) started = true
            invalidate()
            return true
        }
        if (!started) started = true
        if (abs(dx) > abs(dy)) { queuedR = 0; queuedC = if (dx > 0f) 1 else -1 }
        else { queuedR = if (dy > 0f) 1 else -1; queuedC = 0 }
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        invalidate()
        return true
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f || h <= 0f) return
        val now = SystemClock.uptimeMillis()
        val dt = if (lastFrame == 0L) 0f else ((now - lastFrame) / 1000f).coerceIn(0f, 0.05f)
        lastFrame = now
        if (started && alive && !paused) tick(dt)
        drawBoard(c, w, h)
        if (!paused && (started || !alive)) postInvalidateOnAnimation()
    }

    private fun tick(dt: Float) {
        accumulator += dt
        val interval = (0.19f / speedScale.coerceAtLeast(0.5f) / (1f + (level - 1) / 10f)).coerceAtLeast(0.075f)
        while (accumulator >= interval && alive) { accumulator -= interval; step() }
        for (i in pLife.indices) if (pLife[i] > 0f) pLife[i] -= dt
    }

    private fun step() {
        if (queuedR != -dirR || queuedC != -dirC) { dirR = queuedR; dirC = queuedC }
        prevHeadR = rows[0].toFloat(); prevHeadC = cols[0].toFloat()
        val nr = rows[0] + dirR; val nc = cols[0] + dirC
        if (nr !in 0..15 || nc !in 0..15 || walls[nr * 16 + nc] || occupied(nr, nc)) { endRun(); return }
        for (i in length.coerceAtMost(rows.lastIndex) downTo 1) { rows[i] = rows[i - 1]; cols[i] = cols[i - 1] }
        rows[0] = nr; cols[0] = nc
        if (nr == foodR && nc == foodC) {
            if (length < rows.size) length++
            score += if (foodKind == 1) 30 else 10
            foodCount++
            tone?.startTone(if (foodKind == 1) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP2, 55)
            performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            spawnBurst(foodC, foodR, if (foodKind == 1) Color.YELLOW else accent)
            if (foodCount >= 5) {
                foodCount = 0
                if (stageSession != null) {
                    stageSession?.finish(score, true, metric = score, title = "Maze $level cleared")
                    return
                }
                if (level < 12) { level++; makeMaze(); tone?.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 120) }
            }
            placeFood()
        }
    }

    private fun endRun() {
        alive = false
        if (!resultSent) {
            resultSent = true
            if (stageSession != null) stageSession?.finish(score, false, metric = score, title = "Signal lost", levelCompleted = false)
            else onScore(gameId, score)
        }
        tone?.startTone(ToneGenerator.TONE_SUP_ERROR, 180)
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    private fun spawnBurst(col: Int, row: Int, color: Int) {
        for (i in 0 until 8) {
            val n = pNext++ % pLife.size
            pX[n] = col.toFloat() + Random.nextFloat() - 0.5f
            pY[n] = row.toFloat() + Random.nextFloat() - 0.5f
            pLife[n] = 0.38f; pColor[n] = color
        }
    }

    private fun drawBoard(c: Canvas, w: Float, h: Float) {
        c.drawColor(Color.rgb(5, 7, 13))
        val cell = min(w - 28f, h - 194f).coerceAtLeast(1f) / 16f
        val ox = (w - cell * 16f) / 2f; val oy = (h - cell * 16f) / 2f + 26f
        paint.color = Color.rgb(13, 24, 39); c.drawRoundRect(ox - 7f, oy - 7f, ox + cell * 16f + 7f, oy + cell * 16f + 7f, 20f, 20f, paint)
        for (i in 0 until 256) {
            val r = i / 16; val col = i % 16
            if (walls[i]) { paint.color = Color.rgb(56, 73, 100); c.drawRoundRect(ox + col * cell + 2f, oy + r * cell + 2f, ox + (col + 1) * cell - 2f, oy + (r + 1) * cell - 2f, 6f, 6f, paint) }
        }
        paint.color = if (foodKind == 1) Color.rgb(255, 204, 93) else Color.rgb(255, 92, 117)
        val pulse = 0.34f + 0.05f * kotlin.math.sin(SystemClock.uptimeMillis() * 0.006).toFloat()
        c.drawCircle(ox + (foodC + 0.5f) * cell, oy + (foodR + 0.5f) * cell, cell * pulse, paint)
        for (i in 0 until length) {
            val r = if (i == 0) prevHeadR + (rows[i] - prevHeadR) * (accumulator / 0.19f).coerceIn(0f, 1f) else rows[i].toFloat()
            val col = if (i == 0) prevHeadC + (cols[i] - prevHeadC) * (accumulator / 0.19f).coerceIn(0f, 1f) else cols[i].toFloat()
            paint.color = if (i == 0) Color.rgb(211, 255, 238) else accent
            c.drawRoundRect(ox + col * cell + 2f, oy + r * cell + 2f, ox + (col + 1f) * cell - 2f, oy + (r + 1f) * cell - 2f, cell * 0.24f, cell * 0.24f, paint)
            if (i == 0) { paint.color = Color.WHITE; c.drawCircle(ox + (col + 0.68f) * cell, oy + (r + 0.32f) * cell, cell * 0.07f, paint) }
        }
        for (i in pLife.indices) if (pLife[i] > 0f) {
            paint.color = pColor[i]; paint.alpha = (pLife[i] / 0.38f * 220f).toInt()
            c.drawCircle(ox + (pX[i] + 0.5f) * cell, oy + (pY[i] + 0.5f) * cell, cell * 0.08f, paint)
        }
        paint.alpha = 255; paint.color = Color.WHITE; paint.textAlign = Paint.Align.CENTER; paint.textSize = 23f
        if (shownScore != score || shownLevel != level) { shownScore = score; shownLevel = level; labelScore = "SCORE $score   ·   MAZE $level / 12" }
        c.drawText(labelScore, w / 2f, 42f, paint)
        paint.textSize = 15f
        if (!started && alive) c.drawText("Swipe to start · collect five signals to enter next maze", w / 2f, oy + cell * 16f + 35f, paint)
        if (!alive) {
            paint.color = 0xDD05070D.toInt(); c.drawRect(0f, 0f, w, h, paint)
            paint.color = Color.WHITE; paint.textSize = 30f; c.drawText("SIGNAL LOST", w / 2f, h * 0.47f, paint)
            paint.textSize = 17f; c.drawText("Score $score · tap to replay", w / 2f, h * 0.53f, paint)
        }
    }
}
