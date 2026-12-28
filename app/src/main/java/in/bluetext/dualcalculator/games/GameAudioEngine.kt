package `in`.bluetext.dualcalculator.games

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight, zero-dependency procedural PCM synthesizer for arcade SFX and
 * looping chiptune background music (modeled after BlueTEXT theme-games.js).
 */
class GameAudioEngine(
    private val isSfxOn: () -> Boolean,
    private val isMusicOn: () -> Boolean
) {
    private val sampleRate = 22050
    @Volatile private var musicRunning = false
    private var musicThread: Thread? = null
    private var musicTrack: AudioTrack? = null

    fun playSfx(name: String) {
        if (!isSfxOn()) return
        Thread {
            try {
                val samples = when (name) {
                    "click" -> tone(880.0, 0.045, "square", 0.16)
                    "coin" -> concat(
                        tone(988.0, 0.06, "square", 0.18),
                        tone(1319.0, 0.18, "square", 0.18)
                    )
                    "jump" -> sweep(240.0, 560.0, 0.12, "triangle", 0.22)
                    "pop" -> sweep(520.0, 180.0, 0.09, "sine", 0.24)
                    "hit" -> concat(
                        sweep(220.0, 90.0, 0.12, "sawtooth", 0.22),
                        noise(0.08, 0.18)
                    )
                    "level" -> concat(
                        tone(523.0, 0.09, "triangle", 0.22),
                        tone(659.0, 0.09, "triangle", 0.22),
                        tone(784.0, 0.09, "triangle", 0.22),
                        tone(1046.0, 0.20, "triangle", 0.24)
                    )
                    "win" -> concat(
                        tone(523.0, 0.10, "square", 0.18),
                        tone(659.0, 0.10, "square", 0.18),
                        tone(784.0, 0.10, "square", 0.18),
                        tone(1046.0, 0.30, "triangle", 0.24)
                    )
                    "over" -> concat(
                        tone(392.0, 0.15, "sawtooth", 0.18),
                        tone(330.0, 0.15, "sawtooth", 0.18),
                        tone(262.0, 0.15, "sawtooth", 0.18),
                        tone(196.0, 0.28, "sawtooth", 0.20)
                    )
                    else -> tone(660.0, 0.06, "triangle", 0.18)
                }
                playPcm(samples)
            } catch (_: Exception) {}
        }.start()
    }

    fun startMusic() {
        if (!isMusicOn() || musicRunning) return
        musicRunning = true
        musicThread = Thread {
            try {
                // 124 BPM A-minor chiptune loop (Am, F, C, G) — 8 eighth-note steps per bar
                val stepSec = 60.0 / 124.0 / 2.0
                val root = 45 // A2
                val progression = listOf(
                    0 to intArrayOf(0, 3, 7),
                    8 to intArrayOf(0, 4, 7),
                    3 to intArrayOf(0, 4, 7),
                    10 to intArrayOf(0, 3, 7)
                )
                val arp = intArrayOf(0, 1, 2, 3, 2, 1, 2, 1)

                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, sampleRate / 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                musicTrack = track
                track.play()

                var step = 0
                while (musicRunning && isMusicOn()) {
                    val bar = (step / 8) % progression.size
                    val s = step % 8
                    val (offset, tones) = progression[bar]
                    val chordRoot = root + offset
                    val a = arp[s]
                    val ai = a % tones.size
                    val oct = if (a >= tones.size) 12 else 0
                    val leadMidi = chordRoot + 24 + tones[ai] + oct
                    val leadFreq = 440.0 * 2.0.pow((leadMidi - 69) / 12.0)
                    val bassFreq = 440.0 * 2.0.pow((chordRoot - 12 - 69) / 12.0)

                    val len = (sampleRate * stepSec).toInt()
                    val buf = ShortArray(len)
                    val hasBass = (s == 0 || s == 4 || s == 6)
                    for (i in 0 until len) {
                        val t = i.toDouble() / sampleRate
                        val env = exp(-t * 6.5)
                        val lead = (if (sin(2.0 * PI * leadFreq * t) >= 0) 1.0 else -1.0) * 0.055 * env
                        val bass = if (hasBass) sin(2.0 * PI * bassFreq * t) * 0.08 * exp(-t * 4.0) else 0.0
                        val mixed = (lead + bass).coerceIn(-0.9, 0.9)
                        buf[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(buf, 0, buf.size)
                    step++
                }
            } catch (_: Exception) {
            } finally {
                stopTrackOnly()
                musicRunning = false
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun stopMusic() {
        musicRunning = false
        stopTrackOnly()
        musicThread = null
    }

    private fun stopTrackOnly() {
        try {
            musicTrack?.pause()
            musicTrack?.flush()
            musicTrack?.release()
        } catch (_: Exception) {}
        musicTrack = null
    }

    private fun tone(freq: Double, dur: Double, wave: String, vol: Double): ShortArray {
        val len = (sampleRate * dur).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * (4.5 / dur))
            val raw = when (wave) {
                "square" -> if (sin(2.0 * PI * freq * t) >= 0) 1.0 else -1.0
                "sawtooth" -> 2.0 * ((freq * t) % 1.0) - 1.0
                "triangle" -> (2.0 / PI) * kotlin.math.asin(sin(2.0 * PI * freq * t))
                else -> sin(2.0 * PI * freq * t)
            }
            out[i] = ((raw * vol * env).coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun sweep(f0: Double, f1: Double, dur: Double, wave: String, vol: Double): ShortArray {
        val len = (sampleRate * dur).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val frac = i.toDouble() / len
            val freq = f0 + (f1 - f0) * frac
            phase += 2.0 * PI * freq / sampleRate
            val env = 1.0 - frac
            val raw = when (wave) {
                "sawtooth" -> ((phase / PI) % 2.0) - 1.0
                "triangle" -> (2.0 / PI) * kotlin.math.asin(sin(phase))
                else -> sin(phase)
            }
            out[i] = ((raw * vol * env).coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun noise(dur: Double, vol: Double): ShortArray {
        val len = (sampleRate * dur).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val env = (1.0 - i.toDouble() / len).pow(2.0)
            val raw = Random.nextDouble(-1.0, 1.0)
            out[i] = ((raw * vol * env).coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun concat(vararg arrays: ShortArray): ShortArray {
        val total = arrays.sumOf { it.size }
        val res = ShortArray(total)
        var pos = 0
        for (a in arrays) {
            a.copyInto(res, pos)
            pos += a.size
        }
        return res
    }

    private fun playPcm(samples: ShortArray) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(samples, 0, samples.size)
        track.play()
        Thread.sleep(((samples.size * 1000L) / sampleRate) + 40L)
        track.release()
    }
}
