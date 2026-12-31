package `in`.bluetext.dualcalculator.games.core

fun interface FrameStep {
    fun step(seconds: Float)
}

/** Substep at 120 Hz and bound catch-up after a stall. No boxed Float callbacks. */
class FixedStepClock {
    private var remaining = 0f
    val interpolation get() = remaining / STEP

    fun reset() { remaining = 0f }

    fun advance(elapsed: Float, tick: FrameStep) {
        remaining += elapsed.coerceIn(0f,STEP * 12)
        while (remaining >= STEP) {
            remaining -= STEP
            tick.step(STEP)
        }
    }

    public companion object {
        const val STEP = 1f / 120f
    }
}
