package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.TowerStackerView.*

internal fun TowerStackerView.initView() {
    orientation = VERTICAL
    setBackgroundColor(Color.parseColor("#0F172A"))

    val header = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(8))
    }

    val titleView = TextView(context).apply {
        text = "TOWER STACKER"
        setTextColor(Color.parseColor("#E2E8F0"))
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
    }

    scoreView = TextView(context).apply {
        text = "Score: 0"
        setTextColor(Color.parseColor("#38BDF8"))
        textSize = 16f
        typeface = Typeface.DEFAULT_BOLD
    }

    header.addView(titleView)
    header.addView(scoreView)
    addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    gameCanvas = StackerCanvas(context)
    addView(gameCanvas, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
}

internal fun TowerStackerView.playTone(tone: Int, durationMs: Int = 70) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(tone, durationMs)
    } catch (_: RuntimeException) {
    }
}

internal fun TowerStackerView.updateScoreText(bonusText: String = "") {
    scoreView.text = if (bonusText.isEmpty()) "Score: $score  Best: $bestScore"
    else "Score: $score  Best: $bestScore  $bonusText"
}

internal fun TowerStackerView.stackercanvas_startLoop(view: StackerCanvas) = with(view) {
    if (running) return@with
    running = true
    lastFrameNanos = 0L
    postOnAnimation(frameRunnable)
}

internal fun TowerStackerView.stackercanvas_stopLoop(view: StackerCanvas) = with(view) {
    running = false
    removeCallbacks(frameRunnable)
}

internal fun TowerStackerView.stackercanvas_resetGame(view: StackerCanvas) = with(view) {
    gameContext?.round?.reset()
    blocks.clear(); slices.clear(); popRings.clear(); juice.clear()
    score = 0; combo = 0; isGameOver = false; cameraY = 0f; targetCameraY = 0f
    feedbackText = ""; feedbackAlpha = 0f; endScoreText = ""; endBestText = ""; updateScoreText()
    val lw = 1080f
    val startWidth = lw * 0.56f
    val startLeft = (lw - startWidth) / 2f
    val (top, bottom) = colorsForLevel(0)
    blocks.add(StackBlock(startLeft, startLeft + startWidth, 0, top, bottom))
    spawnNextBlock()
}

internal fun TowerStackerView.continueTower() = with(gameCanvas) {
    if (blocks.isEmpty()) return@with
    isGameOver = false
    spawnNextBlock()
    startLoop()
}

internal fun TowerStackerView.stackercanvas_spawnNextBlock(view: StackerCanvas) = with(view) {
    val lw = 1080f; val lh = 1920f
    val topBlock = blocks.last()
    val level = topBlock.level + 1
    val w = topBlock.width
    val (topColor, bottomColor) = colorsForLevel(level)
    val fromLeft = level % 2 == 1
    val left = if (fromLeft) -w * 0.25f else lw - w * 0.75f
    direction = if (fromLeft) 1f else -1f
    val baseSpd = `in`.bluetext.dualcalculator.games.core.LevelRegistry.getLevel(gameKey, currentLevelId)?.params?.get("speed") ?: 0.48f
    speed = lw * (baseSpd + min(level * 0.022f, 0.55f))
    activeBlock = StackBlock(left, left + w, level, topColor, bottomColor)
    val desiredTopY = baseY - (level + 2) * blockHeight
    val minVisibleY = lh * 0.42f
    targetCameraY = max(0f, minVisibleY - desiredTopY)
}
