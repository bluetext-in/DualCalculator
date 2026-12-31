package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ChattyCatView.*

internal fun ChattyCatView.buildUi() {
    val header = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    statusView = TextView(context).apply {
        textSize = 15f
        setTextColor(Color.parseColor("#5A3E2B"))
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
    }
    coinsView = TextView(context).apply {
        textSize = 15f
        setTextColor(Color.parseColor("#C27D00"))
    }
    header.addView(statusView)
    header.addView(coinsView)
    addView(header)

    petCanvas = PetCanvasView(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(8)
            bottomMargin = dp(8)
        }
    }
    addView(petCanvas)

    val barsRow = LinearLayout(context).apply {
        orientation = VERTICAL
    }
    foodBar = addNeedBar(barsRow, "Food", "#FF8A65")
    cleanBar = addNeedBar(barsRow, "Clean", "#4FC3F7")
    funBar = addNeedBar(barsRow, "Fun", "#AED581")
    energyBar = addNeedBar(barsRow, "Energy", "#BA68C8")
    addView(barsRow)

    val btnRow1 = LinearLayout(context).apply {
        orientation = HORIZONTAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        }
    }
    btnRow1.addView(makeActionBtn("Feed") {
        if (playingFishGame) return@makeActionBtn
        sleeping = false
        food = (food + 22).coerceAtMost(100)
        spawnParticles(300f, 360f, "🐟", Color.parseColor("#FF8A65"), 4)
        moodText = "Pip: Nom nom! Yummy!"
        playTone(ToneGenerator.TONE_PROP_ACK, 90)
        saveState()
        updateHud()
    })
    btnRow1.addView(makeActionBtn("Wash") {
        if (playingFishGame) return@makeActionBtn
        sleeping = false
        clean = (clean + 25).coerceAtMost(100)
        spawnParticles(300f, 320f, "🫧", Color.parseColor("#4FC3F7"), 5)
        moodText = "Pip: Sparkly clean!"
        playTone(ToneGenerator.TONE_PROP_BEEP, 80)
        saveState()
        updateHud()
    })
    btnRow1.addView(makeActionBtn("Yarn") {
        if (playingFishGame) return@makeActionBtn
        if (energy < 10) {
            moodText = "Pip is too sleepy to play!"
            updateHud()
            return@makeActionBtn
        }
        sleeping = false
        funLevel = (funLevel + 24).coerceAtMost(100)
        energy = (energy - 8).coerceAtLeast(0)
        purrTimer = 1.8f
        spawnParticles(300f, 340f, "🧶", Color.parseColor("#E57373"), 4)
        moodText = "Pip: Purrrr! So fun!"
        playTone(ToneGenerator.TONE_PROP_BEEP2, 110)
        saveState()
        updateHud()
    })
    addView(btnRow1)

    val btnRow2 = LinearLayout(context).apply {
        orientation = HORIZONTAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
        }
    }
    sleepBtn = makeActionBtn("Sleep") {
        if (playingFishGame) return@makeActionBtn
        sleeping = !sleeping
        moodText = if (sleeping) "Pip: Zzz..." else "Pip: Ready to play!"
        playTone(ToneGenerator.TONE_PROP_ACK, 70)
        saveState()
        updateHud()
    }
    fishBtn = makeActionBtn("Catch Fish (60s)") {
        if (playingFishGame) {
            endFishGame()
        } else {
            startFishGame()
        }
    }
    btnRow2.addView(sleepBtn)
    btnRow2.addView(fishBtn)
    btnRow2.addView(makeActionBtn("Style") {
        style = (style + 1) % 4
        prefs.edit().putInt("style", style).apply()
        petCanvas.invalidate()
    })
    btnRow2.addView(makeActionBtn("Pause") { session.pauseCard() })
    addView(btnRow2)
}

internal fun ChattyCatView.addNeedBar(parent: LinearLayout, label: String, colorHex: String): ProgressBar {
    val row = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(3)
        }
    }
    val tv = TextView(context).apply {
        text = label
        textSize = 12f
        setTextColor(Color.parseColor("#5A3E2B"))
        layoutParams = LayoutParams(dp(56), LayoutParams.WRAP_CONTENT)
    }
    val pb = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
        max = 100
        layoutParams = LayoutParams(0, dp(12), 1f)
        progressDrawable.setTint(Color.parseColor(colorHex))
    }
    row.addView(tv)
    row.addView(pb)
    parent.addView(row)
    return pb
}

internal fun ChattyCatView.makeActionBtn(label: String, onClick: () -> Unit): Button {
    return Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 12f
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.parseColor("#D9824B"))
        layoutParams = LayoutParams(0, dp(40), 1f).apply {
            marginStart = dp(3)
            marginEnd = dp(3)
        }
        setOnClickListener { onClick() }
    }
}

internal fun ChattyCatView.startFishGame() {
    playingFishGame = true
    sleeping = false
    fishTimeLeft = 60f
    fishScore = 0
    streak = 0
    basketX = 300f
    fishSpawnTimer = 0.2f
    fallingItems.clear()
    moodText = "Drag basket: catch fish, dodge boots!"
    fishBtn.text = "End Mini-Game"
    playTone(ToneGenerator.TONE_PROP_BEEP2, 120)
    updateHud()
}
