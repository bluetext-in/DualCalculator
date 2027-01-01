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
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.core.StageSession

internal class SwatCanvasView(
    context: Context, private val gameId: String, private val speedScale: Float,
    private val onScore: (String, Int) -> Unit
) : View(context) {
    internal data class Target(var x: Float = 0f, var y: Float = 0f, var vx: Float = 0f, var vy: Float = 0f,
                               var active: Boolean = false, var decoy: Boolean = false, var phase: Float = 0f)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    internal val targets = Array(8) { Target() }
    private val leafX = FloatArray(24) { Random.nextFloat() }
    private val leafY = FloatArray(24) { Random.nextFloat() }
    internal val splatX = FloatArray(48); internal val splatY = FloatArray(48)
    internal val splatLife = FloatArray(48); internal val splatColor = IntArray(48)
    internal var splatNext = 0; internal var liveCount = 3
    internal var score = 0; internal var streak = 0; internal var timeLeft = 30f
    internal var lastFrame = 0L; internal var started = false; internal var paused = false
    internal var resultSent = false; internal var best = 0; internal var shake = 0f
    internal var stageLevel = 1
    internal var stageSession: StageSession? = null
    internal var shownSecond = -1; internal var shownScore = -1; private var hud = ""
    internal var shownStreak = -1
    internal var popUntil = 0L; internal var popText = ""
    private var tone: ToneGenerator? = makeTone()

    init { setLayerType(View.LAYER_TYPE_HARDWARE, null); prepareTargets() }
    private fun makeTone() = try { ToneGenerator(AudioManager.STREAM_MUSIC, 55) } catch (_: RuntimeException) { null }
    private fun prepareTargets() {
        for (i in 0..4) resetTarget(targets[i], i >= 3)
    }
    private fun resetTarget(t: Target, decoy: Boolean) {
        t.x = 0.12f + Random.nextFloat() * 0.76f; t.y = 0.28f + Random.nextFloat() * 0.48f
        val tier = speedScale * (0.8f + stageLevel * 0.04f)
        t.vx = (if (Random.nextBoolean()) 1f else -1f) * (0.08f + Random.nextFloat() * 0.14f) * tier
        t.vy = (if (Random.nextBoolean()) 1f else -1f) * (0.04f + Random.nextFloat() * 0.12f) * tier
        t.phase = Random.nextFloat() * 6f; t.decoy = decoy; t.active = true
    }
    fun pauseGame() { paused = true }
    fun resumeGame() { paused = false; lastFrame = SystemClock.uptimeMillis(); invalidate() }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (tone == null) tone = makeTone(); lastFrame = SystemClock.uptimeMillis() }
    override fun onDetachedFromWindow() { tone?.release(); tone = null; super.onDetachedFromWindow() }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN) return true
        if (!started || timeLeft <= 0f) {
            if (timeLeft <= 0f) resetRun()
            started = true; invalidate(); return true
        }
        val nx = e.x / width.coerceAtLeast(1); val ny = e.y / height.coerceAtLeast(1)
        for (t in targets) {
            if (!t.active || kotlin.math.abs(nx - t.x) > 0.075f || kotlin.math.abs(ny - t.y) > 0.075f) continue
            if (t.decoy) {
                timeLeft = (timeLeft - 1.5f).coerceAtLeast(0f); streak = 0
                popText = "DECOY · −1.5s"; tone?.startTone(ToneGenerator.TONE_PROP_NACK, 90)
                performHapticFeedback(HapticFeedbackConstants.REJECT)
                resetTarget(t, true)
            } else {
                streak++; score += 10 * min(streak, 8)
                popText = if (streak > 1) "STREAK ×${min(streak, 8)}" else "NICE HIT"
                tone?.startTone(if (streak > 3) ToneGenerator.TONE_CDMA_CONFIRM else ToneGenerator.TONE_PROP_BEEP2, 60)
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                burst(e.x, e.y)
                liveCount = min(6, 3 + score / 100)
                t.active = false
                for (i in targets.indices) {
                    if (i < liveCount && !targets[i].active) resetTarget(targets[i], false)
                    else if (i >= liveCount && i < liveCount + 2 && !targets[i].active) resetTarget(targets[i], true)
                }
            }
            popUntil = SystemClock.uptimeMillis() + 420L
            return true
        }
        streak = 0
        shake = 1f
        tone?.startTone(ToneGenerator.TONE_PROP_NACK, 35)
        return true
    }

    internal fun resetRun(level: Int = 1) {
        stageLevel = level.coerceIn(1, 30)
        score = 0; streak = 0; timeLeft = 30f; liveCount = 3
        resultSent = false; started = false; shake = 0f; prepareTargets(); lastFrame = SystemClock.uptimeMillis()
    }
    internal fun beginStage(level: Int) { resetRun(level); started = true; invalidate() }
    private fun burst(x: Float, y: Float) {
        for (i in 0 until 10) {
            val n = splatNext++ % splatLife.size
            splatX[n] = x + Random.nextFloat() * 30f - 15f; splatY[n] = y + Random.nextFloat() * 24f - 12f
            splatLife[n] = 0.42f; splatColor[n] = if (streak > 3) Color.rgb(255, 197, 71) else Color.rgb(87, 242, 184)
        }
    }
    override fun onDraw(c: Canvas) {
        super.onDraw(c); val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
        val now = SystemClock.uptimeMillis(); val dt = if (lastFrame == 0L) 0f else ((now - lastFrame) / 1000f).coerceIn(0f, 0.05f)
        lastFrame = now
        if (started && !paused && timeLeft > 0f) update(dt)
        drawScene(c, w, h, now)
        if (started && !paused && timeLeft > 0f) postInvalidateOnAnimation()
    }
    private fun update(dt: Float) {
        timeLeft -= dt
        shake = (shake - dt * 4f).coerceAtLeast(0f)
        for (t in targets) if (t.active) {
            t.phase += dt * 5f
            t.x += t.vx * dt; t.y += t.vy * dt
            if (t.x < 0.09f || t.x > 0.91f) t.vx = -t.vx
            if (t.y < 0.24f || t.y > 0.82f) t.vy = -t.vy
        }
        for (i in splatLife.indices) if (splatLife[i] > 0f) splatLife[i] -= dt
        if (timeLeft <= 0f) {
            timeLeft = 0f; best = max(best, score)
            if (!resultSent) {
                resultSent = true
                if (stageSession != null) stageSession?.finish(score, score > 0, metric = score, title = "Round complete")
                else onScore(gameId, score)
            }
            tone?.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 180)
            performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        }
    }
    private fun drawScene(c: Canvas, w: Float, h: Float, now: Long) {
        c.drawColor(Color.rgb(5, 11, 13))
        paint.color = Color.rgb(11, 32, 31); c.drawRect(0f, h * 0.18f, w, h, paint)
        for (i in leafX.indices) {
            val x = leafX[i] * w; val y = (leafY[i] * h + (now % 30000L).toFloat() * (0.006f + i % 3 * 0.001f)) % h
            paint.color = if (i % 2 == 0) 0x5538A876 else 0x445CCB91
            c.drawOval(x, y, x + 20f + i % 4 * 4f, y + 7f, paint)
        }
        paint.color = 0xFF172A2A.toInt(); c.drawRoundRect(w * 0.05f, h * 0.15f, w * 0.95f, h * 0.88f, 28f, 28f, paint)
        paint.color = 0xFFB4F0D3.toInt(); paint.textAlign = Paint.Align.CENTER; paint.textSize = 23f
        val seconds = timeLeft.toInt().coerceAtLeast(0)
        if (shownScore != score || shownSecond != seconds || shownStreak != streak) {
            shownScore = score; shownSecond = seconds; shownStreak = streak
            hud = "SCORE $score   ·   STREAK $streak   ·   00:${if (seconds < 10) "0" else ""}$seconds"
        }
        c.drawText(hud, w / 2f, 48f, paint)
        for (t in targets) if (t.active) drawTarget(c, w * t.x, h * t.y, 22f + kotlin.math.sin(t.phase) * 2f, t.decoy)
        for (i in splatLife.indices) if (splatLife[i] > 0f) {
            paint.color = splatColor[i]; paint.alpha = (splatLife[i] / 0.42f * 230f).toInt()
            c.drawCircle(splatX[i], splatY[i], 3f + 5f * (1f - splatLife[i] / 0.42f), paint)
        }
        paint.alpha = 255
        if (!started) drawCard(c, w, h, "MICRO SAFARI", "Tap to begin · hit beetles, avoid decoys")
        else if (timeLeft <= 0f) drawCard(c, w, h, "ROUND CLEAR", "Score $score · best $best · tap to replay")
        else if (now < popUntil) { paint.color = Color.WHITE; paint.textSize = 22f; c.drawText(popText, w / 2f, h * 0.22f, paint) }
    }
    private fun drawTarget(c: Canvas, x: Float, y: Float, r: Float, decoy: Boolean) {
        paint.color = if (decoy) Color.rgb(180, 88, 88) else Color.rgb(46, 204, 136)
        c.drawCircle(x, y, r * 1.5f, paint)
        paint.color = if (decoy) Color.rgb(229, 143, 144) else Color.rgb(15, 83, 62)
        c.drawOval(x - r, y - r * 0.72f, x + r, y + r * 0.72f, paint)
        paint.color = if (decoy) Color.rgb(75, 42, 50) else Color.rgb(8, 43, 34)
        c.drawOval(x - r * 0.62f, y - r * 0.8f, x + r * 0.62f, y + r * 0.8f, paint)
        paint.color = Color.argb(190, 240, 255, 238)
        c.drawLine(x - r * 0.35f, y - r * 0.8f, x - r * 0.7f, y - r * 1.35f, paint)
        c.drawLine(x + r * 0.35f, y - r * 0.8f, x + r * 0.7f, y - r * 1.35f, paint)
        if (decoy) { paint.color = Color.WHITE; c.drawLine(x - r, y - r, x + r, y + r, paint) }
    }
    private fun drawCard(c: Canvas, w: Float, h: Float, title: String, line: String) {
        paint.color = 0xE90B1220.toInt(); c.drawRoundRect(w * 0.08f, h * 0.4f, w * 0.92f, h * 0.61f, 24f, 24f, paint)
        paint.color = Color.WHITE; paint.textAlign = Paint.Align.CENTER; paint.textSize = 30f; c.drawText(title, w / 2f, h * 0.48f, paint)
        paint.textSize = 16f; c.drawText(line, w / 2f, h * 0.54f, paint)
    }
}
