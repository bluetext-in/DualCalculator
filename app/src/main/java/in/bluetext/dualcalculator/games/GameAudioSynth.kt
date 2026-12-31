package `in`.bluetext.dualcalculator.games

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

internal object GameAudioSynth {
    const val SAMPLE_RATE = 22050

    fun noteFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun tone(freq: Double, dur: Double, wave: String, vol: Double): ShortArray {
        val len = (SAMPLE_RATE * dur).toInt().coerceAtLeast(1)
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * (4.5 / dur)) * (i.toDouble() / (SAMPLE_RATE * 0.004)).coerceAtMost(1.0)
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
        val len = (SAMPLE_RATE * dur).toInt().coerceAtLeast(1)
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val frac = i.toDouble() / len
            val freq = f0 + (f1 - f0) * frac
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = (1.0 - frac) * (i.toDouble() / (SAMPLE_RATE * 0.003)).coerceAtMost(1.0)
            val raw = when (wave) {
                "sawtooth" -> ((phase / PI) % 2.0) - 1.0
                "triangle" -> (2.0 / PI) * asin(sin(phase))
                else -> sin(phase)
            }
            out[i] = ((raw * vol * env).coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun noise(dur: Double, vol: Double, decayPow: Double = 2.0): ShortArray {
        val len = (SAMPLE_RATE * dur).toInt().coerceAtLeast(1)
        val out = ShortArray(len)
        for (i in 0 until len) {
            val env = (1.0 - i.toDouble() / len).pow(decayPow)
            val raw = Random.nextDouble(-1.0, 1.0)
            out[i] = ((raw * vol * env).coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    /** Layers multiple PCM buffers (attack + body + tail) starting at sample 0. */
    fun mix(vararg layers: ShortArray): ShortArray {
        val len = layers.maxOfOrNull { it.size } ?: return ShortArray(0)
        val out = ShortArray(len)
        for (i in 0 until len) {
            var sum = 0
            for (a in layers) if (i < a.size) sum += a[i].toInt()
            out[i] = sum.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    fun concat(vararg arrays: ShortArray): ShortArray {
        val res = ShortArray(arrays.sumOf { it.size })
        var pos = 0
        for (a in arrays) { a.copyInto(res, pos); pos += a.size }
        return res
    }

    fun writeWavFile(samples: ShortArray, file: File) {
        file.parentFile?.mkdirs()
        val dataBytes = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(1) // mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()
        val pcm = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) pcm.putShort(s)
        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcm.array())
        }
    }

    fun playPcm(samples: ShortArray, volume: Float = 1f) {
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
        track.setVolume(volume.coerceIn(0f, 1f))
        track.write(samples, 0, samples.size)
        track.play()
        Thread.sleep(((samples.size * 1000L) / SAMPLE_RATE) + 40L)
        track.release()
    }
}
