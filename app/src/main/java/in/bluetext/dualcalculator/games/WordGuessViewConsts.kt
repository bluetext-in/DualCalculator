package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random

internal object WordGuessViewConsts {

    const val MAX_ROWS = 6
    const val WORD_LENGTH = 5

    val WORDS = listOf(
        "ABOUT", "ABOVE", "ACTOR", "ACUTE", "ADMIT", "ADOPT", "ADULT", "AFTER",
        "AGAIN", "AGENT", "AGREE", "AHEAD", "ALARM", "ALBUM", "ALERT", "ALIGN",
        "ALIVE", "ALLOW", "ALONE", "ALONG", "ALTER", "AMONG", "ANGER", "ANGLE",
        "APART", "APPLE", "APPLY", "ARENA", "ARGUE", "ARISE", "ARRAY", "ASIDE",
        "ASSET", "AUDIO", "AUDIT", "AVOID", "AWAKE", "AWARD", "AWARE", "BADLY",
        "BAKER", "BASIC", "BEACH", "BEGIN", "BEING", "BELOW", "BENCH", "BIRTH",
        "BLACK", "BLAME", "BLANK", "BLAST", "BLEND", "BLIND", "BLOCK", "BLOOD",
        "BOARD", "BOOST", "BRAIN", "BRAND", "BRAVE", "BREAD", "BREAK", "BRICK",
        "BRIEF", "BRING", "BROAD", "BROWN", "BUILD", "BUYER", "CABIN", "CABLE",
        "CARRY", "CATCH", "CAUSE", "CHAIN", "CHAIR", "CHART", "CHASE", "CHEAP",
        "CHECK", "CHEST", "CHIEF", "CHILD", "CHOICE", "CLAIM", "CLASS", "CLEAN",
        "CLEAR", "CLICK", "CLIMB", "CLOCK", "CLOSE", "CLOUD", "COACH", "COAST",
        "COLOR", "COUNT", "COURT", "COVER", "CRAFT", "CRASH", "CRAZY", "CREAM",
        "CRIME", "CROSS", "CROWD", "CROWN", "CURVE", "CYCLE", "DAILY", "DANCE",
        "DEPTH", "DOUBT", "DRAFT", "DRAMA", "DREAM", "DRESS", "DRINK", "DRIVE",
        "EARTH", "ENJOY", "ENTER", "ENTRY", "EQUAL", "ERROR", "EVENT", "EVERY",
        "EXACT", "EXIST", "EXTRA", "FAITH", "FALSE", "FAULT", "FIBER", "FIELD",
        "FIFTH", "FIGHT", "FINAL", "FIRST", "FIXED", "FLASH", "FLOOR", "FOCUS",
        "FORCE", "FOUND", "FRAME", "FRANK", "FRESH", "FRONT", "FRUIT", "FUNNY",
        "GIANT", "GIVEN", "GLASS", "GLOBE", "GOING", "GRACE", "GRADE", "GRAIN",
        "GRAND", "GRANT", "GRASS", "GREAT", "GREEN", "GROUP", "GUARD", "GUESS",
        "GUIDE", "HAPPY", "HEART", "HEAVY", "HELLO", "HORSE", "HOTEL", "HOUSE",
        "HUMAN", "IDEAL", "IMAGE", "INDEX", "INNER", "INPUT", "ISSUE", "JOINT",
        "JUDGE", "JUICE", "KNOWN", "LABEL", "LARGE", "LATER", "LAUGH", "LAYER",
        "LEARN", "LEASE", "LEAST", "LEAVE", "LEGAL", "LEVEL", "LIGHT", "LIMIT",
        "LOCAL", "LOGIC", "LOOSE", "LOWER", "LUCKY", "LUNCH", "MAGIC", "MAJOR",
        "MAKER", "MARCH", "MATCH", "MAYBE", "METAL", "MINOR", "MINUS", "MIXED",
        "MODEL", "MONEY", "MONTH", "MORAL", "MOTOR", "MOUNT", "MOUSE", "MOUTH",
        "MUSIC", "NEVER", "NIGHT", "NOISE", "NORTH", "NOTED", "NOVEL", "NURSE",
        "OCEAN", "OFFER", "OFTEN", "ORDER", "OTHER", "OUGHT", "OUTER", "OWNER",
        "PAINT", "PANEL", "PAPER", "PARTY", "PEACE", "PHASE", "PHONE", "PHOTO",
        "PIANO", "PIECE", "PILOT", "PITCH", "PLACE", "PLAIN", "PLANE", "PLANT",
        "PLATE", "POINT", "POUND", "POWER", "PRESS", "PRICE", "PRIDE", "PRIME",
        "PRINT", "PRIOR", "PRIZE", "PROOF", "PROUD", "PROVE", "QUEEN", "QUICK",
        "QUIET", "QUITE", "RADIO", "RAISE", "RANGE", "RAPID", "RATIO", "REACH",
        "READY", "REFER", "RIGHT", "RIVER", "ROUGH", "ROUND", "ROUTE", "ROYAL",
        "SCALE", "SCENE", "SCOPE", "SCORE", "SENSE", "SERVE", "SEVEN", "SHADE",
        "SHAKE", "SHALL", "SHAPE", "SHARE", "SHARP", "SHEET", "SHELF", "SHELL",
        "SHIFT", "SHINE", "SHIRT", "SHOCK", "SHOOT", "SHORT", "SHOWN", "SIGHT",
        "SINCE", "SKILL", "SLEEP", "SLICE", "SLIDE", "SMALL", "SMART", "SMILE",
        "SMOKE", "SOLID", "SOLVE", "SORRY", "SOUND", "SOUTH", "SPACE", "SPARE",
        "SPEAK", "SPEED", "SPEND", "SPITE", "SPLIT", "SPORT", "STAFF", "STAGE",
        "STAND", "START", "STATE", "STEAM", "STEEL", "STICK", "STILL", "STOCK",
        "STONE", "STORE", "STORM", "STORY", "STRIP", "STUDY", "STUFF", "STYLE",
        "SUGAR", "SUITE", "SUPER", "SWEET", "TABLE", "TAKEN", "TASTE", "TEACH",
        "THANK", "THEME", "THERE", "THICK", "THING", "THINK", "THIRD", "THOSE",
        "THREE", "THROW", "TIGHT", "TIMER", "TIRED", "TITLE", "TODAY", "TOPIC",
        "TOTAL", "TOUCH", "TOUGH", "TOWER", "TRACK", "TRADE", "TRAIN", "TREAT",
        "TREND", "TRIAL", "TRIED", "TRUCK", "TRULY", "TRUST", "TRUTH", "TWICE",
        "UNDER", "UNION", "UNITY", "UNTIL", "UPPER", "UPSET", "URBAN", "USAGE",
        "USUAL", "VALID", "VALUE", "VIDEO", "VIRUS", "VISIT", "VITAL", "VOICE",
        "WASTE", "WATCH", "WATER", "WHEEL", "WHERE", "WHICH", "WHILE", "WHITE",
        "WHOLE", "WHOSE", "WOMAN", "WORLD", "WORRY", "WORSE", "WORST", "WORTH",
        "WOULD", "WRITE", "WRONG", "YIELD", "YOUNG", "YOUTH"
    ).filter { it.length == WORD_LENGTH }.distinct()

    val KEY_ROWS = listOf(
        listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
        listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
        listOf("ENTER", "Z", "X", "C", "V", "B", "N", "M", "⌫")
    )

    val COLOR_BG = Color.parseColor("#0F172A")
    val COLOR_SURFACE = Color.parseColor("#1E293B")
    val COLOR_TILE_EMPTY = Color.parseColor("#0F172A")
    val COLOR_TILE_BORDER = Color.parseColor("#475569")
    val COLOR_TILE_ACTIVE_BORDER = Color.parseColor("#94A3B8")
    val COLOR_EXACT = Color.parseColor("#16A34A")
    val COLOR_PRESENT = Color.parseColor("#D97706")
    val COLOR_ABSENT = Color.parseColor("#475569")
    val COLOR_KEY_DEFAULT = Color.parseColor("#334155")
    val COLOR_TEXT = Color.parseColor("#F8FAFC")
    val COLOR_MUTED = Color.parseColor("#94A3B8")
}
