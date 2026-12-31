package `in`.bluetext.dualcalculator

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.button.MaterialButton
import `in`.bluetext.dualcalculator.games.core.DailyService
import `in`.bluetext.dualcalculator.games.core.ProgressionService

internal fun GamesActivity.renderProfileTab(body: LinearLayout, dp: (Int) -> Int) {
    val totalStars = progressionService.getAllTotalStars(games.map { it.id })
    val streak = DailyService.getLoginStreak(prefs())

    val pCard = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(20), dp(22), dp(20), dp(20))
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF0E1D3B.toInt(), 0xFF1E293B.toInt())
        ).apply { cornerRadius = dp(22).toFloat(); setStroke(dp(1), 0x4422F5D4) }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { setMargins(dp(16), dp(8), dp(16), dp(12)) }
    }
    pCard.addView(TextView(this).apply {
        text = "LEVEL ${getLevel()}"; textSize = 24f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
    })
    pCard.addView(TextView(this).apply {
        text = "${getXp()} XP  ·  🪙 ${getCoins()}  ·  ⭐ $totalStars  ·  🔥 ${streak}d"
        textSize = 13f; setTextColor(0xFFCBD5E1.toInt()); setPadding(0, dp(4), 0, dp(2))
    })
    pCard.addView(TextView(this).apply {
        text = "${getGamesPlayed()} games played"
        textSize = 11.5f; setTextColor(0xFF94A3B8.toInt())
    })
    body.addView(pCard)

    body.addView(MaterialButton(this).apply {
        text = "🏆 View Achievements"; textSize = 14f; setTextColor(Color.WHITE)
        backgroundTintList = ColorStateList.valueOf(GamesHubColors.PRIMARY)
        cornerRadius = dp(16)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48))
            .apply { setMargins(dp(16), 0, dp(16), dp(12)) }
        setOnClickListener { showAchievementsScreen() }
    })

    body.addView(buildRemoveAdsRow(dp))

    // Daily Missions (3 per day, date-seeded)
    body.addView(sectionLabel("DAILY MISSIONS", dp))
    val missions = DailyService.getMissions(prefs())
    missions.forEach { m ->
        val ready = !m.claimed && m.progress >= m.target
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(if (m.claimed) 0xFFD9F3E8.toInt() else GamesHubColors.CARD)
                setStroke(dp(1), if (ready) 0xFF0F766E.toInt() else GamesHubColors.STROKE)
            }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { setMargins(dp(16), 0, dp(16), dp(8)) }
        }
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        info.addView(TextView(this).apply {
            text = m.title; textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(0xFF14211E.toInt())
        })
        info.addView(TextView(this).apply {
            text = "${m.progress}/${m.target} · +${m.rewardCoins} 🪙 +${m.rewardXp} XP"
            textSize = 11.5f; setTextColor(0xFF475569.toInt())
        })
        row.addView(info)
        row.addView(TextView(this).apply {
            text = when { m.claimed -> "Done"; ready -> "Claim"; else -> "Active" }
            textSize = 12f; setTypeface(null, Typeface.BOLD)
            setTextColor(if (ready) Color.WHITE else 0xFF475569.toInt())
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(if (ready) 0xFF0F766E.toInt() else 0x22000000)
            }
            if (ready) setOnClickListener {
                DailyService.claimMission(prefs(), m.index)?.let { (xp, coins) ->
                    Toast.makeText(this@renderProfileTab, "Claimed +$coins coins, +$xp XP!", Toast.LENGTH_SHORT).show()
                    audioEngine.playSfx("coin")
                    notifyNewAchievements()
                    showHub()
                }
            }
        })
        body.addView(row)
    }

    // Cosmetics Wallet (minimal spend UI)
    body.addView(sectionLabel("COSMETICS SHOP", dp))
    val shopScroll = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false; setPadding(dp(16), 0, dp(16), dp(10)); clipToPadding = false
    }
    val shopRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    ProgressionService.DEFAULT_COSMETICS.forEach { item ->
        val owned = progressionService.ownsCosmetic(item.id)
        val equipped = progressionService.selectedSkin(item.slot) == item.id
        val chip = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(if (equipped) 0xFFD9F3E8.toInt() else GamesHubColors.CARD)
                setStroke(dp(1), if (equipped) 0xFF0F766E.toInt() else GamesHubColors.STROKE)
            }
            layoutParams = LinearLayout.LayoutParams(dp(110), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) }
            setOnClickListener {
                if (!owned) {
                    if (progressionService.buyCosmetic(item)) {
                        progressionService.selectSkin(item.slot, item.id)
                        audioEngine.playSfx("coin")
                        Toast.makeText(this@renderProfileTab, "Unlocked ${item.label}!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@renderProfileTab, "Need ${item.cost} coins", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    progressionService.selectSkin(item.slot, item.id)
                }
                showHub()
            }
        }
        chip.addView(TextView(this).apply { text = item.icon; textSize = 24f })
        chip.addView(TextView(this).apply {
            text = item.label; textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(0xFF14211E.toInt())
        })
        chip.addView(TextView(this).apply {
            text = when { equipped -> "Equipped"; owned -> "Equip"; else -> "${item.cost} 🪙" }
            textSize = 10.5f; setTextColor(if (equipped) 0xFF0F766E.toInt() else 0xFF475569.toInt())
        })
        shopRow.addView(chip)
    }
    shopScroll.addView(shopRow)
    body.addView(shopScroll)

    // Per-game stats
    body.addView(sectionLabel("PER-GAME STATS", dp))
    games.forEach { g ->
        val st = progressionService.getGameStats(g.id)
        if (st.played == 0 && st.best == 0 && st.totalStars == 0) return@forEach
        val mins = st.timePlayedSec / 60L
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(GamesHubColors.CARD) }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { setMargins(dp(16), 0, dp(16), dp(6)) }
        }
        row.addView(TextView(this).apply { text = g.icon; textSize = 18f; setPadding(0, 0, dp(10), 0) })
        row.addView(TextView(this).apply {
            text = g.title; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(0xFF14211E.toInt())
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(TextView(this).apply {
            text = "Best ${st.best} · W ${st.wins} · ⭐${st.totalStars} · P ${st.played} · ${mins}m"
            textSize = 11f; setTextColor(0xFF475569.toInt())
        })
        body.addView(row)
    }
}

private fun GamesActivity.sectionLabel(label: String, dp: (Int) -> Int): TextView = TextView(this).apply {
    text = label; textSize = 11f; letterSpacing = 0.14f
    setTypeface(null, Typeface.BOLD); setTextColor(GamesHubColors.PRIMARY)
    setPadding(dp(18), dp(8), dp(16), dp(6))
}
