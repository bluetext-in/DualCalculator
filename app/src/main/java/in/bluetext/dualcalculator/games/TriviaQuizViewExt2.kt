package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.TriviaQuizView.*

internal fun TriviaQuizView.buildUi() {
    val scroll = ScrollView(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        isFillViewport = true
    }
    val root = LinearLayout(context).apply {
        orientation = VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(24))
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    // Top HUD row
    val hudRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(16)
        }
    }

    progressText = TextView(context).apply {
        setTextColor(TriviaQuizViewConsts.TEXT_SECONDARY)
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
    }

    progressRing = TriviaProgressRing(context).apply {
        layoutParams = LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(10) }
        contentDescription = "Question progress"
    }

    streakText = TextView(context).apply {
        setTextColor(TriviaQuizViewConsts.STREAK_COLOR)
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(8), dp(4), dp(8), dp(4))
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(8)
        }
    }

    scoreText = TextView(context).apply {
        setTextColor(TriviaQuizViewConsts.ACCENT_COLOR)
        textSize = 16f
        typeface = Typeface.DEFAULT_BOLD
    }

    hudRow.addView(progressRing)
    hudRow.addView(progressText)
    hudRow.addView(streakText)
    hudRow.addView(scoreText)
    root.addView(hudRow)

    // Quiz Card
    quizCard = LinearLayout(context).apply {
        orientation = VERTICAL
        background = roundedBg(TriviaQuizViewConsts.CARD_COLOR, 16, TriviaQuizViewConsts.BUTTON_BORDER_COLOR, 1)
        elevation = dp(5).toFloat()
        setPadding(dp(20), dp(20), dp(20), dp(20))
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    categoryBadge = TextView(context).apply {
        setTextColor(TriviaQuizViewConsts.ACCENT_COLOR)
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(10), dp(4), dp(10), dp(4))
        background = roundedBg(Color.parseColor("#0C4A6E"), 12)
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(14)
        }
    }

    questionText = TextView(context).apply {
        setTextColor(TriviaQuizViewConsts.TEXT_PRIMARY)
        textSize = 20f
        typeface = Typeface.DEFAULT_BOLD
        setLineSpacing(dp(4).toFloat(), 1f)
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(20)
        }
    }

    quizCard.addView(categoryBadge)
    quizCard.addView(questionText)

    optionButtons.clear()
    for (i in 0 until 4) {
        val btn = Button(context).apply {
            isAllCaps = false
            setTextColor(TriviaQuizViewConsts.TEXT_PRIMARY)
            textSize = 16f
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            minHeight = dp(56)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = roundedBg(TriviaQuizViewConsts.BUTTON_DEFAULT_COLOR, 12, TriviaQuizViewConsts.BUTTON_BORDER_COLOR, 1)
            elevation = dp(2).toFloat()
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = if (i < 3) dp(12) else 0
            }
            setOnClickListener { onOptionSelected(i) }
        }
        optionButtons.add(btn)
        quizCard.addView(btn)
    }

    root.addView(quizCard)

    // Summary Card
    summaryCard = LinearLayout(context).apply {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        visibility = View.GONE
        background = roundedBg(TriviaQuizViewConsts.CARD_COLOR, 16, TriviaQuizViewConsts.BUTTON_BORDER_COLOR, 1)
        elevation = dp(5).toFloat()
        setPadding(dp(24), dp(28), dp(24), dp(28))
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    val summaryTitle = TextView(context).apply {
        text = "Round Complete!"
        setTextColor(TriviaQuizViewConsts.BG_COLOR)
        textSize = 24f
        typeface = Typeface.DEFAULT_BOLD
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(12)
        }
    }

    summaryScoreText = TextView(context).apply {
        setTextColor(TriviaQuizViewConsts.ACCENT_COLOR)
        textSize = 36f
        typeface = Typeface.DEFAULT_BOLD
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(12)
        }
    }

    summaryStatsText = TextView(context).apply {
        setTextColor(TriviaQuizViewConsts.TEXT_SECONDARY)
        textSize = 15f
        gravity = Gravity.CENTER
        setLineSpacing(dp(4).toFloat(), 1f)
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(24)
        }
    }

    val playAgainButton = Button(context).apply {
        text = "Play Again"
        isAllCaps = false
        setTextColor(TriviaQuizViewConsts.TEXT_PRIMARY)
        textSize = 16f
        typeface = Typeface.DEFAULT_BOLD
        minHeight = dp(52)
        background = roundedBg(TriviaQuizViewConsts.STREAK_COLOR, 12)
        elevation = dp(3).toFloat()
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        setOnClickListener { session.restart() }
    }

    summaryCard.addView(summaryTitle)
    summaryCard.addView(summaryScoreText)
    summaryCard.addView(summaryStatsText)
    summaryCard.addView(playAgainButton)
    root.addView(summaryCard)

    scroll.addView(root)
    addView(scroll)
}
