package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random

internal object HangmanViewConsts {

    const val MAX_WRONG = 6
    const val KEY_IDLE = "#1B2A3C"
    const val KEY_HIT = "#47765A"
    const val KEY_MISS = "#704C52"
    const val KEY_STROKE = "#53667A"
    val COLOR_BG = Color.parseColor("#080E18")
    val COLOR_PAPER = Color.parseColor("#172337")
    val COLOR_INK = Color.parseColor("#D8E6F3")
    val COLOR_ACCENT = Color.parseColor("#B6E3C6")
    val COLOR_MUTED = Color.parseColor("#92A4B8")

    val WORDS = listOf(
        // Animals
        WordEntry("TIGER", "Animals"),
        WordEntry("DOLPHIN", "Animals"),
        WordEntry("PENGUIN", "Animals"),
        WordEntry("GIRAFFE", "Animals"),
        WordEntry("ELEPHANT", "Animals"),
        WordEntry("CHEETAH", "Animals"),
        WordEntry("KANGAROO", "Animals"),
        WordEntry("OCTOPUS", "Animals"),
        WordEntry("FLAMINGO", "Animals"),
        // Space
        WordEntry("PLANET", "Space"),
        WordEntry("GALAXY", "Space"),
        WordEntry("COMET", "Space"),
        WordEntry("NEBULA", "Space"),
        WordEntry("ORBIT", "Space"),
        WordEntry("METEOR", "Space"),
        WordEntry("ECLIPSE", "Space"),
        WordEntry("SATURN", "Space"),
        WordEntry("COSMOS", "Space"),
        // Tech
        WordEntry("ANDROID", "Tech"),
        WordEntry("KOTLIN", "Tech"),
        WordEntry("SERVER", "Tech"),
        WordEntry("CIPHER", "Tech"),
        WordEntry("ROUTER", "Tech"),
        WordEntry("PYTHON", "Tech"),
        WordEntry("BINARY", "Tech"),
        WordEntry("WIDGET", "Tech"),
        WordEntry("PIXEL", "Tech"),
        // Food
        WordEntry("PIZZA", "Food"),
        WordEntry("MANGO", "Food"),
        WordEntry("WAFFLE", "Food"),
        WordEntry("NOODLE", "Food"),
        WordEntry("CHEESE", "Food"),
        WordEntry("PRETZEL", "Food"),
        WordEntry("AVOCADO", "Food"),
        WordEntry("COOKIE", "Food"),
        WordEntry("PASTA", "Food"),
        // Nature
        WordEntry("FOREST", "Nature"),
        WordEntry("CANYON", "Nature"),
        WordEntry("GLACIER", "Nature"),
        WordEntry("VOLCANO", "Nature"),
        WordEntry("RIVER", "Nature"),
        WordEntry("MEADOW", "Nature"),
        WordEntry("ISLAND", "Nature"),
        WordEntry("THUNDER", "Nature"),
        WordEntry("DESERT", "Nature")
    )
}
