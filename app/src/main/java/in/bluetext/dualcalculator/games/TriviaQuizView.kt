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

class TriviaQuizView(internal val ctx: `in`.bluetext.dualcalculator.games.core.GameContext) : LinearLayout(ctx.activity) {
    internal val isSoundOn = ctx.isSoundOn
    internal val questionBank: List<TriviaQuestion> = listOf(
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
    internal val handler = Handler(Looper.getMainLooper())
    internal var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    } catch (_: Exception) {
        null
    }
    internal var roundQuestions: List<TriviaQuestion> = emptyList()
    internal var currentIndex = 0
    internal var score = 0
    internal var streak = 0
    internal var bestStreak = 0
    internal var correctCount = 0
    internal var answeredCurrent = false
    internal lateinit var progressText: TextView
    internal lateinit var scoreText: TextView
    internal lateinit var streakText: TextView
    internal lateinit var categoryBadge: TextView
    internal lateinit var questionText: TextView
    internal lateinit var quizCard: LinearLayout
    internal lateinit var summaryCard: LinearLayout
    internal lateinit var summaryScoreText: TextView
    internal lateinit var summaryStatsText: TextView
    internal val optionButtons = mutableListOf<Button>()
    internal val advanceRunnable = Runnable {
        currentIndex++
        if (currentIndex < roundQuestions.size) {
            showQuestion()
        } else {
            showSummary()
        }
    }
    internal val session = `in`.bluetext.dualcalculator.games.core.StageSession(ctx,
        "Answer ten questions. Five correct answers clear the round.", { startNewRound() },
        { handler.removeCallbacks(advanceRunnable) }, {
            if (answeredCurrent) handler.postDelayed(advanceRunnable, TriviaQuizViewConsts.ADVANCE_DELAY_MS)
        })
    init {
        orientation = VERTICAL
        setBackgroundColor(TriviaQuizViewConsts.BG_COLOR)
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        buildUi()
        bindRound()
    }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacks(advanceRunnable)
        toneGenerator?.release()
        toneGenerator = null
    }
}
