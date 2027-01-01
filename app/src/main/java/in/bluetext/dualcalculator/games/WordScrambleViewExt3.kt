package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.WordScrambleView.*

private const val MAX_TILE_COUNT = 8
private const val TILES_PER_ROW = 6

internal fun WordScrambleView.initTileCache() {
    answerRows = makeRows(answerContainer)
    poolRows = makeRows(poolContainer)
    answerTileBgs = Array(MAX_TILE_COUNT) { roundedBg("#517A9D", 10f, "#A7C5E2") }
    poolTileBgs = Array(MAX_TILE_COUNT) { roundedBg("#23354B", 10f, "#516D88") }
    tileViews = Array(MAX_TILE_COUNT) { id ->
        TextView(context).apply {
            textSize = 20f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            tag = id
            elevation = dp(3).toFloat()
            layoutParams = LayoutParams(dp(44), dp(44)).apply {
                marginStart = dp(4)
                marginEnd = dp(4)
            }
            setOnClickListener { onTileTapped(id) }
        }
    }
}

private fun WordScrambleView.makeRows(container: LinearLayout): Array<LinearLayout> =
    Array(2) {
        LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            container.addView(this)
        }
    }

internal fun WordScrambleView.renderTiles() {
    for (row in answerRows) row.removeAllViews()
    for (row in poolRows) row.removeAllViews()
    renderRow(placedTiles, answerRows, answerTileBgs)
    renderRow(poolTiles, poolRows, poolTileBgs)
}

private fun WordScrambleView.renderRow(
    tiles: List<Tile>,
    rows: Array<LinearLayout>,
    backgrounds: Array<android.graphics.drawable.GradientDrawable>
) {
    for (row in rows) row.visibility = View.GONE
    for (index in tiles.indices) {
        val tile = tiles[index]
        val row = rows[index / TILES_PER_ROW]
        val view = tileViews[tile.id]
        view.text = tile.letter.toString()
        view.background = backgrounds[tile.id]
        row.visibility = View.VISIBLE
        row.addView(view)
    }
}

private fun WordScrambleView.onTileTapped(id: Int) {
    tileViews[id].animate().cancel()
    tileViews[id].scaleX = 0.88f
    tileViews[id].scaleY = 0.88f
    tileViews[id].animate().scaleX(1f).scaleY(1f).setDuration(160)
        .setInterpolator(OvershootInterpolator(2f)).start()
    for (tile in placedTiles) {
        if (tile.id == id) {
            returnTile(tile)
            return
        }
    }
    for (tile in poolTiles) {
        if (tile.id == id) {
            placeTile(tile)
            return
        }
    }
}
