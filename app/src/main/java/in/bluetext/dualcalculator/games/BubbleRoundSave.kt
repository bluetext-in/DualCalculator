package `in`.bluetext.dualcalculator.games

import org.json.JSONArray
import org.json.JSONObject
internal fun BubblePopView.saveBubbleRound(): String {
    val view = gameCanvas
    val cells = JSONArray()
    for (row in view.grid) for (value in row) cells.put(value)
    return JSONObject()
        .put("cells", cells)
        .put("score", view.score)
        .put("moves", moves)
        .put("shotsUntilDrop", view.shotsUntilDrop)
        .put("current", view.curColor)
        .put("next", view.nextColor)
        .put("angle", view.aimAngle.toDouble())
        .put("flying", view.flying)
        .put("flyX", view.flyX.toDouble())
        .put("flyY", view.flyY.toDouble())
        .put("flyVx", view.flyVx.toDouble())
        .put("flyVy", view.flyVy.toDouble())
        .put("flyColor", view.flyColor)
        .put("gameOver", view.gameOver)
        .put("outcome", cascade.outcome)
        .toString()
}

internal fun BubblePopView.restoreBubbleRound(state: String) {
    runCatching {
        val saved = JSONObject(state)
        val cells = saved.optJSONArray("cells") ?: return
        val view = gameCanvas
        if (cells.length() != view.rows * view.cols) return
        var index = 0
        for (row in 0 until view.rows) for (col in 0 until view.cols) {
            view.grid[row][col] = cells.optInt(index++, -1).coerceIn(-1, 7)
        }
        view.score = saved.optInt("score", 0).coerceAtLeast(0)
        moves = saved.optInt("moves", moves).coerceAtLeast(0)
        view.shotsUntilDrop = saved.optInt("shotsUntilDrop", view.shotsPerDrop).coerceIn(1, view.shotsPerDrop)
        view.curColor = saved.optInt("current", 0).coerceIn(0, 7)
        view.nextColor = saved.optInt("next", 1).coerceIn(0, 7)
        view.aimAngle = view.clampAim(saved.optDouble("angle", -Math.PI / 2).toFloat())
        view.flying = saved.optBoolean("flying", false)
        view.flyX = saved.optDouble("flyX", view.cannonX.toDouble()).toFloat().finiteOr(view.cannonX)
        view.flyY = saved.optDouble("flyY", view.cannonY.toDouble()).toFloat().finiteOr(view.cannonY)
        view.flyVx = saved.optDouble("flyVx", 0.0).toFloat().finiteOr(0f)
        view.flyVy = saved.optDouble("flyVy", 0.0).toFloat().finiteOr(0f)
        view.flyColor = saved.optInt("flyColor", view.curColor).coerceIn(0, 7)
        view.gameOver = saved.optBoolean("gameOver", false)
        view.hintTarget = null
        view.hintTimer = 0f
        cascade.reset()
        cascade.outcome = saved.optInt("outcome", 0).coerceIn(-1, 1)
        view.visuals.reset()
        view.lastTimeNs = 0L
        view.updateStatus()
    }
}

private fun Float.finiteOr(fallback: Float) = if (isFinite()) this else fallback
