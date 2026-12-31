package `in`.bluetext.dualcalculator.games.core

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Haptic feedback using VibrationEffect predefined effects on API 29+,
 * one-shot amplitude effects on API 26+, and legacy vibrate fallback on API 24–25.
 */
class GameHaptics(
    context: Context,
    private val isEnabled: () -> Boolean
) : GameHapticsPort {

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    override fun light() = trigger(predefined = VibrationEffect.EFFECT_TICK, ms = 12L, amp = 70)

    override fun medium() = trigger(predefined = VibrationEffect.EFFECT_CLICK, ms = 22L, amp = 140)

    override fun heavy() = trigger(predefined = VibrationEffect.EFFECT_HEAVY_CLICK, ms = 42L, amp = 230)

    override fun success() = pattern(longArrayOf(0L, 18L, 45L, 28L), intArrayOf(0, 120, 0, 210))

    override fun error() = pattern(longArrayOf(0L, 35L, 40L, 55L), intArrayOf(0, 200, 0, 220))

    @Suppress("DEPRECATION")
    private fun trigger(predefined: Int, ms: Long, amp: Int) {
        if (!isEnabled()) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                    v.vibrate(VibrationEffect.createPredefined(predefined))
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
                    v.vibrate(VibrationEffect.createOneShot(ms, amp))
                else -> v.vibrate(ms)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun pattern(timings: LongArray, amps: IntArray) {
        if (!isEnabled()) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
            } else {
                v.vibrate(timings, -1)
            }
        }
    }
}
