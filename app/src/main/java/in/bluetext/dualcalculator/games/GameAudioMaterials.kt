package `in`.bluetext.dualcalculator.games

internal data class MusicTheme(
    val bpm: Int,
    val rootMidi: Int,
    val progression: List<Pair<Int, IntArray>>,
    val arp: IntArray,
    val leadVol: Double,
    val bassVol: Double,
    val squareLead: Boolean
)

/**
 * Procedural layered SFX recipes (attack + body + tail) and category music themes.
 */
internal object GameAudioMaterials {

    const val SFX_CACHE_VERSION = 4

    val PRELOAD_KEYS = listOf(
        "click", "coin", "jump", "pop", "hit", "level", "win", "over",
        "wood", "stone", "felt", "glass", "water", "card", "chip", "metal",
        "laser", "explosion", "bubble", "pencil", "rolling",
        "move", "place", "merge", "clear", "combo", "reward", "note", "sustain",
        "hub_chime", "ui_move", "ui_tab", "ui_select", "ui_back"
    )

    fun buildSfx(name: String): ShortArray = when (name) {
        "hub_chime" -> GameAudioSynth.mix(
            GameAudioSynth.tone(523.25,.78,"sine",.12),
            GameAudioSynth.tone(659.25,.72,"sine",.10),
            GameAudioSynth.tone(783.99,.84,"triangle",.09),
            GameAudioSynth.tone(987.77,.68,"sine",.07),
            GameAudioSynth.tone(1318.51,.52,"sine",.045)
        )
        "ui_move" -> GameAudioSynth.sweep(1040.0,1320.0,.04,"sine",.10)
        "ui_tab" -> GameAudioSynth.concat(
            GameAudioSynth.tone(660.0,.035,"sine",.10),
            GameAudioSynth.tone(880.0,.045,"sine",.10)
        )
        "ui_select" -> GameAudioSynth.mix(
            GameAudioSynth.tone(523.25,.09,"triangle",.14),
            GameAudioSynth.tone(783.99,.07,"sine",.08)
        )
        "ui_back" -> GameAudioSynth.sweep(620.0,390.0,.06,"sine",.09)
        "move" -> strike(368.0, .07)
        "place" -> strike(246.0, .13)
        "merge" -> strike(523.25, .18)
        "clear" -> GameAudioSynth.concat(strike(659.25,.09),strike(987.77,.24))
        "combo" -> strike(783.99,.17)
        "reward" -> GameAudioSynth.concat(strike(880.0,.12),strike(1318.51,.28))
        "note" -> strike(523.25,.24)
        "sustain" -> strike(523.25,.56)
        "rolling" -> ShortArray(GameAudioSynth.SAMPLE_RATE) { i ->
            val phase = 2 * Math.PI * i / GameAudioSynth.SAMPLE_RATE
            ((12000 * Math.sin(96 * phase) + 3600 * Math.sin(192 * phase)) *
                (0.8 + 0.2 * Math.sin(12 * phase))).toInt().toShort()
        }
        "click" -> GameAudioSynth.mix(
            GameAudioSynth.tone(920.0, 0.032, "sine", 0.14),
            GameAudioSynth.tone(460.0, 0.08, "triangle", 0.08),
            GameAudioSynth.noise(0.015, 0.08, 3.0)
        )
        "coin" -> GameAudioSynth.concat(
            GameAudioSynth.tone(988.0, 0.055, "triangle", 0.16),
            GameAudioSynth.mix(
                GameAudioSynth.tone(1319.0, 0.16, "triangle", 0.22),
                GameAudioSynth.tone(2637.0, 0.10, "sine", 0.07)
            )
        )
        "jump" -> GameAudioSynth.mix(
            GameAudioSynth.sweep(230.0, 580.0, 0.12, "triangle", 0.22),
            GameAudioSynth.noise(0.05, 0.06, 2.5)
        )
        "pop" -> GameAudioSynth.mix(
            GameAudioSynth.sweep(560.0, 170.0, 0.085, "sine", 0.24),
            GameAudioSynth.noise(0.025, 0.10, 3.5)
        )
        "hit" -> GameAudioSynth.mix(
            GameAudioSynth.sweep(220.0, 75.0, 0.14, "sawtooth", 0.22),
            GameAudioSynth.noise(0.09, 0.22, 2.2)
        )
        "felt" -> GameAudioSynth.mix(
            GameAudioSynth.tone(180.0, 0.05, "sine", 0.22),
            GameAudioSynth.noise(0.025, 0.08, 5.0)
        )
        "wood" -> GameAudioSynth.mix(
            GameAudioSynth.sweep(340.0, 160.0, 0.065, "triangle", 0.28),
            GameAudioSynth.noise(0.02, 0.14, 4.0)
        )
        "stone" -> GameAudioSynth.mix(
            GameAudioSynth.tone(1100.0, 0.035, "sine", 0.18),
            GameAudioSynth.noise(0.028, 0.16, 4.5),
            GameAudioSynth.tone(260.0, 0.045, "triangle", 0.15)
        )
        "glass" -> GameAudioSynth.mix(
            GameAudioSynth.tone(2450.0, 0.16, "sine", 0.14),
            GameAudioSynth.tone(3680.0, 0.10, "sine", 0.08),
            GameAudioSynth.noise(0.012, 0.06, 5.0)
        )
        "water" -> GameAudioSynth.mix(
            GameAudioSynth.sweep(280.0, 620.0, 0.11, "sine", 0.18),
            GameAudioSynth.noise(0.09, 0.08, 1.8)
        )
        "card" -> GameAudioSynth.mix(
            GameAudioSynth.noise(0.055, 0.20, 2.8),
            GameAudioSynth.sweep(1400.0, 700.0, 0.04, "sine", 0.08)
        )
        "chip" -> GameAudioSynth.mix(
            GameAudioSynth.tone(1750.0, 0.035, "triangle", 0.16),
            GameAudioSynth.tone(3100.0, 0.025, "sine", 0.10),
            GameAudioSynth.noise(0.015, 0.09, 4.0)
        )
        "metal" -> GameAudioSynth.mix(
            GameAudioSynth.tone(880.0, 0.18, "triangle", 0.16),
            GameAudioSynth.tone(1930.0, 0.14, "sine", 0.12),
            GameAudioSynth.noise(0.03, 0.12, 3.0)
        )
        "laser" -> GameAudioSynth.mix(
            GameAudioSynth.sweep(1600.0, 260.0, 0.13, "sawtooth", 0.18),
            GameAudioSynth.sweep(900.0, 180.0, 0.10, "sine", 0.08)
        )
        "explosion" -> GameAudioSynth.mix(
            GameAudioSynth.noise(0.32, 0.30, 1.4),
            GameAudioSynth.sweep(140.0, 38.0, 0.28, "sawtooth", 0.26)
        )
        "bubble" -> GameAudioSynth.mix(
            GameAudioSynth.sweep(360.0, 960.0, 0.075, "sine", 0.22),
            GameAudioSynth.noise(0.015, 0.05, 4.0)
        )
        "pencil" -> GameAudioSynth.noise(0.04, 0.11, 2.2)
        "level" -> GameAudioSynth.concat(
            GameAudioSynth.tone(523.0, 0.08, "triangle", 0.20),
            GameAudioSynth.tone(659.0, 0.08, "triangle", 0.20),
            GameAudioSynth.tone(784.0, 0.08, "triangle", 0.20),
            GameAudioSynth.tone(1046.0, 0.20, "triangle", 0.24)
        )
        "win" -> GameAudioSynth.concat(
            GameAudioSynth.tone(523.0, 0.09, "triangle", 0.15),
            GameAudioSynth.tone(659.0, 0.09, "triangle", 0.15),
            GameAudioSynth.tone(784.0, 0.09, "triangle", 0.15),
            GameAudioSynth.mix(
                GameAudioSynth.tone(1046.0, 0.30, "triangle", 0.22),
                GameAudioSynth.tone(1568.0, 0.22, "sine", 0.10)
            )
        )
        "over" -> GameAudioSynth.concat(
            GameAudioSynth.tone(392.0, 0.13, "sawtooth", 0.16),
            GameAudioSynth.tone(330.0, 0.13, "sawtooth", 0.16),
            GameAudioSynth.tone(262.0, 0.13, "sawtooth", 0.16),
            GameAudioSynth.tone(196.0, 0.26, "sawtooth", 0.18)
        )
        else -> GameAudioSynth.tone(660.0, 0.06, "triangle", 0.18)
    }

