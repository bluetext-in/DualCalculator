package `in`.bluetext.dualcalculator.games

import `in`.bluetext.dualcalculator.games.BlackjackView.*
import org.json.JSONArray
import org.json.JSONObject

internal fun BlackjackView.resetHand() {
    if (inRound) chips += currentBet
    inRound = false
    hideDealerHole = false
    currentBet = betOptions.lastOrNull { it <= chips && it <= currentBet } ?: betOptions.first()
    playerHand.clear()
    dealerHand.clear()
    deck.clear()
    statusText.text = "Place your bet and tap Deal"
    updateUI()
}

private fun encode(hand: List<Card>) = JSONArray(hand.map { it.suit.ordinal * Rank.entries.size + it.rank.ordinal })
private fun MutableList<Card>.restore(ids: JSONArray) {
    clear()
    for (i in 0 until ids.length()) {
        val id = ids.getInt(i)
        add(Card(Rank.entries[id % Rank.entries.size], Suit.entries[id / Rank.entries.size]))
    }
}

internal fun BlackjackView.bindRound() {
    session.saveRound = {
        JSONObject().put("chips", chips).put("bet", currentBet).put("playing", inRound)
            .put("deck", encode(deck)).put("dealer", encode(dealerHand)).put("player", encode(playerHand)).toString()
    }
    session.loadRound = { raw ->
        val state = JSONObject(raw)
        chips = state.getInt("chips")
        currentBet = state.getInt("bet")
        inRound = state.getBoolean("playing")
        hideDealerHole = inRound
        deck.restore(state.getJSONArray("deck"))
        dealerHand.restore(state.getJSONArray("dealer"))
        playerHand.restore(state.getJSONArray("player"))
        statusText.text = if (inRound) "Your turn: Hit, Stand, or Double." else "Place your bet and tap Deal"
        updateUI()
    }
}
