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
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.BlackjackView.*

internal fun BlackjackView.buildDeck() {
    deck.clear()
    for (suit in Suit.entries) {
        for (rank in Rank.entries) {
            deck.add(Card(rank, suit))
        }
    }
    deck.shuffle(Random(System.nanoTime()))
}

internal fun BlackjackView.drawCard(): Card {
    if (deck.isEmpty()) buildDeck()
    return deck.removeAt(deck.lastIndex)
}

internal fun BlackjackView.handValue(hand: List<Card>): Int {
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

internal fun BlackjackView.startRound() {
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
    if (!inRound) settleHand(playerTotal > dealerTotal)
}

internal fun BlackjackView.hit() {
    if (!inRound) return
    playerHand.add(drawCard())
    playTone(ToneGenerator.TONE_PROP_BEEP, 50)
    if (handValue(playerHand) > 21) {
        hideDealerHole = false
        inRound = false
        statusText.text = "Bust! You lose $$currentBet."
        playTone(ToneGenerator.TONE_SUP_ERROR, 180)
        settleHand(false)
        checkBankrupt()
    }
    updateUI()
}

internal fun BlackjackView.doubleDown() {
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
        settleHand(false)
        checkBankrupt()
        updateUI()
    } else {
        finishDealerAndScore()
    }
}

internal fun BlackjackView.stand() {
    if (!inRound) return
    finishDealerAndScore()
}

internal fun BlackjackView.finishDealerAndScore() {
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
        }
        playerTotal > dealerTotal -> {
            chips += currentBet * 2
            statusText.text = "You win $$currentBet!"
            playTone(ToneGenerator.TONE_PROP_BEEP2, 160)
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
    settleHand(dealerTotal > 21 || playerTotal > dealerTotal)
}

internal fun BlackjackView.settleHand(won: Boolean) {
    session.finish(if (won) chips else 0, won, handValue(playerHand), statusText.text.toString())
}

internal fun BlackjackView.checkBankrupt() {
    if (chips < betOptions.first()) {
        chips = 500
        currentBet = 25
        statusText.text = "${statusText.text} Bankrupt! Reset to $500."
    }
}
