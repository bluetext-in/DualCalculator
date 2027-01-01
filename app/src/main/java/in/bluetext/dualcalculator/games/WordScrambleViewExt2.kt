package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.WordScrambleView.*

internal fun WordScrambleView.renderRow(container: LinearLayout, tiles: List<Tile>, isAnswer: Boolean) {
    container.removeAllViews()
    val maxPerRow = 6
    val chunks = if (tiles.isEmpty()) emptyList() else tiles.chunked(maxPerRow)
    for (chunk in chunks) {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }
        for (tile in chunk) {
            val tileView = TextView(context).apply {
                text = tile.letter.toString()
                textSize = 20f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                val bgHex = if (isAnswer) "#4F46E5" else "#2A2E45"
                val strokeHex = if (isAnswer) "#818CF8" else "#4B527A"
                background = roundedBg(bgHex, 10f, strokeHex)
                val size = dp(44)
                layoutParams = LayoutParams(size, size).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                }
                setOnClickListener {
                    if (isAnswer) returnTile(tile) else placeTile(tile)
                }
            }
            row.addView(tileView)
        }
        container.addView(row)
    }
}

internal fun WordScrambleView.placeTile(tile: Tile) {
    if (poolTiles.remove(tile)) {
        placedTiles.add(tile)
        ctx.audio.playMaterial("card", 0.6f)
        ctx.haptics.light()
        renderTiles()
        checkAnswer()
    }
}

internal fun WordScrambleView.returnTile(tile: Tile) {
    if (placedTiles.remove(tile)) {
        poolTiles.add(tile)
        ctx.audio.playMaterial("felt", 0.6f)
        ctx.haptics.light()
        renderTiles()
    }
}

internal fun WordScrambleView.checkAnswer() {
    if (placedTiles.size != currentEntry.word.length) return
    val guess = placedTiles.joinToString("") { it.letter.toString() }
    if (guess == currentEntry.word) {
        streak++
        val earned = (10 + streak * 2 - hintsUsed * 3).coerceAtLeast(4)
        score += earned
        updateScoreText()
        statusText.text = "Correct! +$earned pts (${currentEntry.word})"
        statusText.setTextColor(Color.parseColor("#34D399"))
        session.finish(clock.seconds(), true, title = currentEntry.word)
    } else {
        streak = 0
        updateScoreText()
        statusText.text = "Not quite — tap letters to adjust"
        statusText.setTextColor(Color.parseColor("#F87171"))
        ctx.audio.playMaterial("glass")
        ctx.haptics.error()
    }
}

internal fun WordScrambleView.shufflePool() {
    if (poolTiles.size <= 1) return
    poolTiles.shuffle(Random)
    ctx.audio.playSfx("move")
    ctx.haptics.light()
    renderTiles()
}

internal fun WordScrambleView.clearAnswer() {
    if (placedTiles.isEmpty()) return
    poolTiles.addAll(placedTiles)
    placedTiles.clear()
    ctx.audio.playMaterial("felt", 0.7f)
    ctx.haptics.light()
    renderTiles()
}

internal fun WordScrambleView.giveHint() {
    val target = currentEntry.word
    // Return any misplaced tiles from the first mismatch onward
    var firstWrong = -1
    for (i in placedTiles.indices) {
        if (placedTiles[i].letter != target[i]) {
            firstWrong = i
            break
        }
    }
    if (firstWrong >= 0) {
        while (firstWrong < placedTiles.size) poolTiles.add(placedTiles.removeAt(firstWrong))
    }
    if (placedTiles.size < target.length) {
        val neededChar = target[placedTiles.size]
        val match = poolTiles.firstOrNull { it.letter == neededChar }
        if (match != null) {
            poolTiles.remove(match)
            placedTiles.add(match)
            hintsUsed++
            statusText.text = "Hint used: placed '$neededChar'"
            statusText.setTextColor(Color.parseColor("#FBBF24"))
            ctx.audio.playMaterial("pencil", 0.7f)
            ctx.haptics.light()
            renderTiles()
            checkAnswer()
        }
    }
}

internal fun WordScrambleView.skipWord() {
    val missed = currentEntry.word
    streak = 0
    statusText.text = "Skipped — word was $missed"
    statusText.setTextColor(Color.parseColor("#F59E0B"))
    ctx.audio.playSfx("over")
    ctx.haptics.error()
    session.finish(0, false, title = "Word: $missed")
}

internal fun WordScrambleView.updateScoreText() {
    scoreText.text = "Score: $score   |   Streak: $streak"
}

internal fun WordScrambleView.roundedBg(fillHex: String, radiusDp: Float, strokeHex: String? = null): GradientDrawable {
    return GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp.toInt()).toFloat()
        orientation = GradientDrawable.Orientation.TL_BR
        val fill = Color.parseColor(fillHex)
        setColors(intArrayOf(
            Color.rgb((Color.red(fill) * 1.15f).toInt().coerceAtMost(255),
                (Color.green(fill) * 1.15f).toInt().coerceAtMost(255),
                (Color.blue(fill) * 1.15f).toInt().coerceAtMost(255)), fill
        ))
        if (strokeHex != null) {
            setStroke(dp(1), Color.parseColor(strokeHex))
        }
    }
}

internal fun WordScrambleView.dp(value: Int): Int {
    return (value * resources.displayMetrics.density).toInt()
}
