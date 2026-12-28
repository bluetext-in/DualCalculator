package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

data class TriviaQuestion(
    val category: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int
)

class TriviaQuizView(
    context: Context,
    private val gameKey: String = "trivia",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private companion object {
        const val QUESTIONS_PER_ROUND = 10
        const val BASE_POINTS = 100
        const val ADVANCE_DELAY_MS = 950L

        val BG_COLOR = Color.parseColor("#0F172A")
        val CARD_COLOR = Color.parseColor("#1E293B")
        val BUTTON_DEFAULT_COLOR = Color.parseColor("#334155")
        val BUTTON_BORDER_COLOR = Color.parseColor("#475569")
        val CORRECT_COLOR = Color.parseColor("#16A34A")
        val WRONG_COLOR = Color.parseColor("#DC2626")
        val ACCENT_COLOR = Color.parseColor("#38BDF8")
        val STREAK_COLOR = Color.parseColor("#F59E0B")
        val TEXT_PRIMARY = Color.parseColor("#F8FAFC")
        val TEXT_SECONDARY = Color.parseColor("#94A3B8")
    }

    private val questionBank: List<TriviaQuestion> = listOf(
        // Science (10)
        TriviaQuestion("Science", "What is the chemical symbol for gold?", listOf("Ag", "Au", "Gd", "Go"), 1),
        TriviaQuestion("Science", "Which planet is known as the Red Planet?", listOf("Venus", "Jupiter", "Mars", "Saturn"), 2),
        TriviaQuestion("Science", "What powerhouse organelle generates ATP in cells?", listOf("Nucleus", "Ribosome", "Mitochondria", "Golgi apparatus"), 2),
        TriviaQuestion("Science", "How many bones are in the adult human body?", listOf("186", "206", "226", "256"), 1),
        TriviaQuestion("Science", "What gas makes up about 78% of Earth's atmosphere?", listOf("Oxygen", "Carbon Dioxide", "Argon", "Nitrogen"), 3),
        TriviaQuestion("Science", "What is the speed of light in a vacuum (approx.)?", listOf("300,000 km/s", "150,000 km/s", "30,000 km/s", "3,000,000 km/s"), 0),
        TriviaQuestion("Science", "Which element has the atomic number 1?", listOf("Helium", "Oxygen", "Hydrogen", "Carbon"), 2),
        TriviaQuestion("Science", "What type of rock is formed from cooled magma?", listOf("Sedimentary", "Metamorphic", "Igneous", "Limestone"), 2),
        TriviaQuestion("Science", "Which vitamin is produced when skin is exposed to sunlight?", listOf("Vitamin A", "Vitamin B12", "Vitamin C", "Vitamin D"), 3),
        TriviaQuestion("Science", "What is the hardest naturally occurring mineral?", listOf("Quartz", "Corundum", "Diamond", "Topaz"), 2),

        // Tech (10)
        TriviaQuestion("Tech", "What does HTTP stand for?", listOf("HyperText Transfer Protocol", "High Transfer Text Process", "HyperText Terminal Path", "Host Transfer Tool Protocol"), 0),
        TriviaQuestion("Tech", "Who is widely credited with creating the Linux kernel?", listOf("Dennis Ritchie", "Linus Torvalds", "Ken Thompson", "Richard Stallman"), 1),
        TriviaQuestion("Tech", "How many bits are in a single byte?", listOf("4", "8", "16", "32"), 1),
        TriviaQuestion("Tech", "Which language is the primary official language for Android?", listOf("Swift", "Ruby", "Kotlin", "Go"), 2),
        TriviaQuestion("Tech", "What does CPU stand for?", listOf("Central Processing Unit", "Computer Power Utility", "Core Program Unit", "Central Peripheral Unit"), 0),
        TriviaQuestion("Tech", "Which company developed the Git version control system?", listOf("Microsoft", "Linus Torvalds", "Google", "Oracle"), 1),
        TriviaQuestion("Tech", "What does RAM stand for?", listOf("Read Access Memory", "Random Access Memory", "Rapid Array Module", "Run Active Memory"), 1),
        TriviaQuestion("Tech", "Which protocol secures standard web traffic over TLS?", listOf("FTP", "SSH", "HTTPS", "SMTP"), 2),
        TriviaQuestion("Tech", "In binary, what is the decimal value of 1010?", listOf("8", "10", "12", "14"), 1),
        TriviaQuestion("Tech", "What does JSON stand for?", listOf("JavaScript Object Notation", "Java Standard Output Name", "Joint System Object Network", "JavaScript Online Node"), 0),

        // Geography (10)
        TriviaQuestion("Geography", "Which is the largest ocean on Earth?", listOf("Atlantic", "Indian", "Arctic", "Pacific"), 3),
        TriviaQuestion("Geography", "What is the capital city of Japan?", listOf("Kyoto", "Osaka", "Tokyo", "Seoul"), 2),
        TriviaQuestion("Geography", "Which river is the longest in South America?", listOf("Orinoco", "Parana", "Amazon", "Magdalena"), 2),
        TriviaQuestion("Geography", "Which desert is the largest hot desert in the world?", listOf("Gobi", "Kalahari", "Sahara", "Arabian"), 2),
        TriviaQuestion("Geography", "Mount Everest lies on the border of Nepal and which region?", listOf("Bhutan", "Tibet (China)", "India", "Pakistan"), 1),
        TriviaQuestion("Geography", "Which country has the most natural lakes?", listOf("Russia", "Canada", "Brazil", "Finland"), 1),
        TriviaQuestion("Geography", "What is the smallest country in the world by area?", listOf("Monaco", "San Marino", "Vatican City", "Liechtenstein"), 2),
        TriviaQuestion("Geography", "Which continent is also the driest inhabited continent?", listOf("Africa", "Australia", "Europe", "South America"), 1),
        TriviaQuestion("Geography", "What is the capital of Canada?", listOf("Toronto", "Vancouver", "Ottawa", "Montreal"), 2),
        TriviaQuestion("Geography", "Which strait separates Europe and Africa?", listOf("Bosphorus", "Gibraltar", "Hormuz", "Malacca"), 1),

        // History (10)
        TriviaQuestion("History", "In which year did World War II end?", listOf("1943", "1944", "1945", "1946"), 2),
        TriviaQuestion("History", "Who was the first person to walk on the Moon?", listOf("Buzz Aldrin", "Neil Armstrong", "Yuri Gagarin", "Michael Collins"), 1),
        TriviaQuestion("History", "Which ancient civilization built the pyramids at Giza?", listOf("Mayans", "Romans", "Egyptians", "Sumerians"), 2),
        TriviaQuestion("History", "The Renaissance began in which European country?", listOf("France", "Spain", "Italy", "England"), 2),
        TriviaQuestion("History", "In what year did the Berlin Wall fall?", listOf("1985", "1987", "1989", "1991"), 2),
        TriviaQuestion("History", "Who invented the movable-type printing press in Europe?", listOf("Galileo Galilei", "Johannes Gutenberg", "Isaac Newton", "Leonardo da Vinci"), 1),
        TriviaQuestion("History", "Which empire was ruled by Genghis Khan?", listOf("Ottoman", "Mongol", "Persian", "Roman"), 1),
        TriviaQuestion("History", "Which ship famously sank in the North Atlantic in 1912?", listOf("Lusitania", "Britannic", "Titanic", "Olympic"), 2),
        TriviaQuestion("History", "Who was the first Prime Minister of India?", listOf("Mahatma Gandhi", "Jawaharlal Nehru", "Sardar Patel", "B. R. Ambedkar"), 1),
        TriviaQuestion("History", "Which document was signed in 1215 limiting the English king's power?", listOf("Treaty of Versailles", "Magna Carta", "Bill of Rights", "Edict of Nantes"), 1),

        // General Knowledge (10)
        TriviaQuestion("General", "How many colors are in a traditional rainbow?", listOf("5", "6", "7", "8"), 2),
        TriviaQuestion("General", "Which instrument has 88 keys?", listOf("Organ", "Piano", "Harpsichord", "Accordion"), 1),
        TriviaQuestion("General", "What is the largest mammal on Earth?", listOf("African Elephant", "Blue Whale", "Giraffe", "Orca"), 1),
        TriviaQuestion("General", "In which sport is the term 'love' used for zero?", listOf("Badminton", "Tennis", "Cricket", "Golf"), 1),
        TriviaQuestion("General", "Who wrote 'Romeo and Juliet'?", listOf("Charles Dickens", "William Shakespeare", "Mark Twain", "Jane Austen"), 1),
        TriviaQuestion("General", "How many sides does a hexagon have?", listOf("5", "6", "7", "8"), 1),
        TriviaQuestion("General", "What is the currency of the United Kingdom?", listOf("Euro", "Dollar", "Pound Sterling", "Franc"), 2),
        TriviaQuestion("General", "Which painter created the 'Mona Lisa'?", listOf("Pablo Picasso", "Vincent van Gogh", "Leonardo da Vinci", "Michelangelo"), 2),
        TriviaQuestion("General", "How many players are on a standard soccer team on the field?", listOf("9", "10", "11", "12"), 2),
        TriviaQuestion("General", "Which month has the fewest days?", listOf("January", "February", "April", "November"), 1)
    )

    private val handler = Handler(Looper.getMainLooper())
    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    } catch (_: Exception) {
        null
    }

    private var roundQuestions: List<TriviaQuestion> = emptyList()
    private var currentIndex = 0
    private var score = 0
    private var streak = 0
    private var bestStreak = 0
    private var correctCount = 0
    private var answeredCurrent = false

    private lateinit var progressText: TextView
    private lateinit var scoreText: TextView
    private lateinit var streakText: TextView
    private lateinit var categoryBadge: TextView
    private lateinit var questionText: TextView
    private lateinit var quizCard: LinearLayout
    private lateinit var summaryCard: LinearLayout
    private lateinit var summaryScoreText: TextView
    private lateinit var summaryStatsText: TextView
    private val optionButtons = mutableListOf<Button>()

    private val advanceRunnable = Runnable {
        currentIndex++
        if (currentIndex < roundQuestions.size) {
            showQuestion()
        } else {
            showSummary()
        }
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(BG_COLOR)
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        buildUi()
        startNewRound()
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()

    private fun roundedBg(fillColor: Int, radiusDp: Int, strokeColor: Int? = null, strokeDp: Int = 1): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(fillColor)
            if (strokeColor != null) {
                setStroke(dp(strokeDp), strokeColor)
            }
        }

    private fun buildUi() {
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
            setTextColor(TEXT_SECONDARY)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        streakText = TextView(context).apply {
            setTextColor(STREAK_COLOR)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(4), dp(8), dp(4))
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(8)
            }
        }

        scoreText = TextView(context).apply {
            setTextColor(ACCENT_COLOR)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
        }

        hudRow.addView(progressText)
        hudRow.addView(streakText)
        hudRow.addView(scoreText)
        root.addView(hudRow)

        // Quiz Card
        quizCard = LinearLayout(context).apply {
            orientation = VERTICAL
            background = roundedBg(CARD_COLOR, 16, BUTTON_BORDER_COLOR, 1)
            setPadding(dp(20), dp(20), dp(20), dp(20))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        categoryBadge = TextView(context).apply {
            setTextColor(ACCENT_COLOR)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = roundedBg(Color.parseColor("#0C4A6E"), 12)
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(14)
            }
        }

        questionText = TextView(context).apply {
            setTextColor(TEXT_PRIMARY)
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
                setTextColor(TEXT_PRIMARY)
                textSize = 16f
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                minHeight = dp(56)
                setPadding(dp(16), dp(12), dp(16), dp(12))
                background = roundedBg(BUTTON_DEFAULT_COLOR, 12, BUTTON_BORDER_COLOR, 1)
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
            background = roundedBg(CARD_COLOR, 16, BUTTON_BORDER_COLOR, 1)
            setPadding(dp(24), dp(28), dp(24), dp(28))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        val summaryTitle = TextView(context).apply {
            text = "Round Complete!"
            setTextColor(TEXT_PRIMARY)
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }

        summaryScoreText = TextView(context).apply {
            setTextColor(ACCENT_COLOR)
            textSize = 36f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }

        summaryStatsText = TextView(context).apply {
            setTextColor(TEXT_SECONDARY)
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
            setTextColor(TEXT_PRIMARY)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            minHeight = dp(52)
            background = roundedBg(CORRECT_COLOR, 12)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            setOnClickListener { startNewRound() }
        }

        summaryCard.addView(summaryTitle)
        summaryCard.addView(summaryScoreText)
        summaryCard.addView(summaryStatsText)
        summaryCard.addView(playAgainButton)
        root.addView(summaryCard)

        scroll.addView(root)
        addView(scroll)
    }

    private fun startNewRound() {
        handler.removeCallbacks(advanceRunnable)
        roundQuestions = questionBank.shuffled().take(QUESTIONS_PER_ROUND)
        currentIndex = 0
        score = 0
        streak = 0
        bestStreak = 0
        correctCount = 0
        answeredCurrent = false

        quizCard.visibility = View.VISIBLE
        summaryCard.visibility = View.GONE
        showQuestion()
    }

    private fun updateHud() {
        val displayNum = (currentIndex + 1).coerceAtMost(QUESTIONS_PER_ROUND)
        progressText.text = "Question $displayNum / $QUESTIONS_PER_ROUND"
        val multiplier = currentMultiplier()
        streakText.text = if (streak > 1) "${streak}x Streak (${multiplier}x pts)" else ""
        scoreText.text = "Score: $score"
    }

    private fun currentMultiplier(): Int = when {
        streak >= 5 -> 3
        streak >= 3 -> 2
        else -> 1
    }

    private fun showQuestion() {
        answeredCurrent = false
        val q = roundQuestions[currentIndex]
        updateHud()
        categoryBadge.text = q.category.uppercase()
        questionText.text = q.question

        optionButtons.forEachIndexed { idx, btn ->
            btn.text = q.options[idx]
            btn.isEnabled = true
            btn.background = roundedBg(BUTTON_DEFAULT_COLOR, 12, BUTTON_BORDER_COLOR, 1)
        }
    }

    private fun onOptionSelected(selectedIndex: Int) {
        if (answeredCurrent) return
        answeredCurrent = true

        val q = roundQuestions[currentIndex]
        val isCorrect = selectedIndex == q.correctIndex

        if (isCorrect) {
            streak++
            correctCount++
            if (streak > bestStreak) bestStreak = streak
            score += BASE_POINTS * currentMultiplier()
            playTone(ToneGenerator.TONE_PROP_ACK, 120)
        } else {
            streak = 0
            playTone(ToneGenerator.TONE_PROP_NACK, 200)
        }

        optionButtons.forEachIndexed { idx, btn ->
            btn.isEnabled = false
            val color = when {
                idx == q.correctIndex -> CORRECT_COLOR
                idx == selectedIndex && !isCorrect -> WRONG_COLOR
                else -> BUTTON_DEFAULT_COLOR
            }
            btn.background = roundedBg(color, 12, if (color == BUTTON_DEFAULT_COLOR) BUTTON_BORDER_COLOR else color, 1)
        }

        updateHud()
        handler.postDelayed(advanceRunnable, ADVANCE_DELAY_MS)
    }

    private fun showSummary() {
        quizCard.visibility = View.GONE
        summaryCard.visibility = View.VISIBLE
        progressText.text = "Finished $QUESTIONS_PER_ROUND / $QUESTIONS_PER_ROUND"
        streakText.text = ""
        scoreText.text = "Score: $score"
        summaryScoreText.text = "$score pts"
        summaryStatsText.text = "Correct: $correctCount / $QUESTIONS_PER_ROUND\nBest Streak: $bestStreak"
        playTone(ToneGenerator.TONE_PROP_BEEP2, 180)
        onScore(gameKey, score)
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(toneType, durationMs)
        } catch (_: Exception) {
            // Ignore audio playback errors on devices without tone support.
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacks(advanceRunnable)
        toneGenerator?.release()
        toneGenerator = null
    }
}
