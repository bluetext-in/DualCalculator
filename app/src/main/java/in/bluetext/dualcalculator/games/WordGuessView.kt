package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random

class WordGuessView(
    context: Context,
    private val gameKey: String = "word_guess",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    enum class LetterState(val priority: Int) {
        UNUSED(0),
        ABSENT(1),
        PRESENT(2),
        EXACT(3)
    }

    private companion object {
        const val MAX_ROWS = 6
        const val WORD_LENGTH = 5

        val WORDS = listOf(
            "ABOUT", "ABOVE", "ACTOR", "ACUTE", "ADMIT", "ADOPT", "ADULT", "AFTER",
            "AGAIN", "AGENT", "AGREE", "AHEAD", "ALARM", "ALBUM", "ALERT", "ALIGN",
            "ALIVE", "ALLOW", "ALONE", "ALONG", "ALTER", "AMONG", "ANGER", "ANGLE",
            "APART", "APPLE", "APPLY", "ARENA", "ARGUE", "ARISE", "ARRAY", "ASIDE",
            "ASSET", "AUDIO", "AUDIT", "AVOID", "AWAKE", "AWARD", "AWARE", "BADLY",
            "BAKER", "BASIC", "BEACH", "BEGIN", "BEING", "BELOW", "BENCH", "BIRTH",
            "BLACK", "BLAME", "BLANK", "BLAST", "BLEND", "BLIND", "BLOCK", "BLOOD",
            "BOARD", "BOOST", "BRAIN", "BRAND", "BRAVE", "BREAD", "BREAK", "BRICK",
            "BRIEF", "BRING", "BROAD", "BROWN", "BUILD", "BUYER", "CABIN", "CABLE",
            "CARRY", "CATCH", "CAUSE", "CHAIN", "CHAIR", "CHART", "CHASE", "CHEAP",
            "CHECK", "CHEST", "CHIEF", "CHILD", "CHOICE", "CLAIM", "CLASS", "CLEAN",
            "CLEAR", "CLICK", "CLIMB", "CLOCK", "CLOSE", "CLOUD", "COACH", "COAST",
            "COLOR", "COUNT", "COURT", "COVER", "CRAFT", "CRASH", "CRAZY", "CREAM",
            "CRIME", "CROSS", "CROWD", "CROWN", "CURVE", "CYCLE", "DAILY", "DANCE",
            "DEPTH", "DOUBT", "DRAFT", "DRAMA", "DREAM", "DRESS", "DRINK", "DRIVE",
            "EARTH", "ENJOY", "ENTER", "ENTRY", "EQUAL", "ERROR", "EVENT", "EVERY",
            "EXACT", "EXIST", "EXTRA", "FAITH", "FALSE", "FAULT", "FIBER", "FIELD",
            "FIFTH", "FIGHT", "FINAL", "FIRST", "FIXED", "FLASH", "FLOOR", "FOCUS",
            "FORCE", "FOUND", "FRAME", "FRANK", "FRESH", "FRONT", "FRUIT", "FUNNY",
            "GIANT", "GIVEN", "GLASS", "GLOBE", "GOING", "GRACE", "GRADE", "GRAIN",
            "GRAND", "GRANT", "GRASS", "GREAT", "GREEN", "GROUP", "GUARD", "GUESS",
            "GUIDE", "HAPPY", "HEART", "HEAVY", "HELLO", "HORSE", "HOTEL", "HOUSE",
            "HUMAN", "IDEAL", "IMAGE", "INDEX", "INNER", "INPUT", "ISSUE", "JOINT",
            "JUDGE", "JUICE", "KNOWN", "LABEL", "LARGE", "LATER", "LAUGH", "LAYER",
            "LEARN", "LEASE", "LEAST", "LEAVE", "LEGAL", "LEVEL", "LIGHT", "LIMIT",
            "LOCAL", "LOGIC", "LOOSE", "LOWER", "LUCKY", "LUNCH", "MAGIC", "MAJOR",
            "MAKER", "MARCH", "MATCH", "MAYBE", "METAL", "MINOR", "MINUS", "MIXED",
            "MODEL", "MONEY", "MONTH", "MORAL", "MOTOR", "MOUNT", "MOUSE", "MOUTH",
            "MUSIC", "NEVER", "NIGHT", "NOISE", "NORTH", "NOTED", "NOVEL", "NURSE",
            "OCEAN", "OFFER", "OFTEN", "ORDER", "OTHER", "OUGHT", "OUTER", "OWNER",
            "PAINT", "PANEL", "PAPER", "PARTY", "PEACE", "PHASE", "PHONE", "PHOTO",
            "PIANO", "PIECE", "PILOT", "PITCH", "PLACE", "PLAIN", "PLANE", "PLANT",
            "PLATE", "POINT", "POUND", "POWER", "PRESS", "PRICE", "PRIDE", "PRIME",
            "PRINT", "PRIOR", "PRIZE", "PROOF", "PROUD", "PROVE", "QUEEN", "QUICK",
            "QUIET", "QUITE", "RADIO", "RAISE", "RANGE", "RAPID", "RATIO", "REACH",
            "READY", "REFER", "RIGHT", "RIVER", "ROUGH", "ROUND", "ROUTE", "ROYAL",
            "SCALE", "SCENE", "SCOPE", "SCORE", "SENSE", "SERVE", "SEVEN", "SHADE",
            "SHAKE", "SHALL", "SHAPE", "SHARE", "SHARP", "SHEET", "SHELF", "SHELL",
            "SHIFT", "SHINE", "SHIRT", "SHOCK", "SHOOT", "SHORT", "SHOWN", "SIGHT",
            "SINCE", "SKILL", "SLEEP", "SLICE", "SLIDE", "SMALL", "SMART", "SMILE",
            "SMOKE", "SOLID", "SOLVE", "SORRY", "SOUND", "SOUTH", "SPACE", "SPARE",
            "SPEAK", "SPEED", "SPEND", "SPITE", "SPLIT", "SPORT", "STAFF", "STAGE",
            "STAND", "START", "STATE", "STEAM", "STEEL", "STICK", "STILL", "STOCK",
            "STONE", "STORE", "STORM", "STORY", "STRIP", "STUDY", "STUFF", "STYLE",
            "SUGAR", "SUITE", "SUPER", "SWEET", "TABLE", "TAKEN", "TASTE", "TEACH",
            "THANK", "THEME", "THERE", "THICK", "THING", "THINK", "THIRD", "THOSE",
            "THREE", "THROW", "TIGHT", "TIMER", "TIRED", "TITLE", "TODAY", "TOPIC",
            "TOTAL", "TOUCH", "TOUGH", "TOWER", "TRACK", "TRADE", "TRAIN", "TREAT",
            "TREND", "TRIAL", "TRIED", "TRUCK", "TRULY", "TRUST", "TRUTH", "TWICE",
            "UNDER", "UNION", "UNITY", "UNTIL", "UPPER", "UPSET", "URBAN", "USAGE",
            "USUAL", "VALID", "VALUE", "VIDEO", "VIRUS", "VISIT", "VITAL", "VOICE",
            "WASTE", "WATCH", "WATER", "WHEEL", "WHERE", "WHICH", "WHILE", "WHITE",
            "WHOLE", "WHOSE", "WOMAN", "WORLD", "WORRY", "WORSE", "WORST", "WORTH",
            "WOULD", "WRITE", "WRONG", "YIELD", "YOUNG", "YOUTH"
        ).filter { it.length == WORD_LENGTH }.distinct()

        val KEY_ROWS = listOf(
            listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
            listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
            listOf("ENTER", "Z", "X", "C", "V", "B", "N", "M", "⌫")
        )

        val COLOR_BG = Color.parseColor("#0F172A")
        val COLOR_SURFACE = Color.parseColor("#1E293B")
        val COLOR_TILE_EMPTY = Color.parseColor("#0F172A")
        val COLOR_TILE_BORDER = Color.parseColor("#475569")
        val COLOR_TILE_ACTIVE_BORDER = Color.parseColor("#94A3B8")
        val COLOR_EXACT = Color.parseColor("#16A34A")
        val COLOR_PRESENT = Color.parseColor("#D97706")
        val COLOR_ABSENT = Color.parseColor("#475569")
        val COLOR_KEY_DEFAULT = Color.parseColor("#334155")
        val COLOR_TEXT = Color.parseColor("#F8FAFC")
        val COLOR_MUTED = Color.parseColor("#94A3B8")
    }

    private var toneGenerator: ToneGenerator? = null
    private var targetWord: String = ""
    private var currentRow: Int = 0
    private var currentCol: Int = 0
    private var score: Int = 0
    private var streak: Int = 0
    private var gameOver: Boolean = false

    private val guesses = Array(MAX_ROWS) { CharArray(WORD_LENGTH) { ' ' } }
    private val tiles = Array(MAX_ROWS) { arrayOfNulls<TextView>(WORD_LENGTH) }
    private val keyButtons = mutableMapOf<Char, Button>()
    private val keyStates = mutableMapOf<Char, LetterState>()

    private lateinit var scoreText: TextView
    private lateinit var streakText: TextView
    private lateinit var statusText: TextView

    init {
        orientation = VERTICAL
        setBackgroundColor(COLOR_BG)
        setPadding(dp(12), dp(12), dp(12), dp(12))
        gravity = Gravity.CENTER_HORIZONTAL

        initToneGenerator()
        buildUi()
        startNewRound()
    }

    private fun initToneGenerator() {
        toneGenerator = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 60)
        } catch (_: Exception) {
            null
        }
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
            // Ignore audio hardware failures.
        }
    }

    private fun buildUi() {
        // HUD row
        val hudRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }

        scoreText = TextView(context).apply {
            setTextColor(COLOR_TEXT)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        streakText = TextView(context).apply {
            setTextColor(COLOR_PRESENT)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        val newWordBtn = Button(context).apply {
            text = "New Word"
            isAllCaps = false
            setTextColor(COLOR_TEXT)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            background = roundedBg(COLOR_KEY_DEFAULT, 8f)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            minHeight = 0
            minimumHeight = 0
            setOnClickListener {
                playTone(ToneGenerator.TONE_PROP_BEEP, 40)
                startNewRound()
            }
        }

        hudRow.addView(scoreText)
        hudRow.addView(streakText)
        hudRow.addView(newWordBtn)
        addView(hudRow)

        // Status message
        statusText = TextView(context).apply {
            setTextColor(COLOR_MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }
        addView(statusText)

        // 6x5 Board
        val boardContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, 0, 1f)
        }

        for (r in 0 until MAX_ROWS) {
            val rowLayout = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                }
            }
            for (c in 0 until WORD_LENGTH) {
                val tile = TextView(context).apply {
                    gravity = Gravity.CENTER
                    setTextColor(COLOR_TEXT)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
                    typeface = Typeface.DEFAULT_BOLD
                    background = tileBg(COLOR_TILE_EMPTY, COLOR_TILE_BORDER)
                    layoutParams = LayoutParams(dp(48), dp(48)).apply {
                        if (c < WORD_LENGTH - 1) marginEnd = dp(6)
                    }
                }
                tiles[r][c] = tile
                rowLayout.addView(tile)
            }
            boardContainer.addView(rowLayout)
        }
        addView(boardContainer)

        // On-screen QWERTY Keyboard
        val keyboard = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            }
        }

        KEY_ROWS.forEach { rowKeys ->
            val keyRow = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(5)
                }
            }
            rowKeys.forEach { label ->
                val isAction = label == "ENTER" || label == "⌫"
                val weight = if (isAction) 1.5f else 1f
                val btn = Button(context).apply {
                    text = label
                    isAllCaps = false
                    setTextColor(COLOR_TEXT)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, if (label == "ENTER") 11f else 13f)
                    typeface = Typeface.DEFAULT_BOLD
                    background = roundedBg(COLOR_KEY_DEFAULT, 6f)
                    setPadding(dp(2), dp(2), dp(2), dp(2))
                    minWidth = 0
                    minimumWidth = 0
                    minHeight = 0
                    minimumHeight = 0
                    layoutParams = LayoutParams(0, dp(42), weight).apply {
                        marginStart = dp(2)
                        marginEnd = dp(2)
                    }
                    setOnClickListener { onKeyPress(label) }
                }
                if (label.length == 1 && label[0] in 'A'..'Z') {
                    keyButtons[label[0]] = btn
                }
                keyRow.addView(btn)
            }
            keyboard.addView(keyRow)
        }
        addView(keyboard)
    }

    private fun startNewRound() {
        targetWord = WORDS[Random.nextInt(WORDS.size)]
        currentRow = 0
        currentCol = 0
        gameOver = false
        keyStates.clear()

        for (r in 0 until MAX_ROWS) {
            for (c in 0 until WORD_LENGTH) {
                guesses[r][c] = ' '
                tiles[r][c]?.apply {
                    text = ""
                    background = tileBg(COLOR_TILE_EMPTY, COLOR_TILE_BORDER)
                }
            }
        }
        keyButtons.values.forEach { btn ->
            btn.background = roundedBg(COLOR_KEY_DEFAULT, 6f)
        }
        updateHud()
        statusText.text = "Guess the 5-letter word"
        statusText.setTextColor(COLOR_MUTED)
    }

    private fun updateHud() {
        scoreText.text = "Score: $score"
        streakText.text = "Streak: $streak"
    }

    private fun onKeyPress(label: String) {
        if (gameOver) return
        when (label) {
            "⌫" -> handleBackspace()
            "ENTER" -> handleEnter()
            else -> handleLetter(label[0])
        }
    }

    private fun handleLetter(ch: Char) {
        if (currentCol >= WORD_LENGTH) return
        guesses[currentRow][currentCol] = ch
        tiles[currentRow][currentCol]?.apply {
            text = ch.toString()
            background = tileBg(COLOR_SURFACE, COLOR_TILE_ACTIVE_BORDER)
        }
        currentCol++
        playTone(ToneGenerator.TONE_PROP_BEEP, 25)
    }

    private fun handleBackspace() {
        if (currentCol <= 0) return
        currentCol--
        guesses[currentRow][currentCol] = ' '
        tiles[currentRow][currentCol]?.apply {
            text = ""
            background = tileBg(COLOR_TILE_EMPTY, COLOR_TILE_BORDER)
        }
    }

    private fun handleEnter() {
        if (currentCol < WORD_LENGTH) {
            statusText.text = "Need $WORD_LENGTH letters"
            statusText.setTextColor(COLOR_PRESENT)
            playTone(ToneGenerator.TONE_PROP_NACK, 80)
            return
        }

        val guess = String(guesses[currentRow])
        val result = evaluateGuess(guess, targetWord)

        for (c in 0 until WORD_LENGTH) {
            val state = result[c]
            val color = stateColor(state)
            tiles[currentRow][c]?.background = tileBg(color, color)
            updateKeyColor(guess[c], state)
        }

        if (guess == targetWord) {
            gameOver = true
            val roundPoints = (MAX_ROWS - currentRow) * 100
            score += roundPoints
            streak++
            updateHud()
            statusText.text = "Solved! +$roundPoints pts"
            statusText.setTextColor(COLOR_EXACT)
            playTone(ToneGenerator.TONE_PROP_ACK, 180)
            onScore(gameKey, score)
            return
        }

        currentRow++
        currentCol = 0

        if (currentRow >= MAX_ROWS) {
            gameOver = true
            streak = 0
            updateHud()
            statusText.text = "Word was $targetWord"
            statusText.setTextColor(Color.parseColor("#F87171"))
            playTone(ToneGenerator.TONE_PROP_NACK, 200)
        } else {
            statusText.text = "${MAX_ROWS - currentRow} tries left"
            statusText.setTextColor(COLOR_MUTED)
            playTone(ToneGenerator.TONE_PROP_BEEP2, 60)
        }
    }

    private fun evaluateGuess(guess: String, target: String): Array<LetterState> {
        val result = Array(WORD_LENGTH) { LetterState.ABSENT }
        val remainingCounts = IntArray(26)

        for (i in 0 until WORD_LENGTH) {
            if (guess[i] == target[i]) {
                result[i] = LetterState.EXACT
            } else {
                remainingCounts[target[i] - 'A']++
            }
        }
        for (i in 0 until WORD_LENGTH) {
            if (result[i] == LetterState.EXACT) continue
            val idx = guess[i] - 'A'
            if (idx in 0..25 && remainingCounts[idx] > 0) {
                result[i] = LetterState.PRESENT
                remainingCounts[idx]--
            }
        }
        return result
    }

    private fun updateKeyColor(ch: Char, newState: LetterState) {
        val prev = keyStates[ch] ?: LetterState.UNUSED
        if (newState.priority > prev.priority) {
            keyStates[ch] = newState
            keyButtons[ch]?.background = roundedBg(stateColor(newState), 6f)
        }
    }

    private fun stateColor(state: LetterState): Int = when (state) {
        LetterState.EXACT -> COLOR_EXACT
        LetterState.PRESENT -> COLOR_PRESENT
        LetterState.ABSENT -> COLOR_ABSENT
        LetterState.UNUSED -> COLOR_KEY_DEFAULT
    }

    private fun tileBg(fillColor: Int, strokeColor: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(fillColor)
            setStroke(dp(2), strokeColor)
        }

    private fun roundedBg(fillColor: Int, radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * resources.displayMetrics.density
            setColor(fillColor)
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDetachedFromWindow() {
        toneGenerator?.release()
        toneGenerator = null
        super.onDetachedFromWindow()
    }
}
