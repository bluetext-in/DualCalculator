package `in`.bluetext.dualcalculator.games
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ChattyCatView.*
internal fun ChattyCatView.buildUi() {
    val header = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10), dp(8), dp(10), dp(8))
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xD91B2635.toInt(), 0xCC101723.toInt())).apply {
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), 0x554E6379)
        }
    }
    statusView = TextView(context).apply {
        textSize = 15f
        setTextColor(Color.parseColor("#E5EAF0"))
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
    }
    coinsView = TextView(context).apply {
        textSize = 15f
        setTextColor(Color.parseColor("#F3C86A"))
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
        setPadding(dp(10), dp(7), dp(10), dp(7))
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xCC1B2633.toInt(), 0xCC101722.toInt())).apply {
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), 0x443B5267)
        }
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
        spawnParticles(300f, 360f, 0, Color.parseColor("#FF8A65"), 4)
        moodText = "Pip: Nom nom! Yummy!"
        playTone(ToneGenerator.TONE_PROP_ACK, 90)
        saveState()
        updateHud()
    })
    btnRow1.addView(makeActionBtn("Wash") {
        if (playingFishGame) return@makeActionBtn
        sleeping = false
        clean = (clean + 25).coerceAtMost(100)
        spawnParticles(300f, 320f, 1, Color.parseColor("#4FC3F7"), 5)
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
        spawnParticles(300f, 340f, 2, Color.parseColor("#E57373"), 4)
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
    styleBtn = makeActionBtn("Style ${style + 1}") { cycleStyle() }
    btnRow2.addView(styleBtn)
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
        setTextColor(Color.parseColor("#D8E0E8"))
        layoutParams = LayoutParams(dp(56), LayoutParams.WRAP_CONTENT)
    }
    val pb = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
        max = 100
        layoutParams = LayoutParams(0, dp(12), 1f)
        progressTintList = ColorStateList.valueOf(Color.parseColor(colorHex))
        progressBackgroundTintList = ColorStateList.valueOf(0xFF29313E.toInt())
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
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xFFF0B665.toInt(), 0xFFD9814E.toInt())).apply {
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), 0xFFFFDFA4.toInt())
        }
        layoutParams = LayoutParams(0, dp(40), 1f).apply {
            marginStart = dp(3)
            marginEnd = dp(3)
        }
        setOnClickListener { onClick() }
        setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(70L).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    view.animate().scaleX(1f).scaleY(1f).setDuration(130L).start()
            }
            false
        }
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
