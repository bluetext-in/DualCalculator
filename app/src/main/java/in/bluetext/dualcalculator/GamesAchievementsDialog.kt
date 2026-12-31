package `in`.bluetext.dualcalculator

import android.view.Gravity
import android.widget.LinearLayout
import android.widget.LinearLayout.LayoutParams
import android.widget.ScrollView
import `in`.bluetext.dualcalculator.games.core.AchievementRegistry
import `in`.bluetext.dualcalculator.games.ui.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal fun GamesActivity.showAchievementsScreen() {
    if (settingsOverlay != null) return
    val p = prefs()
    val all = AchievementRegistry.all()
    val count = all.count { AchievementRegistry.unlockDate(it,p) != null }
    val sheet = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(T.Night)
        isClickable = true
    }
    sheet.addView(LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16),dp(8),dp(16),dp(8))
        addView(context.gameText("Badges  $count / ${all.size}",22),LayoutParams(0,-2,1f))
        addView(ConsoleButton(context,"Close",glyph = Glyph.CLOSE,iconOnly = true,click = ::navigateBack),dp(48),dp(48))
    })
    val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    for ((group,defs) in AchievementRegistry.grouped()) {
        body.addView(section(group))
        for (def in defs) {
            val date = AchievementRegistry.unlockDate(def,p)
            val progress = AchievementRegistry.progressOf(def,p).coerceAtMost(def.target)
            val earned = date != null
            val card = panel()
            card.addView(IconView(this,if (earned) Glyph.TROPHY else Glyph.LOCK,if (earned) T.Amber else T.Muted),dp(42),dp(42))
            card.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8),0,0,0)
                addView(context.gameText(def.title,16))
                addView(context.gameText(def.desc,14,T.Muted).apply { setSingleLine(false) })
                val detail = date ?: "$progress / ${def.target}"
                addView(context.gameText("$detail   ·   +${def.rewardCoins} coins",12,T.Amber))
            },LayoutParams(0,-2,1f))
            body.addView(card)
        }
    }
    sheet.addView(ScrollView(this).apply { addView(body) },LayoutParams(-1,0,1f))
    settingsOverlay = sheet
    content.addView(sheet)
}
