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

class WordScrambleView(
    context: Context,
    private val gameKey: String = "anagram",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    data class WordEntry(val word: String, val clue: String)
    data class Tile(val id: Int, val letter: Char)

    private val words = listOf(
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

    private var toneGenerator: ToneGenerator? = null
    private var score = 0
    private var streak = 0
    private var wordIndex = 0
    private var hintsUsed = 0
    private lateinit var currentEntry: WordEntry
    private val poolTiles = mutableListOf<Tile>()
    private val placedTiles = mutableListOf<Tile>()
    private var wordOrder = words.indices.shuffled()

    private val scoreText: TextView
    private val clueText: TextView
    private val statusText: TextView
    private val answerContainer: LinearLayout
    private val poolContainer: LinearLayout

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.parseColor("#121218"))
        val pad = dp(16)
        setPadding(pad, pad, pad, pad)

        toneGenerator = runCatching {
            ToneGenerator(AudioManager.STREAM_MUSIC, 60)
        }.getOrNull()

        val titleText = TextView(context).apply {
            text = "WORD SCRAMBLE"
            textSize = 22f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        addView(titleText)

        scoreText = TextView(context).apply {
            textSize = 15f
            setTextColor(Color.parseColor("#FFD166"))
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(12))
        }
        addView(scoreText)

        clueText = TextView(context).apply {
            textSize = 16f
            setTextColor(Color.parseColor("#C7D2FE"))
            gravity = Gravity.CENTER
            background = roundedBg("#1E2030", 12f, "#333856")
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        addView(
            clueText,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(16)
            }
        )

        statusText = TextView(context).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#9CA3AF"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        }
        addView(statusText)

        val answerLabel = TextView(context).apply {
            text = "Your Answer"
            textSize = 12f
            setTextColor(Color.parseColor("#9CA3AF"))
            gravity = Gravity.CENTER
        }
        addView(answerLabel)

        answerContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            background = roundedBg("#1A1C29", 12f, "#2E334D")
            setPadding(dp(8), dp(12), dp(8), dp(12))
            minimumHeight = dp(64)
        }
        addView(
            answerContainer,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
                bottomMargin = dp(16)
            }
        )

        val poolLabel = TextView(context).apply {
            text = "Letters"
            textSize = 12f
            setTextColor(Color.parseColor("#9CA3AF"))
            gravity = Gravity.CENTER
        }
        addView(poolLabel)

        poolContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(16))
        }
        val scroll = ScrollView(context).apply {
            addView(poolContainer)
        }
        addView(
            scroll,
            LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        )

        val buttonRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
        }
        buttonRow.addView(actionButton("Shuffle", "#3B82F6") { shufflePool() })
        buttonRow.addView(actionButton("Clear", "#6B7280") { clearAnswer() })
        buttonRow.addView(actionButton("Hint", "#F59E0B") { giveHint() })
        buttonRow.addView(actionButton("Skip", "#EF4444") { skipWord() })
        addView(
            buttonRow,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            }
        )

        loadNextWord()
    }

    private fun actionButton(label: String, colorHex: String, onClick: () -> Unit): Button {
        return Button(context).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            setTextColor(Color.WHITE)
            background = roundedBg(colorHex, 10f)
            setPadding(dp(4), dp(10), dp(4), dp(10))
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(4)
                marginEnd = dp(4)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun loadNextWord() {
        if (wordIndex >= wordOrder.size) {
            wordOrder = words.indices.shuffled()
            wordIndex = 0
        }
        currentEntry = words[wordOrder[wordIndex++]]
        hintsUsed = 0
        placedTiles.clear()
        poolTiles.clear()
        val scrambled = scrambleGuaranteed(currentEntry.word)
        scrambled.forEachIndexed { index, ch ->
            poolTiles.add(Tile(index, ch))
        }
        clueText.text = "Clue: ${currentEntry.clue}"
        statusText.text = "Tap letters to spell the word"
        statusText.setTextColor(Color.parseColor("#9CA3AF"))
        updateScoreText()
        renderTiles()
    }

    private fun scrambleGuaranteed(word: String): String {
        val chars = word.toCharArray()
        if (chars.toSet().size <= 1) return word
        var candidate: String
        var attempts = 0
        do {
            chars.shuffle(Random)
            candidate = String(chars)
            attempts++
        } while (candidate == word && attempts < 20)
        if (candidate == word) {
            val first = chars[0]
            val swapIdx = chars.indexOfFirst { it != first }.coerceAtLeast(1)
            chars[0] = chars[swapIdx]
            chars[swapIdx] = first
            candidate = String(chars)
        }
        return candidate
    }

    private fun renderTiles() {
        renderRow(answerContainer, placedTiles, isAnswer = true)
        renderRow(poolContainer, poolTiles, isAnswer = false)
    }

    private fun renderRow(container: LinearLayout, tiles: List<Tile>, isAnswer: Boolean) {
        container.removeAllViews()
        val maxPerRow = 6
        val chunks = if (tiles.isEmpty()) emptyList() else tiles.chunked(maxPerRow)
        for (chunk in chunks) {
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                }
            }
            for (tile in chunk) {
                val tileView = TextView(context).apply {
                    text = tile.letter.toString()
                    textSize = 20f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    val bgHex = if (isAnswer) "#4F46E5" else "#2A2E45"
                    val strokeHex = if (isAnswer) "#818CF8" else "#4B527A"
                    background = roundedBg(bgHex, 10f, strokeHex)
                    val size = dp(44)
                    layoutParams = LayoutParams(size, size).apply {
                        marginStart = dp(4)
                        marginEnd = dp(4)
                    }
                    setOnClickListener {
                        if (isAnswer) returnTile(tile) else placeTile(tile)
                    }
                }
                row.addView(tileView)
            }
            container.addView(row)
        }
    }

    private fun placeTile(tile: Tile) {
        if (poolTiles.remove(tile)) {
            placedTiles.add(tile)
            playTone(ToneGenerator.TONE_PROP_BEEP, 40)
            renderTiles()
            checkAnswer()
        }
    }

    private fun returnTile(tile: Tile) {
        if (placedTiles.remove(tile)) {
            poolTiles.add(tile)
            playTone(ToneGenerator.TONE_PROP_BEEP2, 35)
            renderTiles()
        }
    }

    private fun checkAnswer() {
        if (placedTiles.size != currentEntry.word.length) return
        val guess = placedTiles.joinToString("") { it.letter.toString() }
        if (guess == currentEntry.word) {
            streak++
            val earned = (10 + streak * 2 - hintsUsed * 3).coerceAtLeast(4)
            score += earned
            updateScoreText()
            statusText.text = "Correct! +$earned pts (${currentEntry.word})"
            statusText.setTextColor(Color.parseColor("#34D399"))
            playTone(ToneGenerator.TONE_PROP_ACK, 120)
            onScore(gameKey, score)
            postDelayed({ loadNextWord() }, 650L)
        } else {
            streak = 0
            updateScoreText()
            statusText.text = "Not quite — tap letters to adjust"
            statusText.setTextColor(Color.parseColor("#F87171"))
            playTone(ToneGenerator.TONE_PROP_NACK, 120)
        }
    }

    private fun shufflePool() {
        if (poolTiles.size <= 1) return
        poolTiles.shuffle(Random)
        playTone(ToneGenerator.TONE_PROP_BEEP, 35)
        renderTiles()
    }

    private fun clearAnswer() {
        if (placedTiles.isEmpty()) return
        poolTiles.addAll(placedTiles)
        placedTiles.clear()
        playTone(ToneGenerator.TONE_PROP_BEEP2, 40)
        renderTiles()
    }

    private fun giveHint() {
        val target = currentEntry.word
        // Return any misplaced tiles from the first mismatch onward
        val firstWrong = placedTiles.indexOfFirst { idxTile ->
            val idx = placedTiles.indexOf(idxTile)
            idxTile.letter != target[idx]
        }
        if (firstWrong >= 0) {
            val toReturn = placedTiles.subList(firstWrong, placedTiles.size).toList()
            placedTiles.removeAll(toReturn)
            poolTiles.addAll(toReturn)
        }
        if (placedTiles.size < target.length) {
            val neededChar = target[placedTiles.size]
            val match = poolTiles.firstOrNull { it.letter == neededChar }
            if (match != null) {
                poolTiles.remove(match)
                placedTiles.add(match)
                hintsUsed++
                statusText.text = "Hint used: placed '$neededChar'"
                statusText.setTextColor(Color.parseColor("#FBBF24"))
                playTone(ToneGenerator.TONE_PROP_BEEP, 60)
                renderTiles()
                checkAnswer()
            }
        }
    }

    private fun skipWord() {
        val missed = currentEntry.word
        streak = 0
        statusText.text = "Skipped — word was $missed"
        statusText.setTextColor(Color.parseColor("#F59E0B"))
        playTone(ToneGenerator.TONE_PROP_NACK, 90)
        postDelayed({ loadNextWord() }, 550L)
    }

    private fun updateScoreText() {
        scoreText.text = "Score: $score   |   Streak: $streak"
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!isSoundOn()) return
        runCatching { toneGenerator?.startTone(tone, durationMs) }
    }

    private fun roundedBg(fillHex: String, radiusDp: Float, strokeHex: String? = null): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp.toInt()).toFloat()
            setColor(Color.parseColor(fillHex))
            if (strokeHex != null) {
                setStroke(dp(1), Color.parseColor(strokeHex))
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
