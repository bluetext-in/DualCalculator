package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.ToneGenerator
import android.widget.LinearLayout
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.BlackjackView.*

internal fun BlackjackView.updateUI() {
    chipsText.text = "Chips: $$chips"
    cardBackButton.text = "BACK ${cardBackStyle + 1}"
    val tableTone = when ((session.level.id - 1) / 5) {
        0 -> intArrayOf(Color.parseColor("#173F35"), Color.parseColor("#0B211E"), Color.parseColor("#071A19"))
        1 -> intArrayOf(Color.parseColor("#402B3D"), Color.parseColor("#211B2C"), Color.parseColor("#111622"))
        else -> intArrayOf(Color.parseColor("#263B4A"), Color.parseColor("#172B3B"), Color.parseColor("#0B1827"))
    }
    background = GradientDrawable(GradientDrawable.Orientation.TL_BR, tableTone).apply {
        cornerRadius = dp(20).toFloat()
        setStroke(dp(2), Color.parseColor("#B58B50"))
    }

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
    while (row.childCount < hand.size) row.addView(BlackjackCardView(context), LayoutParams(dp(58), dp(82)).apply {
        marginEnd = dp(8)
    })
    hand.forEachIndexed { index, card ->
        val hidden = hideHole && index == 1
        (row.getChildAt(index) as BlackjackCardView).bind(card, hidden, cardBackStyle)
    }
    for (index in hand.size until row.childCount) row.getChildAt(index).visibility = android.view.View.GONE
    for (index in 0 until hand.size) row.getChildAt(index).visibility = android.view.View.VISIBLE
}

internal fun BlackjackView.playTone(tone: Int, durationMs: Int) {
    if (!ctx.isSoundOn()) return
    val material = when (tone) {
        ToneGenerator.TONE_PROP_ACK -> "chip"
        ToneGenerator.TONE_PROP_BEEP -> "card"
        ToneGenerator.TONE_PROP_BEEP2 -> "win"
        ToneGenerator.TONE_SUP_ERROR -> "over"
        else -> "click"
    }
    ctx.audio.playMaterial(material, (durationMs / 120f).coerceIn(0.35f, 1f))
    when (tone) {
        ToneGenerator.TONE_SUP_ERROR -> ctx.haptics.error()
        ToneGenerator.TONE_PROP_BEEP2 -> ctx.haptics.success()
        else -> ctx.haptics.light()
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
