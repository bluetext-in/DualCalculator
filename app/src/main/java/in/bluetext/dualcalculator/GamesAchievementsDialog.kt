package `in`.bluetext.dualcalculator

import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import `in`.bluetext.dualcalculator.games.core.AchievementRegistry

internal fun GamesActivity.showAchievementsScreen() {
    suppressFocusPause = true
    val d = resources.displayMetrics.density
    fun dp(v: Int) = (v * d).toInt()
    val p = prefs()
    val grouped = AchievementRegistry.grouped()
    val totalUnlocked = AchievementRegistry.all().count { AchievementRegistry.unlockDate(it, p) != null }
    val totalCount = AchievementRegistry.all().size

    val dlg = Dialog(this, android.R.style.Theme_Material_Light_NoActionBar)
    val root = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(GamesHubColors.BG)
        setPadding(dp(16), dp(20), dp(16), dp(16))
    }

    val header = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, 0, 0, dp(12))
    }
    header.addView(TextView(this).apply {
        text = "🏆 Achievements  ($totalUnlocked/$totalCount)"
        textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(0xFF14211E.toInt())
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    })
    header.addView(TextView(this).apply {
        text = "Close"; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
        gravity = Gravity.CENTER; minHeight = dp(40); setPadding(dp(16), dp(8), dp(16), dp(8))
        background = GradientDrawable().apply { cornerRadius = dp(20).toFloat(); setColor(GamesHubColors.PRIMARY) }
        setOnClickListener { dlg.dismiss() }
    })
    root.addView(header)

    val scroll = ScrollView(this).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
    }
    val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    grouped.forEach { (group, defs) ->
        list.addView(TextView(this).apply {
            text = group.uppercase(); textSize = 11f; letterSpacing = 0.14f
            setTypeface(null, Typeface.BOLD); setTextColor(GamesHubColors.PRIMARY)
            setPadding(dp(4), dp(12), 0, dp(6))
        })
        defs.forEach { def ->
            val date = AchievementRegistry.unlockDate(def, p)
            val prog = AchievementRegistry.progressOf(def, p).coerceAtMost(def.target)
            val done = date != null
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    setColor(if (done) 0xFFD9F3E8.toInt() else GamesHubColors.CARD)
                    setStroke(dp(1), if (done) 0xFF0F766E.toInt() else GamesHubColors.STROKE)
                }
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { bottomMargin = dp(8) }
            }
            card.addView(TextView(this).apply {
                text = if (done) "✅" else "🔒"; textSize = 20f; setPadding(0, 0, dp(12), 0)
            })
            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            info.addView(TextView(this).apply {
                text = def.title; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(0xFF14211E.toInt())
            })
            info.addView(TextView(this).apply {
                text = if (done) "${def.desc} · Unlocked $date" else "${def.desc} · $prog/${def.target}"
                textSize = 12f; setTextColor(0xFF475569.toInt())
            })
            card.addView(info)
            card.addView(TextView(this).apply {
                text = "+${def.rewardCoins} 🪙"; textSize = 12f; setTypeface(null, Typeface.BOLD)
                setTextColor(0xFF0F766E.toInt())
            })
            list.addView(card)
        }
    }
    scroll.addView(list)
    root.addView(scroll)
    dlg.setContentView(root)
    dlg.setOnDismissListener { suppressFocusPause = false }
    dlg.show()
}
