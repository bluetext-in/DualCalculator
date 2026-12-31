package `in`.bluetext.dualcalculator.games

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

internal fun MusicTheme.renderStep(step: Int, gain: Float, buf: ShortArray): Int {
    val (offset, tones) = progression[(step / 8) % progression.size]
    val s = step % 8
    val root = rootMidi + offset
    val a = arp[s]
    val leadHz = GameAudioSynth.noteFreq(root + 24 + tones[a % tones.size] + if (a >= tones.size) 12 else 0)
    val bassHz = GameAudioSynth.noteFreq(root - 12)
    val rate = GameAudioSynth.SAMPLE_RATE
    val len = (rate * 30.0 / bpm).toInt()
    val hasBass = s == 0 || s == 4 || s == 6
    val ramp = rate * .004
    for (i in 0 until len) {
        val t = i.toDouble() / rate
        val fundamental = 2.0 * PI * leadHz * t
        val wave = sin(fundamental) + if (squareLead) .16 * sin(fundamental * 2) else 0.0
        val lead = wave * leadVol * exp(-t * 6.0)
        val bass = if (hasBass) sin(2.0 * PI * bassHz * t) * bassVol * exp(-t * 4.0) else 0.0
        val envelope = (minOf(i, len - i - 1) / ramp).coerceAtMost(1.0)
        buf[i] = ((lead + bass) * gain * envelope * Short.MAX_VALUE).toInt().toShort()
    }
    return len
}
