package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Build
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural game audio engine with low-latency SoundPool SFX preloading,
 * material-specific sounds, combo pitch climb, category music themes,
 * ducking, fade in/out, silent-mode check, and audio focus handling.
 */
class GameAudioEngine(
    private val isSfxOn: () -> Boolean,
    private val isMusicOn: () -> Boolean,
    private val context: Context? = null
) {
    private val sampleRate = GameAudioSynth.SAMPLE_RATE
    private val audioManager = context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var soundPool: SoundPool? = null
    private val soundIds = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val rolling = RollingHum()
    fun rollingRate(rate: Float) {
        val pool = soundPool ?: return
        rolling.update(pool, soundIds["rolling"] ?: return,
            if (rate > 0f && hasAudioFocus && isSfxOn() && isDeviceAudible()) rate else 0f)
    }
    @Volatile private var preloadStarted = false
    @Volatile private var musicRunning = false
    @Volatile private var musicTargetGain = 1f
    @Volatile private var duckUntilMs = 0L
    @Volatile private var hasAudioFocus = true
    private var activeCategory = "Arcade"
    private var activeTension = false
    private var musicTrack: AudioTrack? = null
    private var focusRequest: AudioFocusRequest? = null

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change < 0) rollingRate(0f)
        hasAudioFocus = (change == AudioManager.AUDIOFOCUS_GAIN || change == AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        if (!hasAudioFocus && musicRunning) musicTargetGain = 0f else if (musicRunning) musicTargetGain = 1f
    }

    init { preload() }

    fun preload() {
        val ctx = context ?: return
        if (preloadStarted) return
        preloadStarted = true
        val pool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            ).build()
        soundPool = pool
        Thread {
            val dir = File(ctx.cacheDir, "dc_sfx")
            val verFile = File(dir, "version.txt")
            val cachedVer = runCatching { verFile.readText().trim().toInt() }.getOrDefault(0)
            if (cachedVer != GameAudioMaterials.SFX_CACHE_VERSION) {
                runCatching { dir.listFiles()?.forEach { it.delete() } }
                dir.mkdirs()
                runCatching { verFile.writeText(GameAudioMaterials.SFX_CACHE_VERSION.toString()) }
            }
            for (key in GameAudioMaterials.PRELOAD_KEYS) {
                runCatching {
                    val f = File(dir, "$key.wav")
                    if (!f.exists()) GameAudioSynth.writeWavFile(GameAudioMaterials.buildSfx(key), f)
                    soundIds[key] = pool.load(f.absolutePath, 1)
                }
            }
        }.apply { isDaemon = true; start() }
    }

    private fun isDeviceAudible(): Boolean {
        val am = audioManager ?: return true
        return am.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    fun playSfx(name: String, combo: Int = 0) {
        if (!isSfxOn() || !isDeviceAudible()) return
        if (name == "explosion" || name == "win" || name == "level" || name == "over") duckMusic(420L)
        val jitter = 0.96f + Random.nextFloat() * 0.08f
        val rate = (jitter + combo.coerceIn(0, 12) * 0.055f).coerceIn(0.5f, 2.0f)
        val vol = (0.88f + Random.nextFloat() * 0.12f).coerceIn(0f, 1f)
        val id = soundIds[name]
        val pool = soundPool
        if (pool != null && id != null && id > 0) {
            pool.play(id, vol, vol, 1, 0, rate)
            return
        }
        Thread {
            runCatching { GameAudioSynth.playPcm(GameAudioMaterials.buildSfx(name), vol) }
        }.apply { isDaemon = true; start() }
    }

    fun playNote(freqHz: Double, durationSec: Double = 0.25) {
        if (!isSfxOn() || !isDeviceAudible()) return
        Thread {
            runCatching {
                val samples = GameAudioSynth.mix(
                    GameAudioSynth.tone(freqHz, durationSec, "triangle", 0.22),
                    GameAudioSynth.tone(freqHz * 2.0, durationSec * 0.65, "sine", 0.08)
                )
                GameAudioSynth.playPcm(samples, 0.95f)
            }
        }.apply { isDaemon = true; start() }
    }

    fun duckMusic(durationMs: Long = 350L) {
        duckUntilMs = System.currentTimeMillis() + durationMs.coerceIn(100L, 1500L)
    }

    fun startMusic(category: String = activeCategory, tension: Boolean = activeTension) {
        activeCategory = category
        activeTension = tension
        if (!isMusicOn() || !isDeviceAudible()) return
        if (musicRunning) { musicTargetGain = 1f; return }
        requestFocus()
        musicRunning = true
        musicTargetGain = 1f
        Thread { runMusicLoop(GameAudioMaterials.themeForCategory(category, tension)) }
            .apply { isDaemon = true; start() }
    }

    private fun runMusicLoop(theme: MusicTheme) {
        var fadeGain = 0f
        try {
            val stepSec = 60.0 / theme.bpm / 2.0
            val minBuf = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(sampleRate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(maxOf(minBuf, sampleRate / 2))
                .setTransferMode(AudioTrack.MODE_STREAM).build()
            musicTrack = track; track.play()
            var step = 0
            while (musicRunning && isMusicOn() && isDeviceAudible()) {
                val duckFactor = if (System.currentTimeMillis() < duckUntilMs) 0.35f else 1f
                val target = if (hasAudioFocus) musicTargetGain * duckFactor else 0f
                fadeGain += (target - fadeGain) * 0.35f
                val (offset, tones) = theme.progression[(step / 8) % theme.progression.size]
                val s = step % 8; val chordRoot = theme.rootMidi + offset; val a = theme.arp[s]
                val leadFreq = GameAudioSynth.noteFreq(chordRoot + 24 + tones[a % tones.size] + if (a >= tones.size) 12 else 0)
                val bassFreq = GameAudioSynth.noteFreq(chordRoot - 12)
                val len = (sampleRate * stepSec).toInt(); val buf = ShortArray(len)
                val hasBass = (s == 0 || s == 4 || s == 6)
                for (i in 0 until len) {
                    val t = i.toDouble() / sampleRate
                    val wave = if (theme.squareLead) (if (sin(2.0 * PI * leadFreq * t) >= 0) 1.0 else -1.0) else sin(2.0 * PI * leadFreq * t)
                    val lead = wave * theme.leadVol * exp(-t * 6.0)
                    val bass = if (hasBass) sin(2.0 * PI * bassFreq * t) * theme.bassVol * exp(-t * 4.0) else 0.0
                    buf[i] = (((lead + bass) * fadeGain).coerceIn(-0.9, 0.9) * Short.MAX_VALUE).toInt().toShort()
                }
                track.write(buf, 0, buf.size); step++
            }
        } catch (_: Exception) {
        } finally { stopTrackOnly(); musicRunning = false }
    }

    fun stopMusic() { musicTargetGain = 0f; musicRunning = false; abandonFocus(); stopTrackOnly() }
    fun release() { stopMusic(); runCatching { soundPool?.release() }; soundPool = null; soundIds.clear() }

    @Suppress("DEPRECATION")
    private fun requestFocus() {
        val am = audioManager ?: return
        val res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setOnAudioFocusChangeListener(focusListener).build()
            focusRequest = req; am.requestAudioFocus(req)
        } else am.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        hasAudioFocus = (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
    }

    @Suppress("DEPRECATION")
    private fun abandonFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) focusRequest?.let { am.abandonAudioFocusRequest(it) }
        else am.abandonAudioFocus(focusListener)
    }

    private fun stopTrackOnly() {
        runCatching { musicTrack?.pause(); musicTrack?.flush(); musicTrack?.release() }
        musicTrack = null
    }
}
