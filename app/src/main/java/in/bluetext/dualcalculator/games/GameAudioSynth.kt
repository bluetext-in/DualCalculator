package `in`.bluetext.dualcalculator.games

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

internal object GameAudioSynth {
    const val SAMPLE_RATE = 22050

    fun tone(freq: Double, dur: Double, wave: String, vol: Double): ShortArray {
        val len = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * (4.5 / dur))
            val raw = when (wave) {
                "square" -> if (sin(2.0 * PI * freq * t) >= 0) 1.0 else -1.0
                "sawtooth" -> 2.0 * ((freq * t) % 1.0) - 1.0
                "triangle" -> (2.0 / PI) * asin(sin(2.0 * PI * freq * t))
                else -> sin(2.0 * PI * freq * t)
            }
            out[i] = ((raw * vol * env).coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun sweep(f0: Double, f1: Double, dur: Double, wave: String, vol: Double): ShortArray {
        val len = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val frac = i.toDouble() / len
            val freq = f0 + (f1 - f0) * frac
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = 1.0 - frac
            val raw = when (wave) {
                "sawtooth" -> ((phase / PI) % 2.0) - 1.0
                "triangle" -> (2.0 / PI) * asin(sin(phase))
                else -> sin(phase)
            }
            out[i] = ((raw * vol * env).coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun noise(dur: Double, vol: Double): ShortArray {
        val len = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val env = (1.0 - i.toDouble() / len).pow(2.0)
            val raw = Random.nextDouble(-1.0, 1.0)
            out[i] = ((raw * vol * env).coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun concat(vararg arrays: ShortArray): ShortArray {
        val total = arrays.sumOf { it.size }
        val res = ShortArray(total)
        var pos = 0
        for (a in arrays) {
            a.copyInto(res, pos)
            pos += a.size
        }
        return res
    }

    fun playPcm(samples: ShortArray) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(samples, 0, samples.size)
        track.play()
        Thread.sleep(((samples.size * 1000L) / SAMPLE_RATE) + 40L)
        track.release()
    }
}
