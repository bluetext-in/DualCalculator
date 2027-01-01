package `in`.bluetext.dualcalculator.games

import org.json.JSONArray
import org.json.JSONObject
import `in`.bluetext.dualcalculator.games.AlienWaveDefenseView.FieldView

internal fun FieldView.saveAlienRound(): String = JSONObject().apply {
    put("score", score); put("level", level); put("lives", lives); put("shipX", shipX.toDouble())
    put("dir", dir.toDouble()); put("bombTimer", bombTimer.toDouble())
    put("cooldown", laserCooldown.toDouble()); put("invuln", invuln.toDouble())
    put("spread", spread.toDouble()); put("rapid", rapid.toDouble()); put("defeated", defeated)
    put("aliens", JSONArray().also { array ->
        for (a in aliens) array.put(JSONObject().put("x", a.x.toDouble()).put("y", a.y.toDouble())
            .put("active", a.active).put("hp", a.hp).put("boss", a.boss).put("flash", a.flash.toDouble()))
    })
    put("lasers", JSONArray().also { array ->
        for (i in lasers.indices) {
            val l = lasers[i]
            array.put(JSONObject().put("x", l.x.toDouble()).put("y", l.y.toDouble()).put("vx", l.vx.toDouble()))
        }
    })
    put("bombs", JSONArray().also { array ->
        for (i in bombs.indices) {
            val b = bombs[i]
            array.put(JSONObject().put("x", b.x.toDouble()).put("y", b.y.toDouble()).put("speed", b.speed.toDouble()))
        }
    })
}.toString()

internal fun FieldView.restoreAlienRound(state: String) {
    runCatching {
        val saved = JSONObject(state)
        level = saved.optInt("level", level).coerceAtLeast(1)
        score = saved.optInt("score", 0).coerceAtLeast(0)
        lives = saved.optInt("lives", 3).coerceIn(0, 3)
        shipX = saved.optDouble("shipX", 280.0).toFloat().finiteOr(280f).coerceIn(10f, 558f)
        dir = saved.optDouble("dir", 1.0).toFloat().finiteOr(1f).let { if (it < 0f) -1f else 1f }
        bombTimer = saved.optDouble("bombTimer", 1.8).toFloat().finiteOr(1.8f).coerceAtLeast(0f)
        laserCooldown = saved.optDouble("cooldown", 0.0).toFloat().finiteOr(0f).coerceAtLeast(0f)
        invuln = saved.optDouble("invuln", 0.0).toFloat().finiteOr(0f).coerceAtLeast(0f)
        spread = saved.optDouble("spread", 0.0).toFloat().finiteOr(0f).coerceAtLeast(0f)
        rapid = saved.optDouble("rapid", 0.0).toFloat().finiteOr(0f).coerceAtLeast(0f)
        defeated = saved.optInt("defeated", 0).coerceAtLeast(0)
        aliens.clear()
        saved.optJSONArray("aliens")?.let { array ->
            for (i in 0 until array.length()) {
                if (i >= 32) break
                val a = array.optJSONObject(i) ?: continue
                aliens.add(AlienWaveDefenseView.Alien(
                    a.optDouble("x", 0.0).toFloat().finiteOr(0f),
                    a.optDouble("y", 0.0).toFloat().finiteOr(0f),
                    a.optBoolean("active", true), a.optInt("hp", 1).coerceAtLeast(1),
                    a.optBoolean("boss", false)
                ).apply { flash = a.optDouble("flash", 0.0).toFloat().finiteOr(0f).coerceAtLeast(0f) })
            }
        }
        lasers.clear()
        saved.optJSONArray("lasers")?.let { array ->
            for (i in 0 until array.length()) {
                val data = array.optJSONObject(i) ?: continue
                lasers.acquire().apply {
                    x = data.optDouble("x", 0.0).toFloat().finiteOr(0f)
                    y = data.optDouble("y", 0.0).toFloat().finiteOr(0f)
                    vx = data.optDouble("vx", 0.0).toFloat().finiteOr(0f)
                }
            }
        }
        bombs.clear()
        saved.optJSONArray("bombs")?.let { array ->
            for (i in 0 until array.length()) {
                val data = array.optJSONObject(i) ?: continue
                bombs.acquire().apply {
                    x = data.optDouble("x", 0.0).toFloat().finiteOr(0f)
                    y = data.optDouble("y", 0.0).toFloat().finiteOr(0f)
                    speed = data.optDouble("speed", 0.0).toFloat().finiteOr(0f).coerceAtLeast(0f)
                }
            }
        }
        particles.clear()
        this.state = 1
        hitStop = 0f; shake = 0f; flashAlpha = 0f; lastFrameMs = 0L
        invalidate()
    }
}

private fun Float.finiteOr(fallback: Float) = if (isFinite()) this else fallback
