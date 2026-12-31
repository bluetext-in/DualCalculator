package `in`.bluetext.dualcalculator.games.core

import android.view.Choreographer

/**
 * Shared Choreographer-driven frame loop with delta-time clamping (max 33 ms)
 * so physics stay smooth and frame-rate independent with zero per-frame allocations.
 */
class GameLoop(private val onTick: FrameStep) : Choreographer.FrameCallback {

    private var choreographer: Choreographer? = null
    private var lastFrameNanos: Long = 0L
    private var speedScale: Float = 1f
    private val clock = FixedStepClock()
    val interpolation get() = clock.interpolation
    var isRunning: Boolean = false
        private set
    var isPaused: Boolean = false
        private set

    fun setSpeedScale(scale: Float) {
        speedScale = scale.coerceIn(0.1f, 3f)
    }

    fun start() {
        if (isRunning) return
        isRunning = true
        isPaused = false
        lastFrameNanos = 0L
        clock.reset()
        val ch = choreographer ?: Choreographer.getInstance().also { choreographer = it }
        ch.postFrameCallback(this)
    }

    fun pause() {
        if (!isRunning || isPaused) return
        isPaused = true
        clock.reset()
        choreographer?.removeFrameCallback(this)
        lastFrameNanos = 0L
    }

    fun resume() {
        if (!isRunning || !isPaused) return
        isPaused = false
        lastFrameNanos = 0L
        val ch = choreographer ?: Choreographer.getInstance().also { choreographer = it }
        ch.postFrameCallback(this)
    }

    fun stop() {
        isRunning = false
        clock.reset()
        isPaused = false
        choreographer?.removeFrameCallback(this)
        lastFrameNanos = 0L
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isRunning || isPaused) return
        val dt = computeClampedDt(lastFrameNanos, frameTimeNanos, speedScale)
        lastFrameNanos = frameTimeNanos
        clock.advance(dt,onTick)
        if (isRunning && !isPaused) {
            choreographer?.postFrameCallback(this)
        }
    }

    companion object {
        const val MAX_DT_SECONDS = 0.033f
        private const val DEFAULT_DT_SECONDS = 1f / 60f

        internal fun computeClampedDt(prevNanos: Long, nowNanos: Long, scale: Float = 1f): Float {
            if (prevNanos == 0L || nowNanos <= prevNanos) {
                return (DEFAULT_DT_SECONDS * scale).coerceAtMost(MAX_DT_SECONDS * scale)
            }
            val raw = (nowNanos - prevNanos) / 1_000_000_000f
            return raw.coerceIn(0.001f, MAX_DT_SECONDS) * scale
        }
    }
}
