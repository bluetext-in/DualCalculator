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
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.WordScrambleView.*

internal fun WordScrambleView.initView() {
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

internal fun WordScrambleView.actionButton(label: String, colorHex: String, onClick: () -> Unit): Button {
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

internal fun WordScrambleView.loadNextWord() {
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

internal fun WordScrambleView.scrambleGuaranteed(word: String): String {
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

internal fun WordScrambleView.renderTiles() {
    renderRow(answerContainer, placedTiles, isAnswer = true)
    renderRow(poolContainer, poolTiles, isAnswer = false)
}
