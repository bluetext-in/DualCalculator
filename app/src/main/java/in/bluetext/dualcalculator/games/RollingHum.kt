package `in`.bluetext.dualcalculator.games

import android.media.SoundPool

internal class RollingHum {
    private var stream = 0
    private var lastRate = 0f

    fun update(pool: SoundPool, sample: Int, rate: Float) {
        if (rate <= 0f) {
            if (stream != 0) pool.stop(stream)
            stream = 0
        } else if (stream == 0) {
            stream = pool.play(sample, 0.16f, 0.16f, 2, -1, rate)
            lastRate = rate
        } else if (kotlin.math.abs(rate - lastRate) >= 0.01f) {
            pool.setRate(stream, rate)
            lastRate = rate
        }
    }
}
