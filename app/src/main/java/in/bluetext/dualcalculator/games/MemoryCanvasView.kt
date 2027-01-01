package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.core.StageSession

internal class MemoryCanvasView(
    context: Context, private val gameId: String, private val onScore: (String, Int) -> Unit
) : View(context) {
    internal val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    internal val motifPath = Path()
    internal val motifs = IntArray(36); internal val shown = BooleanArray(36); internal val matched = BooleanArray(36)
    internal val flip = FloatArray(36); internal val flipDir = FloatArray(36)
    internal var count = 16; internal var first = -1; internal var second = -1; internal var moves = 0
    internal var pairs = 0; internal var matches = 0; internal var theme = 0
    internal var started = false; internal var paused = false; internal var mismatch = false
    internal var hideAt = 0L; internal var lastFrame = 0L; internal var resultSent = false
    internal var stars = 0; internal var score = 0; internal var title = "CABINET OF CURIOSITIES"
    internal var stageSession: StageSession? = null
    internal var hud = ""; internal var shownMoves = -1; internal var shownMatches = -1; internal var shownStars = -1; internal var shownPairs = -1
    internal var endLabel = ""
    private var tone: ToneGenerator? = makeTone()

    init { setLayerType(View.LAYER_TYPE_HARDWARE, null); pairs = count / 2; shuffleDeck() }
    private fun makeTone() = try { ToneGenerator(AudioManager.STREAM_MUSIC, 50) } catch (_: RuntimeException) { null }
    fun pauseGame() { paused = true }
    fun resumeGame() { paused = false; lastFrame = SystemClock.uptimeMillis(); invalidate() }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (tone == null) tone = makeTone(); lastFrame = SystemClock.uptimeMillis() }
    override fun onDetachedFromWindow() { tone?.release(); tone = null; super.onDetachedFromWindow() }

    private fun shuffleDeck() {
        for (i in 0 until count) { motifs[i] = i / 2; shown[i] = false; matched[i] = false; flip[i] = 0f; flipDir[i] = 0f }
        for (i in count - 1 downTo 1) {
            val j = Random.nextInt(i + 1); val tmp = motifs[i]; motifs[i] = motifs[j]; motifs[j] = tmp
        }
        first = -1; second = -1; moves = 0; matches = 0; mismatch = false; resultSent = false; started = false
        stars = 0; score = 0; refreshHud()
    }
    internal fun beginStage(stageId: Int) {
        count = when (stageId) { 1 -> 16; 2 -> 25; else -> 36 }
        pairs = count / 2
        shuffleDeck()
        started = true
        invalidate()
    }
    private fun refreshHud() {
        if (shownMoves != moves || shownMatches != matches || shownStars != stars || shownPairs != pairs) {
            shownMoves = moves; shownMatches = matches; shownPairs = pairs
            shownStars = stars
            hud = "MOVES $moves   ·   PAIRS $matches / $pairs   ·   STARS $stars"
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN || paused) return true
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f || h <= 0f) return true
        val x = e.x; val y = e.y
        if (!started || matches == pairs) {
            if (matches == pairs && started) {
                pairs = count / 2
                shuffleDeck()
                started = true
                invalidate()
                return true
            }
            if (y < h * 0.32f) {
                count = if (x < w / 3f) 16 else if (x < w * 2f / 3f) 25 else 36
                pairs = count / 2
            } else if (y < h * 0.55f) {
                theme = (x / w * 3f).toInt().coerceIn(0, 2)
                title = when (theme) { 1 -> "BOTANICAL CABINET"; 2 -> "RELIC CABINET"; else -> "ORBITAL CABINET" }
            } else {
                pairs = count / 2
                shuffleDeck()
                started = true
            }
            invalidate(); return true
        }
        if (mismatch) return true
        val side = min(w - 28f, h - 206f).coerceAtLeast(1f)
        val cell = side / kotlin.math.sqrt(count.toFloat())
        val ox = (w - cell * kotlin.math.sqrt(count.toFloat())) / 2f
        val oy = h * 0.25f
        val col = ((x - ox) / cell).toInt(); val row = ((y - oy) / cell).toInt()
        val n = kotlin.math.sqrt(count.toFloat()).toInt()
        if (row !in 0 until n || col !in 0 until n) return true
        val index = row * n + col
        if (matched[index] || shown[index]) return true
        shown[index] = true; flipDir[index] = 1f; tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if (first < 0) first = index else {
            second = index; moves++
            if (motifs[first] == motifs[second]) {
                matched[first] = true; matched[second] = true; matches++
                flipDir[first] = 0f; flipDir[second] = 0f
                tone?.startTone(ToneGenerator.TONE_PROP_ACK, 95)
                performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                first = -1; second = -1
                if (matches == pairs) finishRun()
            } else {
                mismatch = true; hideAt = SystemClock.uptimeMillis() + 650L
                tone?.startTone(ToneGenerator.TONE_PROP_NACK, 70)
            }
        }
        refreshHud(); invalidate(); return true
    }

    private fun finishRun() {
        stars = if (moves <= pairs + pairs / 3) 3 else if (moves <= pairs * 2) 2 else 1
        score = stars * 100 + max(0, 200 - moves)
        shownStars = -1
        endLabel = "CLEARED · $stars STARS · SCORE $score · TAP TO DEAL AGAIN"
        refreshHud()
        if (!resultSent) {
            resultSent = true
            if (stageSession != null) stageSession?.finish(score, true, metric = moves, title = "Memory clear")
            else onScore(gameId, score)
        }
        tone?.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 220)
        performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c); val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
        val now = SystemClock.uptimeMillis(); val dt = if (lastFrame == 0L) 0f else ((now - lastFrame) / 1000f).coerceIn(0f, 0.05f)
        lastFrame = now
        if (!paused) update(dt, now)
        drawScreen(c, w, h)
        if (!paused && (started && (matches < pairs || anyFlip()))) postInvalidateOnAnimation()
    }
    private fun update(dt: Float, now: Long) {
        for (i in 0 until count) {
            if (flipDir[i] == 0f) continue
            flip[i] = (flip[i] + flipDir[i] * dt * 3.5f).coerceIn(0f, 1f)
            if (flip[i] == 1f && flipDir[i] > 0f && matched[i]) flipDir[i] = 0f
            if (flip[i] == 0f && flipDir[i] < 0f) flipDir[i] = 0f
        }
        if (mismatch && now >= hideAt) { flipDir[first] = -1f; flipDir[second] = -1f; mismatch = false }
        if (first >= 0 && !shown[first] && flip[first] <= 0f) first = -1
        if (second >= 0 && !shown[second] && flip[second] <= 0f) { shown[second] = false; second = -1 }
        if (!mismatch && first >= 0 && second >= 0 && flip[first] <= 0f && flip[second] <= 0f) {
            shown[first] = false; shown[second] = false; first = -1; second = -1
        }
    }
    private fun anyFlip(): Boolean { for (i in 0 until count) if (flipDir[i] != 0f) return true; return false }
    private fun drawScreen(c: Canvas, w: Float, h: Float) {
        c.drawColor(Color.rgb(5, 7, 13))
        paint.color = Color.rgb(12, 21, 36); c.drawRoundRect(18f, 16f, w - 18f, h - 18f, 26f, 26f, paint)
        paint.color = Color.WHITE; paint.textAlign = Paint.Align.CENTER; paint.textSize = 23f
        c.drawText(title, w / 2f, 50f, paint)
        paint.textSize = 15f; c.drawText(hud, w / 2f, 78f, paint)
        if (!started) { drawSetup(c, w, h); return }
        val n = kotlin.math.sqrt(count.toFloat()).toInt()
        val cell = min(w - 28f, h - 206f).coerceAtLeast(1f) / n
        val ox = (w - cell * n) / 2f; val oy = h * 0.25f
        for (i in 0 until count) {
            val row = i / n; val col = i % n; val x = ox + col * cell; val y = oy + row * cell
            val angleScale = if (flipDir[i] != 0f) abs(cos(flip[i] * Math.PI).toFloat()).coerceAtLeast(0.08f) else 1f
            val cx = x + cell / 2f; val half = cell * angleScale * 0.46f
            paint.color = 0xAA000000.toInt(); c.drawRoundRect(x + 3f, y + 6f, x + cell - 1f, y + cell - 1f, 12f, 12f, paint)
            paint.color = if (matched[i]) Color.rgb(22, 82, 70) else Color.rgb(24, 39, 59)
            c.drawRoundRect(cx - half, y + 2f, cx + half, y + cell - 5f, 11f, 11f, paint)
            if (shown[i] || matched[i]) {
                if (flipDir[i] == 0f || flip[i] >= 0.5f) drawMotif(c, cx, y + cell / 2f, min(cell * 0.29f, 28f), motifs[i], theme)
            } else drawBack(c, cx, y + cell / 2f, min(cell * 0.26f, 24f))
            paint.color = Color.argb(115, 255, 255, 255); c.drawLine(cx - half + 8f, y + 5f, cx + half - 8f, y + 5f, paint)
        }
        if (matches == pairs) { paint.color = Color.WHITE; paint.textSize = 17f; c.drawText(endLabel, w / 2f, h - 42f, paint) }
    }
    private fun drawSetup(c: Canvas, w: Float, h: Float) {
        val labels = "4 × 4      5 × 5      6 × 6"
        paint.color = Color.rgb(107, 227, 214); paint.textSize = 18f; c.drawText(labels, w / 2f, h * 0.26f, paint)
        paint.color = Color.WHITE; paint.textSize = 16f; c.drawText("Choose a deck · tap below to begin", w / 2f, h * 0.42f, paint)
        paint.color = Color.rgb(125, 186, 255); c.drawText("ORBITAL      BOTANICAL      RELIC", w / 2f, h * 0.49f, paint)
        paint.color = 0xFF172A42.toInt(); c.drawRoundRect(w * 0.18f, h * 0.58f, w * 0.82f, h * 0.68f, 18f, 18f, paint)
        paint.color = Color.WHITE; paint.textSize = 20f; c.drawText("START MATCH", w / 2f, h * 0.64f, paint)
    }
    private fun drawBack(c: Canvas, x: Float, y: Float, r: Float) {
        paint.color = Color.rgb(68, 97, 129); c.drawCircle(x, y, r, paint)
        paint.color = Color.rgb(148, 211, 219); paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.5f
        c.drawCircle(x, y, r * 0.68f, paint); c.drawLine(x - r * 0.42f, y + r * 0.42f, x + r * 0.42f, y - r * 0.42f, paint); paint.style = Paint.Style.FILL
    }
}