    private fun strike(hz: Double, duration: Double) = GameAudioSynth.mix(
        GameAudioSynth.noise(.012,.05,3.0),
        GameAudioSynth.tone(hz,duration,"triangle",.24),
        GameAudioSynth.tone(hz*2.002,duration*1.3,"sine",.075)
    )

    fun themeForCategory(category: String, tension: Boolean): MusicTheme {
        val base = when (category) {
            "Hub" -> MusicTheme(
                72, 48, listOf(0 to intArrayOf(0, 4, 7, 11), 9 to intArrayOf(0, 3, 7, 10), 5 to intArrayOf(0, 4, 7, 11), 7 to intArrayOf(0, 3, 7, 10)),
                intArrayOf(0, 2, 1, 3, 2, 1, 3, 2), 0.018, 0.022, false
            )
            "Puzzle", "Sort" -> MusicTheme(
                92, 48, listOf(0 to intArrayOf(0, 4, 7), 9 to intArrayOf(0, 3, 7), 5 to intArrayOf(0, 4, 7), 7 to intArrayOf(0, 4, 7)),
                intArrayOf(0, 2, 1, 2, 3, 2, 1, 0), 0.04, 0.055, false
            )
            "Board" -> MusicTheme(
                80, 45, listOf(0 to intArrayOf(0, 3, 7), 5 to intArrayOf(0, 3, 7), 7 to intArrayOf(0, 4, 7), 0 to intArrayOf(0, 3, 7)),
                intArrayOf(0, 1, 2, 1, 0, 2, 3, 2), 0.032, 0.048, false
            )
            "Word" -> MusicTheme(
                104, 52, listOf(0 to intArrayOf(0, 4, 7), 7 to intArrayOf(0, 4, 7), 9 to intArrayOf(0, 3, 7), 5 to intArrayOf(0, 4, 7)),
                intArrayOf(0, 1, 2, 3, 2, 1, 0, 2), 0.038, 0.05, false
            )
            "Card" -> MusicTheme(
                98, 43, listOf(0 to intArrayOf(0, 3, 7), 5 to intArrayOf(0, 3, 7), 10 to intArrayOf(0, 4, 7), 7 to intArrayOf(0, 3, 7)),
                intArrayOf(0, 2, 3, 2, 1, 2, 3, 1), 0.036, 0.06, false
            )
            else -> MusicTheme(
                124, 45, listOf(0 to intArrayOf(0, 3, 7), 8 to intArrayOf(0, 4, 7), 3 to intArrayOf(0, 4, 7), 10 to intArrayOf(0, 3, 7)),
                intArrayOf(0, 1, 2, 3, 2, 1, 2, 1), 0.05, 0.075, true
            )
        }
        return if (tension) base.copy(bpm = (base.bpm + 22).coerceAtMost(156), leadVol = base.leadVol * 1.15) else base
    }
}
