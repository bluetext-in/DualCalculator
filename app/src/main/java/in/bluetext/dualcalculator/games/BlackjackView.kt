package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random

class BlackjackView(
    context: Context,
    private val gameKey: String = "blackjack",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private enum class Suit(val symbol: String, val isRed: Boolean) {
        SPADES("♠", false),
        HEARTS("♥", true),
        DIAMONDS("♦", true),
        CLUBS("♣", false)
    }

    private enum class Rank(val label: String, val value: Int) {
        TWO("2", 2),
        THREE("3", 3),
        FOUR("4", 4),
        FIVE("5", 5),
        SIX("6", 6),
        SEVEN("7", 7),
        EIGHT("8", 8),
        NINE("9", 9),
        TEN("10", 10),
        JACK("J", 10),
        QUEEN("Q", 10),
        KING("K", 10),
        ACE("A", 11)
    }

    private data class Card(val rank: Rank, val suit: Suit)

    private val betOptions = listOf(10, 25, 50, 100)
    private var chips = 500
    private var currentBet = 25
    private var inRound = false
    private var hideDealerHole = false

    private val deck = mutableListOf<Card>()
    private val dealerHand = mutableListOf<Card>()
    private val playerHand = mutableListOf<Card>()

    private var toneGenerator: ToneGenerator? = null

    private val chipsText: TextView
    private val statusText: TextView
    private val dealerScoreText: TextView
    private val playerScoreText: TextView
    private val dealerCardsRow: LinearLayout
    private val playerCardsRow: LinearLayout
    private val betButtons = mutableMapOf<Int, Button>()

    private val dealButton: Button
    private val hitButton: Button
    private val standButton: Button
    private val doubleButton: Button

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = roundedDrawable(Color.parseColor("#0F5132"), dp(16).toFloat(), Color.parseColor("#198754"), dp(2))

        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 60)
        } catch (_: Exception) {
            toneGenerator = null
        }

        val headerRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }

        val titleText = TextView(context).apply {
            text = "BLACKJACK"
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#FFD166"))
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        chipsText = TextView(context).apply {
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = roundedDrawable(Color.parseColor("#0A3622"), dp(10).toFloat(), Color.parseColor("#FFD166"), dp(1))
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }

        headerRow.addView(titleText)
        headerRow.addView(chipsText)
        addView(headerRow)

        statusText = TextView(context).apply {
            text = "Place your bet and tap Deal"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#E9ECEF"))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }
        addView(statusText)

        dealerScoreText = TextView(context).apply {
            text = "DEALER"
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#D1E7DD"))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
        }
        addView(dealerScoreText)

        dealerCardsRow = createCardsRow()
        addView(dealerCardsRow)

        playerScoreText = TextView(context).apply {
            text = "PLAYER"
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#D1E7DD"))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12)
                bottomMargin = dp(6)
            }
        }
        addView(playerScoreText)

        playerCardsRow = createCardsRow()
        addView(playerCardsRow)

        val betRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(16)
                bottomMargin = dp(10)
            }
        }

        val betLabel = TextView(context).apply {
            text = "Bet:"
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#D1E7DD"))
            setPadding(0, 0, dp(8), 0)
        }
        betRow.addView(betLabel)

        betOptions.forEach { amount ->
            val btn = Button(context).apply {
                text = "$$amount"
                isAllCaps = false
                textSize = 13f
                setPadding(dp(8), dp(4), dp(8), dp(4))
                layoutParams = LayoutParams(0, dp(38), 1f).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                }
                setOnClickListener {
                    if (!inRound && amount <= chips) {
                        currentBet = amount
                        playTone(ToneGenerator.TONE_PROP_BEEP, 40)
                        updateUI()
                    }
                }
            }
            betButtons[amount] = btn
            betRow.addView(btn)
        }
        addView(betRow)

        val controlsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        dealButton = createActionButton("Deal", "#FFD166", "#0A3622") { startRound() }
        hitButton = createActionButton("Hit", "#198754", "#FFFFFF") { hit() }
        standButton = createActionButton("Stand", "#DC3545", "#FFFFFF") { stand() }
        doubleButton = createActionButton("Double", "#0D6EFD", "#FFFFFF") { doubleDown() }

        controlsRow.addView(dealButton)
        controlsRow.addView(hitButton)
        controlsRow.addView(standButton)
        controlsRow.addView(doubleButton)
        addView(controlsRow)

        updateUI()
    }

    private fun createCardsRow(): LinearLayout = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(96)
        setPadding(dp(8), dp(8), dp(8), dp(8))
        background = roundedDrawable(Color.parseColor("#0C4128"), dp(12).toFloat(), Color.parseColor("#1B6B45"), dp(1))
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    private fun createActionButton(
        label: String,
        bgHex: String,
        textHex: String,
        onClick: () -> Unit
    ): Button = Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 14f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(Color.parseColor(textHex))
        background = roundedDrawable(Color.parseColor(bgHex), dp(10).toFloat())
        layoutParams = LayoutParams(0, dp(44), 1f).apply {
            marginStart = dp(4)
            marginEnd = dp(4)
        }
        setOnClickListener { onClick() }
    }

    private fun buildDeck() {
        deck.clear()
        for (suit in Suit.entries) {
            for (rank in Rank.entries) {
                deck.add(Card(rank, suit))
            }
        }
        deck.shuffle(Random(System.nanoTime()))
    }

    private fun drawCard(): Card {
        if (deck.isEmpty()) buildDeck()
        return deck.removeAt(deck.lastIndex)
    }

    private fun handValue(hand: List<Card>): Int {
        var total = 0
        var aces = 0
        for (card in hand) {
            total += card.rank.value
            if (card.rank == Rank.ACE) aces++
        }
        while (total > 21 && aces > 0) {
            total -= 10
            aces--
        }
        return total
    }

    private fun startRound() {
        if (inRound) return
        if (chips < betOptions.first()) {
            chips = 500
            currentBet = 25
            statusText.text = "Bankrupt! Chips reset to $500."
        }
        if (currentBet > chips) {
            currentBet = betOptions.lastOrNull { it <= chips } ?: chips
        }

        chips -= currentBet
        inRound = true
        hideDealerHole = true
        dealerHand.clear()
        playerHand.clear()
        buildDeck()

        playerHand.add(drawCard())
        dealerHand.add(drawCard())
        playerHand.add(drawCard())
        dealerHand.add(drawCard())

        playTone(ToneGenerator.TONE_PROP_ACK, 60)

        val playerTotal = handValue(playerHand)
        val dealerTotal = handValue(dealerHand)
        if (playerTotal == 21 || dealerTotal == 21) {
            hideDealerHole = false
            inRound = false
            when {
                playerTotal == 21 && dealerTotal == 21 -> {
                    chips += currentBet
                    statusText.text = "Both Blackjack! Push."
                }
                playerTotal == 21 -> {
                    val payout = (currentBet * 2.5).toInt()
                    chips += payout
                    statusText.text = "Blackjack! You win $${payout - currentBet}."
                    playTone(ToneGenerator.TONE_PROP_BEEP2, 180)
                    onScore(gameKey, chips)
                }
                else -> {
                    statusText.text = "Dealer has Blackjack. You lose $$currentBet."
                    playTone(ToneGenerator.TONE_SUP_ERROR, 180)
                    checkBankrupt()
                }
            }
        } else {
            statusText.text = "Your turn: Hit, Stand, or Double."
        }
        updateUI()
    }

    private fun hit() {
        if (!inRound) return
        playerHand.add(drawCard())
        playTone(ToneGenerator.TONE_PROP_BEEP, 50)
        if (handValue(playerHand) > 21) {
            hideDealerHole = false
            inRound = false
            statusText.text = "Bust! You lose $$currentBet."
            playTone(ToneGenerator.TONE_SUP_ERROR, 180)
            checkBankrupt()
        }
        updateUI()
    }

    private fun doubleDown() {
        if (!inRound || playerHand.size != 2 || chips < currentBet) return
        chips -= currentBet
        currentBet *= 2
        playerHand.add(drawCard())
        playTone(ToneGenerator.TONE_PROP_BEEP, 70)
        if (handValue(playerHand) > 21) {
            hideDealerHole = false
            inRound = false
            statusText.text = "Bust on double! You lose $$currentBet."
            playTone(ToneGenerator.TONE_SUP_ERROR, 180)
            checkBankrupt()
            updateUI()
        } else {
            finishDealerAndScore()
        }
    }

    private fun stand() {
        if (!inRound) return
        finishDealerAndScore()
    }

    private fun finishDealerAndScore() {
        hideDealerHole = false
        while (handValue(dealerHand) < 17) {
            dealerHand.add(drawCard())
        }
        val playerTotal = handValue(playerHand)
        val dealerTotal = handValue(dealerHand)
        inRound = false

        when {
            dealerTotal > 21 -> {
                chips += currentBet * 2
                statusText.text = "Dealer busts! You win $$currentBet."
                playTone(ToneGenerator.TONE_PROP_BEEP2, 160)
                onScore(gameKey, chips)
            }
            playerTotal > dealerTotal -> {
                chips += currentBet * 2
                statusText.text = "You win $$currentBet!"
                playTone(ToneGenerator.TONE_PROP_BEEP2, 160)
                onScore(gameKey, chips)
            }
            playerTotal == dealerTotal -> {
                chips += currentBet
                statusText.text = "Push! Bet returned."
                playTone(ToneGenerator.TONE_PROP_ACK, 80)
            }
            else -> {
                statusText.text = "Dealer wins. You lose $$currentBet."
                playTone(ToneGenerator.TONE_SUP_ERROR, 160)
                checkBankrupt()
            }
        }
        updateUI()
    }

    private fun checkBankrupt() {
        if (chips < betOptions.first()) {
            chips = 500
            currentBet = 25
            statusText.text = "${statusText.text} Bankrupt! Reset to $500."
        }
    }

    private fun updateUI() {
        chipsText.text = "Chips: $$chips"

        val dealerLabel = if (dealerHand.isEmpty()) {
            "DEALER"
        } else if (hideDealerHole) {
            "DEALER (${dealerHand.first().rank.value.let { if (dealerHand.first().rank == Rank.ACE) 11 else it }}+?)"
        } else {
            "DEALER (${handValue(dealerHand)})"
        }
        dealerScoreText.text = dealerLabel

        playerScoreText.text = if (playerHand.isEmpty()) {
            "PLAYER"
        } else {
            "PLAYER (${handValue(playerHand)})"
        }

        renderCards(dealerCardsRow, dealerHand, hideDealerHole)
        renderCards(playerCardsRow, playerHand, false)

        betButtons.forEach { (amount, btn) ->
            val selected = amount == currentBet
            val enabled = !inRound && amount <= chips
            btn.isEnabled = enabled
            btn.alpha = if (enabled) 1f else 0.45f
            btn.setTextColor(if (selected) Color.parseColor("#0A3622") else Color.WHITE)
            btn.background = roundedDrawable(
                if (selected) Color.parseColor("#FFD166") else Color.parseColor("#146C43"),
                dp(8).toFloat()
            )
        }

        dealButton.isEnabled = !inRound
        dealButton.alpha = if (dealButton.isEnabled) 1f else 0.45f

        hitButton.isEnabled = inRound
        hitButton.alpha = if (hitButton.isEnabled) 1f else 0.45f

        standButton.isEnabled = inRound
        standButton.alpha = if (standButton.isEnabled) 1f else 0.45f

        val canDouble = inRound && playerHand.size == 2 && chips >= currentBet
        doubleButton.isEnabled = canDouble
        doubleButton.alpha = if (canDouble) 1f else 0.45f
    }

    private fun renderCards(row: LinearLayout, hand: List<Card>, hideHole: Boolean) {
        row.removeAllViews()
        hand.forEachIndexed { index, card ->
            val hidden = hideHole && index == 1
            val cardView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = if (hidden) 22f else 18f
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LayoutParams(dp(58), dp(82)).apply {
                    marginEnd = dp(8)
                }
                if (hidden) {
                    text = "🂠"
                    setTextColor(Color.WHITE)
                    background = roundedDrawable(
                        Color.parseColor("#1B4332"),
                        dp(8).toFloat(),
                        Color.parseColor("#FFD166"),
                        dp(2)
                    )
                } else {
                    text = "${card.rank.label}\n${card.suit.symbol}"
                    setTextColor(if (card.suit.isRed) Color.parseColor("#C1121F") else Color.parseColor("#1B1B1B"))
                    background = roundedDrawable(
                        Color.WHITE,
                        dp(8).toFloat(),
                        Color.parseColor("#CED4DA"),
                        dp(1)
                    )
                }
            }
            row.addView(cardView)
        }
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (isSoundOn()) {
            try {
                toneGenerator?.startTone(tone, durationMs)
            } catch (_: Exception) {
            }
        }
    }

    private fun roundedDrawable(
        fillColor: Int,
        radius: Float,
        strokeColor: Int? = null,
        strokeWidth: Int = 0
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(fillColor)
        if (strokeColor != null && strokeWidth > 0) {
            setStroke(strokeWidth, strokeColor)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }
}
