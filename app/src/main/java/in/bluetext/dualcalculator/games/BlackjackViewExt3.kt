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

internal fun BlackjackView.updateUI() {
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

internal fun BlackjackView.renderCards(row: LinearLayout, hand: List<Card>, hideHole: Boolean) {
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

internal fun BlackjackView.playTone(tone: Int, durationMs: Int) {
    if (isSoundOn()) {
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
        }
    }
}

internal fun BlackjackView.roundedDrawable(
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
