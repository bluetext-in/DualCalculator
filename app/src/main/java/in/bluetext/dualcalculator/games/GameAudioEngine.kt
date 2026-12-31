package `in`.bluetext.dualcalculator.games

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

class GameAudioEngine(
    private val isSfxOn: () -> Boolean,
    private val isMusicOn: () -> Boolean
) {
    private val sampleRate = GameAudioSynth.SAMPLE_RATE
    @Volatile private var musicRunning = false
    private var musicThread: Thread? = null
    private var musicTrack: AudioTrack? = null

    fun playSfx(name: String) {
        if (!isSfxOn()) return
        Thread {
            try {
                val samples = when (name) {
                    "click" -> GameAudioSynth.tone(880.0, 0.045, "square", 0.16)
                    "coin" -> GameAudioSynth.concat(
                        GameAudioSynth.tone(988.0, 0.06, "square", 0.18),
                        GameAudioSynth.tone(1319.0, 0.18, "square", 0.18)
                    )
                    "jump" -> GameAudioSynth.sweep(240.0, 560.0, 0.12, "triangle", 0.22)
                    "pop" -> GameAudioSynth.sweep(520.0, 180.0, 0.09, "sine", 0.24)
                    "hit" -> GameAudioSynth.concat(
                        GameAudioSynth.sweep(220.0, 90.0, 0.12, "sawtooth", 0.22),
                        GameAudioSynth.noise(0.08, 0.18)
                    )
                    "level" -> GameAudioSynth.concat(
                        GameAudioSynth.tone(523.0, 0.09, "triangle", 0.22),
                        GameAudioSynth.tone(659.0, 0.09, "triangle", 0.22),
                        GameAudioSynth.tone(784.0, 0.09, "triangle", 0.22),
                        GameAudioSynth.tone(1046.0, 0.20, "triangle", 0.24)
                    )
                    "win" -> GameAudioSynth.concat(
                        GameAudioSynth.tone(523.0, 0.10, "square", 0.18),
                        GameAudioSynth.tone(659.0, 0.10, "square", 0.18),
                        GameAudioSynth.tone(784.0, 0.10, "square", 0.18),
                        GameAudioSynth.tone(1046.0, 0.30, "triangle", 0.24)
                    )
                    "over" -> GameAudioSynth.concat(
                        GameAudioSynth.tone(392.0, 0.15, "sawtooth", 0.18),
                        GameAudioSynth.tone(330.0, 0.15, "sawtooth", 0.18),
                        GameAudioSynth.tone(262.0, 0.15, "sawtooth", 0.18),
                        GameAudioSynth.tone(196.0, 0.28, "sawtooth", 0.20)
                    )
                    else -> GameAudioSynth.tone(660.0, 0.06, "triangle", 0.18)
                }
                GameAudioSynth.playPcm(samples)
            } catch (_: Exception) {}
        }.start()
    }

    fun startMusic() {
        if (!isMusicOn() || musicRunning) return
        musicRunning = true
        musicThread = Thread {
            try {
                val stepSec = 60.0 / 124.0 / 2.0
                val root = 45
                val progression = listOf(
                    0 to intArrayOf(0, 3, 7),
                    8 to intArrayOf(0, 4, 7),
                    3 to intArrayOf(0, 4, 7),
                    10 to intArrayOf(0, 3, 7)
                )
                val arp = intArrayOf(0, 1, 2, 3, 2, 1, 2, 1)
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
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
                    val leadMidi = chordRoot + 24 + tones[a % tones.size] + if (a >= tones.size) 12 else 0
                    val leadFreq = 440.0 * 2.0.pow((leadMidi - 69) / 12.0)
                    val bassFreq = 440.0 * 2.0.pow((chordRoot - 12 - 69) / 12.0)
                    val len = (sampleRate * stepSec).toInt()
                    val buf = ShortArray(len)
                    val hasBass = (s == 0 || s == 4 || s == 6)
                    for (i in 0 until len) {
                        val t = i.toDouble() / sampleRate
                        val lead = (if (sin(2.0 * PI * leadFreq * t) >= 0) 1.0 else -1.0) * 0.055 * exp(-t * 6.5)
                        val bass = if (hasBass) sin(2.0 * PI * bassFreq * t) * 0.08 * exp(-t * 4.0) else 0.0
                        buf[i] = ((lead + bass).coerceIn(-0.9, 0.9) * Short.MAX_VALUE).toInt().toShort()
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
}
