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
import android.widget.TextView
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.BlackjackView.*

internal fun BlackjackView.initView() {
    orientation = VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    setPadding(dp(16), dp(16), dp(16), dp(16))
    background = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.parseColor("#173F35"), Color.parseColor("#0B211E"), Color.parseColor("#071A19"))
    ).apply {
        cornerRadius = dp(20).toFloat()
        setStroke(dp(2), Color.parseColor("#B58B50"))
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
    cardBackButton = createActionButton("BACK ${cardBackStyle + 1}", "#203C39", "#F2D9A0") {
        cardBackStyle = (cardBackStyle + 1) % 3
        preferences.edit().putInt("card_back", cardBackStyle).apply()
        updateUI()
    }.apply {
        textSize = 11f
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, dp(36)).apply { marginStart = dp(6) }
    }
    headerRow.addView(cardBackButton)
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
                    playTone(ToneGenerator.TONE_PROP_ACK, 40)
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

internal fun BlackjackView.createCardsRow(): LinearLayout = LinearLayout(context).apply {
    orientation = HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
    minimumHeight = dp(96)
    setPadding(dp(8), dp(8), dp(8), dp(8))
    background = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.parseColor("#124438"), Color.parseColor("#0B2A24"))
    ).apply {
        cornerRadius = dp(12).toFloat()
        setStroke(dp(1), Color.parseColor("#56836B"))
    }
    layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
}

internal fun BlackjackView.createActionButton(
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
