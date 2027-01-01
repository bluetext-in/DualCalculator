package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class BlackjackView(internal val ctx: `in`.bluetext.dualcalculator.games.core.GameContext) : LinearLayout(ctx.activity) {
    internal val session = `in`.bluetext.dualcalculator.games.core.StageSession(ctx,
        "Practice with virtual chips. Beat the dealer without going over 21.",
        { resetHand() }, {}, {})
    internal val preferences = ctx.activity.getSharedPreferences("dc_blackjack_prefs", Context.MODE_PRIVATE)
    internal var cardBackStyle = preferences.getInt("card_back", 0).coerceIn(0, 2)
    internal enum class Suit(val symbol: String, val isRed: Boolean) {
        SPADES("♠", false),
        HEARTS("♥", true),
        DIAMONDS("♦", true),
        CLUBS("♣", false)
    }
    internal enum class Rank(val label: String, val value: Int) {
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
    internal data class Card(val rank: Rank, val suit: Suit)
    internal val betOptions = listOf(10, 25, 50, 100)
    internal var chips = 500
    internal var currentBet = 25
    internal var inRound = false
    internal var hideDealerHole = false
    internal val deck = mutableListOf<Card>()
    internal val dealerHand = mutableListOf<Card>()
    internal val playerHand = mutableListOf<Card>()
    internal lateinit var chipsText: TextView
    internal lateinit var statusText: TextView
    internal lateinit var dealerScoreText: TextView
    internal lateinit var playerScoreText: TextView
    internal lateinit var dealerCardsRow: LinearLayout
    internal lateinit var playerCardsRow: LinearLayout
    internal val betButtons = mutableMapOf<Int, Button>()
    internal lateinit var dealButton: Button
    internal lateinit var hitButton: Button
    internal lateinit var standButton: Button
    internal lateinit var doubleButton: Button
    internal lateinit var cardBackButton: Button
    init { initView(); bindRound() }
    internal fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
