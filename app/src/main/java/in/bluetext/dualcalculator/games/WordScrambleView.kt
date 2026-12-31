package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.random.Random

class WordScrambleView(internal val ctx: `in`.bluetext.dualcalculator.games.core.GameContext) : LinearLayout(ctx.activity) {
    internal val isSoundOn = ctx.isSoundOn
    internal val clock = RoundClock()
    internal val session = `in`.bluetext.dualcalculator.games.core.StageSession(ctx,
        "Tap letters to answer the clue. Finish in 20 seconds for three stars.",
        { clock.reset(); loadNextWord() }, clock::pause, clock::resume)
    data class WordEntry(val word: String, val clue: String)
    data class Tile(val id: Int, val letter: Char)
    internal val words = listOf(
        WordEntry("PLANET", "Orbits a star in space"),
        WordEntry("BRIDGE", "Crosses over a river or road"),
        WordEntry("GUITAR", "Six-string musical instrument"),
        WordEntry("CASTLE", "Fortified medieval residence"),
        WordEntry("JUNGLE", "Dense tropical forest"),
        WordEntry("MARKET", "Place to buy and sell goods"),
        WordEntry("MIRROR", "Shows your reflection"),
        WordEntry("ORANGE", "Citrus fruit and a color"),
        WordEntry("PUZZLE", "Game that tests your wits"),
        WordEntry("ROCKET", "Vehicle built to reach space"),
        WordEntry("SILVER", "Shiny precious grey metal"),
        WordEntry("TEMPLE", "Place of worship"),
        WordEntry("TUNNEL", "Underground passage"),
        WordEntry("VELVET", "Soft woven fabric"),
        WordEntry("WINDOW", "Glass opening in a wall"),
        WordEntry("ANCHOR", "Keeps a ship from drifting"),
        WordEntry("BASKET", "Woven container for carrying"),
        WordEntry("BUTTON", "Fastens a shirt or coat"),
        WordEntry("CANDLE", "Wax stick with a burning wick"),
        WordEntry("DESERT", "Dry sandy region"),
        WordEntry("FOREST", "Large area covered with trees"),
        WordEntry("GARDEN", "Plot for growing flowers"),
        WordEntry("HARBOR", "Sheltered water for boats"),
        WordEntry("ISLAND", "Land surrounded by water"),
        WordEntry("JACKET", "Short coat worn outdoors"),
        WordEntry("KETTLE", "Boils water for tea"),
        WordEntry("LADDER", "Tool used for climbing up"),
        WordEntry("MAGNET", "Attracts iron and steel"),
        WordEntry("NEEDLE", "Thin tool used for sewing"),
        WordEntry("OYSTER", "Shellfish that makes pearls"),
        WordEntry("PEBBLE", "Small smooth rounded stone"),
        WordEntry("QUIVER", "Container that holds arrows"),
        WordEntry("RIBBON", "Narrow strip of fabric"),
        WordEntry("SADDLE", "Seat for riding a horse"),
        WordEntry("TICKET", "Pass needed for entry"),
        WordEntry("VALLEY", "Low land between hills"),
        WordEntry("WALLET", "Holds cash and cards"),
        WordEntry("ZIPPER", "Sliding fastener on clothes"),
        WordEntry("COMPASS", "Shows magnetic north"),
        WordEntry("LANTERN", "Portable enclosed light"),
        WordEntry("MEADOW", "Open field of grass"),
        WordEntry("PENCIL", "Wooden tool for writing"),
        WordEntry("STREAM", "Small narrow flowing river"),
        WordEntry("WHISPER", "Speak very softly")
    )
    internal var toneGenerator: ToneGenerator? = null
    internal var score = 0
    internal var streak = 0
    internal var wordIndex = 0
    internal var hintsUsed = 0
    internal lateinit var currentEntry: WordEntry
    internal val poolTiles = mutableListOf<Tile>()
    internal val placedTiles = mutableListOf<Tile>()
    internal var wordOrder = words.indices.shuffled()
    internal lateinit var scoreText: TextView
    internal lateinit var clueText: TextView
    internal lateinit var statusText: TextView
    internal lateinit var answerContainer: LinearLayout
    internal lateinit var poolContainer: LinearLayout
    init { initView(); bindRound() }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
